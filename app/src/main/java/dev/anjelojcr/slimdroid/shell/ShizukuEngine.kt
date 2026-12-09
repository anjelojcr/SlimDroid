package dev.anjelojcr.slimdroid.shell

import android.content.pm.PackageManager
import android.os.Looper
import android.util.Log
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.lang.reflect.Method
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

object ShizukuEngine {
    private const val TAG = "ShizukuEngine"
    private const val STARTUP_BINDER_WAIT_MS = 650L
    const val REQUEST_CODE = 1001

    private val initialized = AtomicBoolean(false)
    private val startupWaitCompleted = AtomicBoolean(false)
    private val startupBinder = CountDownLatch(1)

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        startupBinder.countDown()
        startupWaitCompleted.set(true)
    }

    private val newProcessMethod: Method by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    fun init() {
        if (initialized.compareAndSet(false, true)) {
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                if (isAvailable()) {
                    startupBinder.countDown()
                }
            }
        }
    }

    private fun awaitStartupBinder() {
        init()
        if (isAvailable()) {
            startupBinder.countDown()
            startupWaitCompleted.set(true)
            return
        }
        // NEVER block the Android Main UI thread waiting for Shizuku binder!
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return
        }
        // Only perform the bounded startup wait once so repeated checks never stall.
        if (startupWaitCompleted.compareAndSet(false, true)) {
            runCatching {
                startupBinder.await(STARTUP_BINDER_WAIT_MS, TimeUnit.MILLISECONDS)
            }
        }
    }

    fun isAvailable(): Boolean {
        return runCatching { Shizuku.pingBinder() }.getOrDefault(false)
    }

    fun isPermissionGranted(): Boolean {
        return try {
            isAvailable() &&
                !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun hasPermission(): Boolean {
        awaitStartupBinder()
        return isPermissionGranted()
    }

    fun isPermissionDeniedForever(): Boolean {
        return try {
            isAvailable() &&
                !isPermissionGranted() &&
                !Shizuku.shouldShowRequestPermissionRationale()
        } catch (_: Throwable) {
            false
        }
    }

    fun isRunningAsRoot(): Boolean {
        return try {
            isPermissionGranted() && Shizuku.getUid() == 0
        } catch (_: Throwable) {
            false
        }
    }

    fun requestPermission() {
        runCatching {
            if (isAvailable() && !Shizuku.isPreV11()) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        }
    }

    fun execute(command: Array<String>): ShellResult {
        return try {
            if (!hasPermission()) {
                Log.d(TAG, "Shizuku permission not granted: ${command.joinToString(" ")}")
                return ShellResult(-1, "Shizuku permission not granted")
            }
            val process = newProcessMethod.invoke(null, command, null, null) as Process
            val result = ProcessStreamDrainer.runAndCollect(process)
            Log.d(TAG, "Shizuku exit=${result.exitCode} cmd=${command.joinToString(" ")}")
            result
        } catch (t: Throwable) {
            Log.e(TAG, "Shizuku execution error: ${command.joinToString(" ")}", t)
            ShellResult(-1, t.message ?: t.javaClass.simpleName)
        }
    }

    fun executeWithInput(command: Array<String>, stdin: InputStream): ShellResult {
        return try {
            if (!hasPermission()) {
                Log.d(TAG, "Shizuku permission not granted: ${command.joinToString(" ")}")
                return ShellResult(-1, "Shizuku permission not granted")
            }
            val process = newProcessMethod.invoke(null, command, null, null) as Process
            val result = ProcessStreamDrainer.runWithInput(process, stdin)
            Log.d(TAG, "Shizuku(stdin) exit=${result.exitCode} cmd=${command.joinToString(" ")}")
            result
        } catch (t: Throwable) {
            Log.e(TAG, "Shizuku(stdin) execution error: ${command.joinToString(" ")}", t)
            ShellResult(-1, t.message ?: t.javaClass.simpleName)
        }
    }
}
