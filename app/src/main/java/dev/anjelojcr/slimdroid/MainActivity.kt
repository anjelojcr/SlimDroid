package dev.anjelojcr.slimdroid

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.ShizukuEngine
import dev.anjelojcr.slimdroid.tools.HiddenSettingsCatalogManager
import dev.anjelojcr.slimdroid.tools.HomeCustomizationManager
import dev.anjelojcr.slimdroid.tools.HomeShortcutPinManager
import dev.anjelojcr.slimdroid.ui.SlimDroidRoot
import dev.anjelojcr.slimdroid.ui.theme.SlimDroidTheme
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private var shizukuSignal by mutableIntStateOf(0)
    private var themeSignal by mutableIntStateOf(0)
    private var shortcutToolRoute by mutableStateOf<String?>(null)
    private var shortcutSignal by mutableIntStateOf(0)

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        shizukuSignal++
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shizukuSignal++
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == ShizukuEngine.REQUEST_CODE) {
                shizukuSignal++
                if (grantResult != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, R.string.toast_shizuku_denied, Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CommandExecutor.init(this)
        handleShortcutIntent(intent)

        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }

        setContent {
            val dynamic = themeSignal.let { SystemSettingsManager.isDynamicColor(this) }
            val pureBlack = themeSignal.let { SystemSettingsManager.isPureBlack(this) }
            val palette = themeSignal.let { HomeCustomizationManager.loadConfig(this).palette }
            SlimDroidTheme(dynamicColor = dynamic, pureBlack = pureBlack, palette = palette) {
                SlimDroidRoot(
                    shizukuSignal = shizukuSignal,
                    onThemeChanged = { themeSignal++ },
                    onLanguageChanged = { recreate() },
                    shortcutToolRoute = shortcutToolRoute,
                    shortcutSignal = shortcutSignal,
                    themeSignal = themeSignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        intent ?: return
        val tool = intent.getStringExtra(HomeShortcutPinManager.EXTRA_OPEN_TOOL)
        if (!tool.isNullOrBlank()) {
            shortcutToolRoute = tool
            shortcutSignal++
            return
        }
        val hiddenId = intent.getStringExtra(HomeShortcutPinManager.EXTRA_HIDDEN_ID)
        if (!hiddenId.isNullOrBlank()) {
            val entry = HiddenSettingsCatalogManager.curatedEntries.firstOrNull { it.id == hiddenId }
            if (entry != null) {
                thread(name = "HiddenShortcutLaunch", isDaemon = true) {
                    val (ok, _) = HiddenSettingsCatalogManager.launchEntry(this@MainActivity, entry)
                    if (!ok) {
                        runOnUiThread {
                            Toast.makeText(
                                this@MainActivity,
                                AppLocaleManager.tr(this@MainActivity, "No disponible en esta ROM (prueba Shizuku/Root)", "Unavailable on this ROM (try Shizuku/Root)"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
            return
        }
        val hiddenPkg = intent.getStringExtra(HomeShortcutPinManager.EXTRA_HIDDEN_PKG)
        val hiddenCls = intent.getStringExtra(HomeShortcutPinManager.EXTRA_HIDDEN_CLS)
        if (!hiddenPkg.isNullOrBlank() && !hiddenCls.isNullOrBlank()) {
            thread(name = "HiddenActShortcutLaunch", isDaemon = true) {
                val (ok, _) = HiddenSettingsCatalogManager.launchActivityComponent(this@MainActivity, hiddenPkg, hiddenCls, exported = true)
                if (!ok) {
                    runOnUiThread {
                        Toast.makeText(
                            this@MainActivity,
                            AppLocaleManager.tr(this@MainActivity, "Requiere Shizuku o Root para abrir esta actividad", "Requires Shizuku or Root to launch this activity"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            return
        }
        val shellCmd = intent.getStringExtra(HomeShortcutPinManager.EXTRA_SHELL_CMD)
        if (!shellCmd.isNullOrBlank()) {
            val label = intent.getStringExtra(HomeShortcutPinManager.EXTRA_SHELL_LABEL).orEmpty().ifBlank { "Shell" }
            thread(name = "ShellShortcutRun", isDaemon = true) {
                val res = CommandExecutor.execute(arrayOf("sh", "-c", shellCmd))
                val msg = if (res.isSuccess) {
                    AppLocaleManager.tr(this@MainActivity, "✓ $label ejecutado", "✓ $label completed")
                } else {
                    AppLocaleManager.tr(this@MainActivity, "✗ $label falló (Shizuku/Root)", "✗ $label failed (Shizuku/Root)")
                }
                runOnUiThread {
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        shizukuSignal++
    }

    override fun onDestroy() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        }
        super.onDestroy()
    }
}
