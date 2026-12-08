package dev.anjelojcr.slimdroid.shell

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class ShellResult(
    val exitCode: Int,
    val output: String
) {
    val isSuccess: Boolean
        get() = exitCode == 0
}

internal object ProcessStreamDrainer {
    private const val MAX_OUTPUT_LINES = 2000
    private const val MAX_OUTPUT_CHARS = 64_000

    fun drainInto(stream: InputStream, sink: ArrayDeque<String>) {
        try {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    synchronized(sink) {
                        if (sink.size >= MAX_OUTPUT_LINES) {
                            sink.removeFirst()
                        }
                        sink.addLast(line)
                    }
                }
            }
        } catch (_: Exception) {
            // Stream closed or terminated when process exits
        }
    }

    fun truncate(lines: List<String>): String {
        val joined = lines.joinToString("\n")
        return if (joined.length <= MAX_OUTPUT_CHARS) {
            joined
        } else {
            joined.takeLast(MAX_OUTPUT_CHARS)
        }
    }

    fun runAndCollect(process: Process): ShellResult {
        return try {
            runCatching { process.outputStream.close() }
            val lines = ArrayDeque<String>()
            val stderrThread = Thread { drainInto(process.errorStream, lines) }
            stderrThread.start()
            drainInto(process.inputStream, lines)
            stderrThread.join()
            val exitCode = process.waitFor()
            val snapshot = synchronized(lines) { lines.toList() }
            ShellResult(exitCode, truncate(snapshot))
        } finally {
            runCatching { process.destroy() }
        }
    }

    fun runWithInput(process: Process, stdin: InputStream): ShellResult {
        return try {
            val lines = ArrayDeque<String>()
            val stdoutThread = Thread { drainInto(process.inputStream, lines) }
            val stderrThread = Thread { drainInto(process.errorStream, lines) }
            stdoutThread.start()
            stderrThread.start()
            runCatching {
                process.outputStream.use { out ->
                    stdin.copyTo(out)
                    out.flush()
                }
            }
            stdoutThread.join()
            stderrThread.join()
            val exitCode = process.waitFor()
            val snapshot = synchronized(lines) { lines.toList() }
            ShellResult(exitCode, truncate(snapshot))
        } finally {
            runCatching { process.destroy() }
        }
    }
}
