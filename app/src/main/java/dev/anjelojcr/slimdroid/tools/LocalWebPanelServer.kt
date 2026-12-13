package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import kotlin.concurrent.thread

/**
 * Ephemeral Foreground-Only LAN Web Panel (Zero Background Service!).
 * Runs strictly while LocalWebPanelScreen is open, protected by a random 6-digit PIN per session.
 * Auto-stops immediately when the user closes the screen or taps Stop.
 */
object LocalWebPanelServer {
    private const val MAX_SHELL_BODY = 16_384
    private const val MAX_APK_UPLOAD_BYTES = 200L * 1024L * 1024L
    private const val MAX_BAD_PIN_ATTEMPTS = 8
    private val safePkgRe = Regex("^[a-zA-Z0-9._]+$")

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile var isRunning: Boolean = false
        private set
    @Volatile var sessionPin: String = ""
        private set
    @Volatile var activePort: Int = 8787
        private set
    @Volatile var requestCount: Int = 0
        private set
    @Volatile var allowShell: Boolean = false
    @Volatile var allowInstall: Boolean = true
    @Volatile private var badPinAttempts: Int = 0

    fun getLocalWifiIp(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .sortedByDescending { it.name.startsWith("wlan") || it.name.startsWith("ap") }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    }.getOrNull()

    internal fun generatePin(): String {
        val n = SecureRandom().nextInt(900_000) + 100_000
        return n.toString()
    }

    internal fun verifyPin(provided: String?, expected: String): Boolean {
        if (provided.isNullOrBlank() || expected.isBlank()) return false
        return MessageDigest.isEqual(
            provided.trim().toByteArray(StandardCharsets.UTF_8),
            expected.toByteArray(StandardCharsets.UTF_8)
        )
    }

    fun start(context: Context, preferredPort: Int = 8787): Boolean {
        if (isRunning) return true
        val appCtx = context.applicationContext
        val sock = runCatching { ServerSocket(preferredPort) }.getOrNull()
            ?: runCatching { ServerSocket(0) }.getOrNull()
            ?: return false
        serverSocket = sock
        activePort = sock.localPort
        sessionPin = generatePin()
        requestCount = 0
        badPinAttempts = 0
        isRunning = true

        thread(name = "DroidForge-WebPanel", isDaemon = true) {
            while (isRunning && !sock.isClosed) {
                val client = runCatching { sock.accept() }.getOrNull() ?: break
                thread(name = "DroidForge-WebClient", isDaemon = true) {
                    handleClient(appCtx, client)
                }
            }
        }
        return true
    }

    fun stop() {
        isRunning = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        sessionPin = ""
    }

    private fun handleClient(context: Context, socket: Socket) {
        socket.use { s ->
            s.soTimeout = 15_000
            val input = BufferedInputStream(s.getInputStream())
            val out = s.getOutputStream()

            val requestLine = readAsciiLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.ROOT)
            val fullTarget = parts[1]
            val path = fullTarget.substringBefore("?")
            val queryStr = fullTarget.substringAfter("?", "")

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readAsciiLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase(Locale.ROOT)] =
                        line.substring(colon + 1).trim()
                }
            }

            requestCount++

            if (method == "GET" && (path == "/" || path == "/index.html")) {
                writeResponse(out, 200, "text/html; charset=utf-8", buildDashboardHtml().toByteArray(StandardCharsets.UTF_8))
                return
            }

            if (badPinAttempts >= MAX_BAD_PIN_ATTEMPTS) {
                writeJson(out, 429, JSONObject().put("error", "Too many invalid PIN attempts. Restart Web Panel on phone."))
                return
            }

            val pinHeader = headers["x-pin"] ?: parseQueryParam(queryStr, "pin")
            if (!verifyPin(pinHeader, sessionPin)) {
                badPinAttempts++
                writeJson(out, 401, JSONObject().put("error", "Invalid or missing 6-digit PIN"))
                return
            }

            when {
                method == "GET" && path == "/api/info" -> {
                    val ram = SystemMetricsReader.readFastRamOnly(context)
                    val bat = BatteryHealthManager.readFastLocal(context)
                    val bg = ZeroBackgroundGuard.inspectActiveServices(false)
                    val obj = JSONObject().apply {
                        put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
                        put("android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        put("abi", Build.SUPPORTED_ABIS?.firstOrNull() ?: "unknown")
                        put("ramUsedMb", ram.usedRamMb)
                        put("ramTotalMb", ram.totalRamMb)
                        put("batteryPct", bat.levelPct)
                        put("batteryTempC", bat.tempCelsius.toDouble())
                        put("privileged", CommandExecutor.hasPrivilegedAccess(probeRoot = false))
                        put("bgServices", bg.activeCount)
                        put("allowShell", allowShell)
                        put("allowInstall", allowInstall)
                    }
                    writeJson(out, 200, obj)
                }

                method == "GET" && path == "/api/doctor" -> {
                    val rep = SystemDoctorManager.runFullDiagnosis(context)
                    val arr = JSONArray()
                    rep.incidents.forEach { inc ->
                        arr.put(
                            JSONObject().apply {
                                put("severity", inc.severity.name)
                                put("category", inc.category.labelEs)
                                put("title", inc.titleEs)
                                put("detail", inc.explanationEs)
                                put("fix", inc.solutionEs)
                                put("pkg", inc.culpritPackage ?: "")
                                put("raw", inc.rawEvidence)
                            }
                        )
                    }
                    val obj = JSONObject().apply {
                        put("critical", rep.criticalCount)
                        put("high", rep.highCount)
                        put("privileged", rep.hasPrivilegedLogs)
                        put("overlays", JSONArray(rep.activeOverlayPackages))
                        put("incidents", arr)
                    }
                    writeJson(out, 200, obj)
                }

                method == "GET" && path == "/api/logcat" -> {
                    val entries = LogcatManager.readRecent(120)
                    val arr = JSONArray()
                    entries.forEach { e ->
                        arr.put("[${e.timestamp}] ${e.level}/${e.tag}: ${e.message}")
                    }
                    writeJson(out, 200, JSONObject().put("lines", arr))
                }

                method == "POST" && path == "/api/shell" -> {
                    if (!allowShell) {
                        writeJson(out, 403, JSONObject().put("error", "Remote Shell toggle is disabled on phone"))
                        return
                    }
                    val len = headers["content-length"]?.toIntOrNull()?.coerceIn(0, MAX_SHELL_BODY) ?: 0
                    val body = readExactBytes(input, len).toString(StandardCharsets.UTF_8)
                    val cmd = runCatching { JSONObject(body).optString("cmd", "") }.getOrDefault(body).trim()
                    if (cmd.isBlank()) {
                        writeJson(out, 400, JSONObject().put("error", "Empty command"))
                        return
                    }
                    val res = CommandExecutor.execute(arrayOf("sh", "-c", cmd))
                    writeJson(out, 200, JSONObject().put("exitCode", res.exitCode).put("output", res.output))
                }

                method == "GET" && path == "/api/apps" -> {
                    val pm = context.packageManager
                    val arr = JSONArray()
                    pm.getInstalledApplications(0)
                        .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                        .sortedBy { pm.getApplicationLabel(it).toString().lowercase(Locale.ROOT) }
                        .take(150)
                        .forEach { ai ->
                            arr.put(
                                JSONObject().apply {
                                    put("pkg", ai.packageName)
                                    put("name", pm.getApplicationLabel(ai).toString())
                                }
                            )
                        }
                    writeJson(out, 200, JSONObject().put("apps", arr))
                }

                method == "GET" && path == "/api/pull-apk" -> {
                    val pkg = parseQueryParam(queryStr, "pkg").orEmpty()
                    if (!safePkgRe.matches(pkg)) {
                        writeJson(out, 400, JSONObject().put("error", "Invalid package name"))
                        return
                    }
                    val apkFile = runCatching {
                        File(context.packageManager.getApplicationInfo(pkg, 0).sourceDir)
                    }.getOrNull()
                    if (apkFile == null || !apkFile.exists() || !apkFile.canRead()) {
                        writeJson(out, 404, JSONObject().put("error", "APK not accessible"))
                        return
                    }
                    val header = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: application/vnd.android.package-archive\r\n" +
                        "Content-Disposition: attachment; filename=\"$pkg.apk\"\r\n" +
                        "Content-Length: ${apkFile.length()}\r\n" +
                        "Connection: close\r\n\r\n"
                    out.write(header.toByteArray(StandardCharsets.US_ASCII))
                    apkFile.inputStream().use { ins -> ins.copyTo(out, 32768) }
                    out.flush()
                }

                method == "POST" && path == "/api/upload-apk" -> {
                    if (!allowInstall) {
                        writeJson(out, 403, JSONObject().put("error", "APK upload/install toggle is disabled on phone"))
                        return
                    }
                    val len = headers["content-length"]?.toLongOrNull() ?: -1L
                    if (len <= 0L || len > MAX_APK_UPLOAD_BYTES) {
                        writeJson(out, 413, JSONObject().put("error", "Invalid or oversized APK payload (max 200 MB)"))
                        return
                    }
                    val rawName = (headers["x-filename"] ?: "pc_upload.apk")
                        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                        .ifBlank { "pc_upload.apk" }
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "DroidForge/Incoming"
                    ).apply { mkdirs() }
                    val saved = File(dir, rawName)
                    FileOutputStream(saved).use { fos ->
                        val buf = ByteArray(32768)
                        var remaining = len
                        while (remaining > 0) {
                            val toRead = minOf(buf.size.toLong(), remaining).toInt()
                            val n = input.read(buf, 0, toRead)
                            if (n <= 0) break
                            fos.write(buf, 0, n)
                            remaining -= n
                        }
                    }
                    val installOut = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
                        ShellApkInstaller.installFromUris(context, listOf(Uri.fromFile(saved)), InstallOptions())
                    } else {
                        InstallOutcome(false, "Saved to ${saved.absolutePath} (enable Shizuku/Root for silent install)")
                    }
                    writeJson(
                        out,
                        200,
                        JSONObject()
                            .put("savedPath", saved.absolutePath)
                            .put("installed", installOut.success)
                            .put("message", installOut.message)
                    )
                }

                else -> writeJson(out, 404, JSONObject().put("error", "Not found"))
            }
        }
    }

    internal fun parseQueryParam(query: String, key: String): String? {
        if (query.isBlank()) return null
        for (pair in query.split("&")) {
            val eq = pair.indexOf('=')
            if (eq > 0 && pair.substring(0, eq) == key) {
                return runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrNull()
            }
        }
        return null
    }

    private fun readAsciiLine(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream(128)
        while (true) {
            val b = input.read()
            if (b == -1) return if (baos.size() == 0) null else baos.toString("ISO-8859-1")
            if (b == '\n'.code) break
            if (b != '\r'.code) baos.write(b)
            if (baos.size() > 8192) break
        }
        return baos.toString("ISO-8859-1")
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val n = input.read(out, offset, length - offset)
            if (n <= 0) break
            offset += n
        }
        return if (offset == length) out else out.copyOf(offset)
    }

    private fun writeJson(out: OutputStream, status: Int, json: JSONObject) {
        writeResponse(out, status, "application/json; charset=utf-8", json.toString().toByteArray(StandardCharsets.UTF_8))
    }

    private fun writeResponse(out: OutputStream, status: Int, contentType: String, body: ByteArray) {
        val reason = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            413 -> "Payload Too Large"
            429 -> "Too Many Requests"
            else -> "Error"
        }
        val header = "HTTP/1.1 $status $reason\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        out.write(header.toByteArray(StandardCharsets.US_ASCII))
        out.write(body)
        out.flush()
    }

    private fun buildDashboardHtml(): String = """
<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>DroidForge v5.0 — Panel Web Local</title>
<style>
body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:#0b1120;color:#e2e8f0;padding:18px}
.wrap{max-width:980px;margin:auto;display:grid;gap:14px}
.card{background:#111827;border:1px solid #1f2937;border-radius:16px;padding:16px}
h1,h2{margin:0 0 8px 0} .muted{color:#94a3b8;font-size:13px}
.row{display:flex;gap:8px;flex-wrap:wrap;align-items:center}
input,button{padding:10px 12px;border-radius:10px;border:1px solid #334155;background:#0f172a;color:#f8fafc;font-size:14px}
button{background:#2563eb;border:none;cursor:pointer;font-weight:600} button:hover{background:#1d4ed8}
pre{background:#020617;padding:12px;border-radius:10px;overflow:auto;max-height:280px;font-size:12px;color:#cbd5e1}
.pill{background:#1e293b;padding:4px 10px;border-radius:999px;font-size:12px}
</style>
</head>
<body>
<div class="wrap">
  <div class="card">
    <h1>DroidForge v5.0 — Panel Web Local (LAN)</h1>
    <div class="muted">Sesión temporal sin segundo plano. Ingresa el PIN de 6 dígitos que muestra tu teléfono.</div>
    <div class="row" style="margin-top:10px">
      <input id="pin" placeholder="PIN 6 dígitos" maxlength="6" style="width:160px">
      <button onclick="loadAll()">Conectar</button>
      <span id="status" class="pill">Desconectado</span>
    </div>
    <div id="info" class="row" style="margin-top:10px"></div>
  </div>
  <div class="card">
    <h2>Doctor de Errores</h2>
    <button onclick="loadDoctor()">Escanear fallos</button>
    <pre id="doctorOut">Pulsa Escanear fallos…</pre>
  </div>
  <div class="card">
    <h2>Enviar e Instalar APK desde PC</h2>
    <div class="row"><input type="file" id="apkFile" accept=".apk,.apks,.xapk"><button onclick="uploadApk()">Subir e Instalar</button></div>
    <pre id="apkOut">Listo.</pre>
  </div>
  <div class="card">
    <h2>Consola Shell</h2>
    <div class="row"><input id="cmd" placeholder="pm list packages -3" style="flex:1"><button onclick="runShell()">Ejecutar</button></div>
    <pre id="shellOut">Activa 'Shell remoto' en el teléfono para ejecutar comandos.</pre>
  </div>
  <div class="card">
    <h2>Logcat reciente & Extraer APKs</h2>
    <div class="row"><button onclick="loadLogcat()">Cargar Logcat</button><button onclick="loadApps()">Listar Apps</button></div>
    <pre id="logOut">—</pre>
    <div id="appsList" class="row" style="margin-top:8px"></div>
  </div>
</div>
<script>
const p=()=>document.getElementById('pin').value.trim();
async function api(url,opt={}){opt.headers=Object.assign({'X-Pin':p()},opt.headers||{});const r=await fetch(url,opt);const j=await r.json();if(!r.ok)throw new Error(j.error||r.status);return j;}
async function loadAll(){try{const i=await api('/api/info');document.getElementById('status').textContent='Conectado ✓';
document.getElementById('info').innerHTML='<span class="pill">'+i.device+'</span><span class="pill">Android '+i.android+'</span><span class="pill">RAM '+i.ramUsedMb+'/'+i.ramTotalMb+' MB</span><span class="pill">Bat '+i.batteryPct+'% ('+i.batteryTempC+'°C)</span><span class="pill">BG: '+i.bgServices+'</span>';}
catch(e){document.getElementById('status').textContent='Error: '+e.message;}}
async function loadDoctor(){const el=document.getElementById('doctorOut');el.textContent='Escaneando…';try{const d=await api('/api/doctor');el.textContent=d.incidents.length?d.incidents.map((x,i)=>(i+1)+'. ['+x.severity+'] '+x.title+'\n   '+x.detail+'\n   Fix: '+x.fix).join('\n\n'):'Sin fallos críticos detectados.';}catch(e){el.textContent=e.message;}}
async function loadLogcat(){const el=document.getElementById('logOut');try{const d=await api('/api/logcat');el.textContent=d.lines.join('\n');}catch(e){el.textContent=e.message;}}
async function runShell(){const el=document.getElementById('shellOut');try{const d=await api('/api/shell',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({cmd:document.getElementById('cmd').value})});el.textContent='[exit '+d.exitCode+']\n'+d.output;}catch(e){el.textContent=e.message;}}
async function uploadApk(){const f=document.getElementById('apkFile').files[0];if(!f)return;const el=document.getElementById('apkOut');el.textContent='Subiendo '+f.name+'…';try{const r=await fetch('/api/upload-apk',{method:'POST',headers:{'X-Pin':p(),'X-Filename':f.name},body:f});const d=await r.json();el.textContent=JSON.stringify(d,null,2);}catch(e){el.textContent=e.message;}}
async function loadApps(){const c=document.getElementById('appsList');try{const d=await api('/api/apps');c.innerHTML=d.apps.map(a=>'<a class="pill" style="color:#93c5fd;text-decoration:none" href="/api/pull-apk?pkg='+encodeURIComponent(a.pkg)+'&pin='+encodeURIComponent(p())+'">⬇ '+a.name+'</a>').join('');}catch(e){c.textContent=e.message;}}
</script>
</body></html>
""".trimIndent()
}
