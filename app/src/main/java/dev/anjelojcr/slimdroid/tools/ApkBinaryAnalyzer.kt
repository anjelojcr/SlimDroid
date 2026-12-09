package dev.anjelojcr.slimdroid.tools

import android.os.Environment
import dev.anjelojcr.slimdroid.core.PackageArchiveHelper
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.ZipFile

data class X509CertDetails(
    val subject: String,
    val issuer: String,
    val serialHex: String,
    val sigAlgName: String,
    val validFrom: String,
    val validUntil: String,
    val publicKeyType: String,
    val publicKeyBits: Int,
    val sha256: String,
    val sha1: String,
    val md5: String
)

data class PackerDetectionResult(
    val isPacked: Boolean,
    val packerName: String,
    val evidence: List<String>
)

data class DexExplorationResult(
    val dexFilesCount: Int,
    val totalClasses: Int,
    val filteredClasses: List<String>,
    val interestingStrings: List<String>,
    val assetEntries: List<String>
)

object ApkPackerDetector {

    private data class SignatureRule(
        val name: String,
        val pathMatches: List<String>,
        val appClassPrefixes: List<String> = emptyList()
    )

    private val rules = listOf(
        SignatureRule(
            name = "360 Jiagu",
            pathMatches = listOf("libjiagu.so", "libjiagu_x86.so", "libjiagu_a64.so", "libprotectClass.so", "assets/libjiagu"),
            appClassPrefixes = listOf("com.stub.StubApp", "com.qihoo.util")
        ),
        SignatureRule(
            name = "Tencent Legu / YuAnQuan",
            pathMatches = listOf("libshella-", "libshellx-", "libtup.so", "libexec.so", "libexecmain.so", "assets/tosversion", "assets/0OO00l111l1l"),
            appClassPrefixes = listOf("com.tencent.StubShell")
        ),
        SignatureRule(
            name = "Bangcle / SecNeo",
            pathMatches = listOf("libsecexe.so", "libsecmain.so", "libDexHelper.so", "libDexHelper-x86.so", "assets/secData0.jar"),
            appClassPrefixes = listOf("com.secneo.apkwrapper", "com.bangcle")
        ),
        SignatureRule(
            name = "iJiami",
            pathMatches = listOf("libexec.so", "assets/ijiami.dat", "assets/ijm_lib", "assets/af.bin"),
            appClassPrefixes = listOf("com.shell.SuperApplication", "s.h.e.l.l.")
        ),
        SignatureRule(
            name = "Baidu Protect",
            pathMatches = listOf("libbaiduprotect.so", "assets/baiduprotect1.jar"),
            appClassPrefixes = listOf("com.baidu.protect")
        ),
        SignatureRule(
            name = "NetEase YiDun",
            pathMatches = listOf("libnesec.so", "assets/data.db"),
            appClassPrefixes = listOf("com.netease.nis.wrapper")
        ),
        SignatureRule(
            name = "KiwiSec",
            pathMatches = listOf("libkwscmm.so", "libkwscr.so", "libkwslinker.so")
        ),
        SignatureRule(
            name = "NaJia / AliGuard",
            pathMatches = listOf("libmobisec.so", "libsgmain.so", "libdemolish.so", "libzuma.so")
        ),
        SignatureRule(
            name = "DingXiang / TongFuDun",
            pathMatches = listOf("libx3g.so", "libegis.so", "libtfd.so")
        ),
        SignatureRule(
            name = "DexProtector / Virbox",
            pathMatches = listOf("libdexprotector", "libvirbox", "assets/dp.arm")
        ),
        SignatureRule(
            name = "ML_Core / Native DEX Loader",
            pathMatches = listOf("libml_core.so", "assets/core_model.tflite")
        )
    )

    fun detect(entryNames: Collection<String>, applicationClass: String? = null): PackerDetectionResult {
        val lowerEntries = entryNames.map { it.lowercase(Locale.ROOT) }
        val appCls = applicationClass.orEmpty()
        val matchedEvidence = mutableListOf<String>()
        var detectedName: String? = null

        for (rule in rules) {
            val hits = mutableListOf<String>()
            for (marker in rule.pathMatches) {
                val m = marker.lowercase(Locale.ROOT)
                entryNames.firstOrNull { it.lowercase(Locale.ROOT).contains(m) }?.let { hits.add(it) }
            }
            if (appCls.isNotBlank()) {
                for (prefix in rule.appClassPrefixes) {
                    if (appCls.startsWith(prefix)) hits.add("Application: $appCls")
                }
            }
            if (hits.isNotEmpty()) {
                if (detectedName == null) detectedName = rule.name
                matchedEvidence.addAll(hits)
            }
        }

        // Fallback heuristic: suspicious tiny stub classes.dex with no classes2.dex and obfuscated Application
        if (detectedName == null && lowerEntries.any { it.endsWith(".so") && it.contains("jiagu") }) {
            detectedName = "Generic Native Packer"
        }

        return if (detectedName != null) {
            PackerDetectionResult(true, detectedName, matchedEvidence.distinct())
        } else {
            PackerDetectionResult(false, "None", emptyList())
        }
    }
}

object X509CertInspector {

    fun inspect(certBytes: ByteArray?): X509CertDetails? {
        if (certBytes == null || certBytes.isEmpty()) return null
        return runCatching {
            val cf = CertificateFactory.getInstance("X.509")
            val cert = cf.generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val pubKey = cert.publicKey
            val bits = when (pubKey) {
                is RSAPublicKey -> pubKey.modulus.bitLength()
                is ECPublicKey -> pubKey.params?.order?.bitLength() ?: 0
                else -> pubKey.encoded?.size?.times(8) ?: 0
            }
            X509CertDetails(
                subject = cert.subjectX500Principal?.name.orEmpty(),
                issuer = cert.issuerX500Principal?.name.orEmpty(),
                serialHex = cert.serialNumber.toString(16).uppercase(Locale.US),
                sigAlgName = cert.sigAlgName.orEmpty(),
                validFrom = fmt.format(cert.notBefore),
                validUntil = fmt.format(cert.notAfter),
                publicKeyType = pubKey.algorithm.orEmpty(),
                publicKeyBits = bits,
                sha256 = digestHex(certBytes, "SHA-256"),
                sha1 = digestHex(certBytes, "SHA-1"),
                md5 = digestHex(certBytes, "MD5")
            )
        }.getOrNull()
    }

    fun fileDigestHex(file: File, algorithm: String): String {
        if (!file.exists() || !file.isFile) return "N/A"
        return runCatching {
            val md = MessageDigest.getInstance(algorithm)
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("N/A")
    }

    private fun digestHex(bytes: ByteArray, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm).digest(bytes)
        return md.joinToString(":") { "%02X".format(it) }
    }
}

/**
 * Pure Kotlin Android Binary XML (AXML) decoder for reading AndroidManifest.xml
 * directly from any installed APK without external libraries.
 */
object BinaryAxmlDecoder {

    private const val RES_STRING_POOL_TYPE = 0x0001
    private const val RES_XML_TYPE = 0x0003
    private const val RES_XML_START_NAMESPACE_TYPE = 0x0100
    private const val RES_XML_END_NAMESPACE_TYPE = 0x0101
    private const val RES_XML_START_ELEMENT_TYPE = 0x0102
    private const val RES_XML_END_ELEMENT_TYPE = 0x0103
    private const val RES_XML_CDATA_TYPE = 0x0104
    private const val RES_XML_RESOURCE_MAP_TYPE = 0x0180
    private const val FLAG_UTF8 = 0x00000100

    fun decodeFromApk(apkPath: String): String {
        if (apkPath.isBlank()) return ""
        return runCatching {
            ZipFile(apkPath).use { zip ->
                val entry = zip.getEntry("AndroidManifest.xml") ?: return@use ""
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                decode(bytes)
            }
        }.getOrElse { "<!-- Error reading AndroidManifest.xml: ${it.message} -->" }
    }

    fun exportToDownloads(packageName: String, xml: String): String? {
        if (xml.isBlank()) return null
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "${PackageArchiveHelper.EXPORT_DIR}/manifests"
        )
        return runCatching {
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "${packageName}_AndroidManifest.xml")
            outFile.writeText(xml, Charsets.UTF_8)
            outFile.absolutePath
        }.getOrNull()
    }

    fun decode(data: ByteArray): String {
        if (data.size < 8) return ""
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val rootType = buf.short.toInt() and 0xFFFF
        if (rootType != RES_XML_TYPE) {
            // Possibly already plain-text XML
            val asText = data.toString(Charsets.UTF_8)
            return if (asText.trimStart().startsWith("<")) asText else ""
        }
        val rootHeaderSize = buf.short.toInt() and 0xFFFF
        val totalSize = buf.int.coerceAtMost(data.size)

        var strings = emptyList<String>()
        val nsUriToPrefix = LinkedHashMap<String, String>()
        val pendingNs = mutableListOf<Pair<String, String>>()
        val sb = StringBuilder(8192)
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")

        var pos = rootHeaderSize
        var indent = 0

        while (pos + 8 <= totalSize) {
            val chunkType = readU16(data, pos)
            val headerSize = readU16(data, pos + 2)
            val chunkSize = readI32(data, pos + 4)
            if (chunkSize < 8 || pos + chunkSize > totalSize) break

            when (chunkType) {
                RES_STRING_POOL_TYPE -> {
                    strings = parseStringPool(data, pos, headerSize, chunkSize)
                }
                RES_XML_RESOURCE_MAP_TYPE -> {
                    // Resource ID map (not strictly required for tag/attr names)
                }
                RES_XML_START_NAMESPACE_TYPE -> {
                    if (pos + headerSize + 8 <= pos + chunkSize) {
                        val prefixIdx = readI32(data, pos + headerSize)
                        val uriIdx = readI32(data, pos + headerSize + 4)
                        val prefix = strings.getOrNull(prefixIdx).orEmpty()
                        val uri = strings.getOrNull(uriIdx).orEmpty()
                        if (prefix.isNotEmpty() && uri.isNotEmpty()) {
                            nsUriToPrefix[uri] = prefix
                            pendingNs.add(prefix to uri)
                        }
                    }
                }
                RES_XML_END_NAMESPACE_TYPE -> {
                    // Keep mapping until root ends
                }
                RES_XML_START_ELEMENT_TYPE -> {
                    val ext = pos + headerSize
                    if (ext + 20 <= pos + chunkSize) {
                        val nsIdx = readI32(data, ext)
                        val nameIdx = readI32(data, ext + 4)
                        val attrStart = readU16(data, ext + 8)
                        val attrSize = readU16(data, ext + 10)
                        val attrCount = readU16(data, ext + 12)

                        val tagName = qualifiedName(strings, nsUriToPrefix, nsIdx, nameIdx)
                        appendIndent(sb, indent)
                        sb.append('<').append(tagName)

                        if (pendingNs.isNotEmpty()) {
                            for ((p, u) in pendingNs) {
                                sb.append('\n')
                                appendIndent(sb, indent + 1)
                                sb.append("xmlns:").append(p).append("=\"").append(escapeXml(u)).append('"')
                            }
                            pendingNs.clear()
                        }

                        var attrPos = ext + attrStart
                        for (i in 0 until attrCount) {
                            if (attrPos + 20 > pos + chunkSize) break
                            val aNsIdx = readI32(data, attrPos)
                            val aNameIdx = readI32(data, attrPos + 4)
                            val aRawValIdx = readI32(data, attrPos + 8)
                            val valType = data[attrPos + 15].toInt() and 0xFF
                            val valData = readI32(data, attrPos + 16)

                            val attrName = qualifiedName(strings, nsUriToPrefix, aNsIdx, aNameIdx)
                            val attrVal = formatAttrValue(strings, aRawValIdx, valType, valData)
                            sb.append('\n')
                            appendIndent(sb, indent + 1)
                            sb.append(attrName).append("=\"").append(escapeXml(attrVal)).append('"')
                            attrPos += attrSize.coerceAtLeast(20)
                        }
                        sb.append(">\n")
                        indent++
                    }
                }
                RES_XML_END_ELEMENT_TYPE -> {
                    val ext = pos + headerSize
                    if (ext + 8 <= pos + chunkSize) {
                        indent = (indent - 1).coerceAtLeast(0)
                        val nsIdx = readI32(data, ext)
                        val nameIdx = readI32(data, ext + 4)
                        val tagName = qualifiedName(strings, nsUriToPrefix, nsIdx, nameIdx)
                        appendIndent(sb, indent)
                        sb.append("</").append(tagName).append(">\n")
                    }
                }
                RES_XML_CDATA_TYPE -> {
                    val ext = pos + headerSize
                    if (ext + 4 <= pos + chunkSize) {
                        val txtIdx = readI32(data, ext)
                        val txt = strings.getOrNull(txtIdx).orEmpty()
                        if (txt.isNotBlank()) {
                            appendIndent(sb, indent)
                            sb.append(escapeXml(txt)).append('\n')
                        }
                    }
                }
            }
            pos += chunkSize
        }

        return sb.toString()
    }

    private fun parseStringPool(data: ByteArray, chunkStart: Int, headerSize: Int, chunkSize: Int): List<String> {
        if (chunkStart + 28 > data.size) return emptyList()
        val stringCount = readI32(data, chunkStart + 8)
        val flags = readI32(data, chunkStart + 16)
        val stringsStart = readI32(data, chunkStart + 20)
        if (stringCount <= 0 || stringCount > 200_000) return emptyList()

        val isUtf8 = (flags and FLAG_UTF8) != 0
        val offsetsStart = chunkStart + headerSize
        val poolDataStart = chunkStart + stringsStart
        val chunkEnd = (chunkStart + chunkSize).coerceAtMost(data.size)

        val out = ArrayList<String>(stringCount)
        for (i in 0 until stringCount) {
            val offPos = offsetsStart + i * 4
            if (offPos + 4 > chunkEnd) {
                out.add("")
                continue
            }
            val relOff = readI32(data, offPos)
            val strPos = poolDataStart + relOff
            if (strPos < poolDataStart || strPos >= chunkEnd) {
                out.add("")
                continue
            }
            out.add(if (isUtf8) readUtf8PoolString(data, strPos, chunkEnd) else readUtf16PoolString(data, strPos, chunkEnd))
        }
        return out
    }

    private fun readUtf8PoolString(data: ByteArray, start: Int, limit: Int): String {
        var p = start
        // 1) UTF-16 char length (1 or 2 bytes)
        if (p >= limit) return ""
        val u16Len = data[p++].toInt() and 0xFF
        if ((u16Len and 0x80) != 0 && p < limit) p++
        // 2) UTF-8 byte length (1 or 2 bytes)
        if (p >= limit) return ""
        var byteLen = data[p++].toInt() and 0xFF
        if ((byteLen and 0x80) != 0 && p < limit) {
            byteLen = ((byteLen and 0x7F) shl 8) or (data[p++].toInt() and 0xFF)
        }
        val end = (p + byteLen).coerceAtMost(limit)
        return if (end > p) String(data, p, end - p, Charsets.UTF_8) else ""
    }

    private fun readUtf16PoolString(data: ByteArray, start: Int, limit: Int): String {
        var p = start
        if (p + 2 > limit) return ""
        var charLen = readU16(data, p)
        p += 2
        if ((charLen and 0x8000) != 0 && p + 2 <= limit) {
            charLen = ((charLen and 0x7FFF) shl 16) or readU16(data, p)
            p += 2
        }
        val byteLen = (charLen * 2).coerceAtMost((limit - p).coerceAtLeast(0))
        return if (byteLen > 0) String(data, p, byteLen, Charsets.UTF_16LE) else ""
    }

    private fun qualifiedName(
        strings: List<String>,
        nsMap: Map<String, String>,
        nsIdx: Int,
        nameIdx: Int
    ): String {
        val name = strings.getOrNull(nameIdx).orEmpty().ifBlank { "unknown" }
        val uri = strings.getOrNull(nsIdx)
        val prefix = if (!uri.isNullOrEmpty()) nsMap[uri] else null
        return if (!prefix.isNullOrEmpty()) "$prefix:$name" else name
    }

    private fun formatAttrValue(
        strings: List<String>,
        rawValIdx: Int,
        valType: Int,
        valData: Int
    ): String {
        if (rawValIdx >= 0) {
            strings.getOrNull(rawValIdx)?.let { return it }
        }
        return when (valType) {
            0x01 -> "@0x${Integer.toHexString(valData).padStart(8, '0')}" // TYPE_REFERENCE
            0x02 -> "?0x${Integer.toHexString(valData).padStart(8, '0')}" // TYPE_ATTRIBUTE
            0x03 -> strings.getOrNull(valData).orEmpty() // TYPE_STRING
            0x04 -> java.lang.Float.intBitsToFloat(valData).toString() // TYPE_FLOAT
            0x05 -> formatDimension(valData) // TYPE_DIMENSION
            0x06 -> "${complexToFloat(valData) * 100f}%" // TYPE_FRACTION
            0x10 -> valData.toString() // TYPE_INT_DEC
            0x11 -> "0x${Integer.toHexString(valData)}" // TYPE_INT_HEX
            0x12 -> (valData != 0).toString() // TYPE_INT_BOOLEAN
            in 0x1C..0x1F -> "#${Integer.toHexString(valData).uppercase(Locale.US).padStart(8, '0')}"
            else -> "0x${Integer.toHexString(valData)}"
        }
    }

    private fun formatDimension(complex: Int): String {
        val units = arrayOf("px", "dp", "sp", "pt", "in", "mm")
        val unit = units.getOrElse(complex and 0xF) { "px" }
        val v = complexToFloat(complex)
        return String.format(Locale.US, "%.1f%s", v, unit)
    }

    private fun complexToFloat(complex: Int): Float {
        val mantissa = (complex and 0xFFFFFF00.toInt()).toFloat()
        val radix = (complex shr 4) and 0x3
        val mult = when (radix) {
            0 -> 1f / 256f
            1 -> 1f / 32768f
            2 -> 1f / 8388608f
            else -> 1f / 2147483648f
        }
        return mantissa * mult
    }

    private fun appendIndent(sb: StringBuilder, depth: Int) {
        repeat(depth.coerceAtMost(24)) { sb.append("  ") }
    }

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

    private fun readU16(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)

    private fun readI32(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)
}

/**
 * Lightweight on-device DEX Class & Interesting Strings Explorer.
 * Parses standard Android DEX headers (035-041) directly from installed APKs.
 */
object DexExplorer {

    private val wellKnownPrefixes = listOf(
        "android.", "androidx.", "com.android.", "com.google.", "kotlin.", "kotlinx.",
        "java.", "javax.", "org.jetbrains.", "org.apache.", "org.intellij.",
        "okhttp3.", "okio.", "retrofit2.", "com.squareup.", "com.bumptech.",
        "io.reactivex.", "rx.", "com.fasterxml.", "com.facebook.", "org.json.",
        "dalvik.", "sun.", "com.airbnb.", "org.slf4j."
    )

    fun inspectApk(
        apkPath: String,
        skipCommonLibs: Boolean = true,
        maxClasses: Int = 500,
        maxStrings: Int = 300
    ): DexExplorationResult {
        if (apkPath.isBlank()) {
            return DexExplorationResult(0, 0, emptyList(), emptyList(), emptyList())
        }
        return runCatching {
            val allClasses = LinkedHashSet<String>()
            val interesting = LinkedHashSet<String>()
            val assets = mutableListOf<String>()
            var dexCount = 0
            var totalClassCount = 0

            ZipFile(apkPath).use { zip ->
                val entries = zip.entries().asSequence().toList()
                for (entry in entries) {
                    val name = entry.name
                    if (name.startsWith("assets/") && !entry.isDirectory) {
                        assets.add(name)
                    } else if (name.matches(Regex("""classes\d*\.dex"""))) {
                        dexCount++
                        if (entry.size in 112L..(28L * 1024L * 1024L)) {
                            val bytes = zip.getInputStream(entry).use { it.readBytes() }
                            val parsed = parseDexClassesAndStrings(
                                data = bytes,
                                skipCommonLibs = skipCommonLibs,
                                maxClasses = (maxClasses - allClasses.size).coerceAtLeast(0),
                                maxStrings = (maxStrings - interesting.size).coerceAtLeast(0)
                            )
                            totalClassCount += parsed.totalClassDefs
                            allClasses.addAll(parsed.classes)
                            interesting.addAll(parsed.interestingStrings)
                        }
                    }
                }
            }
            DexExplorationResult(
                dexFilesCount = dexCount,
                totalClasses = totalClassCount,
                filteredClasses = allClasses.sorted(),
                interestingStrings = interesting.toList(),
                assetEntries = assets.sorted()
            )
        }.getOrElse {
            DexExplorationResult(0, 0, emptyList(), emptyList(), emptyList())
        }
    }

    internal data class ParsedDexPart(
        val totalClassDefs: Int,
        val classes: List<String>,
        val interestingStrings: List<String>
    )

    internal fun parseDexClassesAndStrings(
        data: ByteArray,
        skipCommonLibs: Boolean,
        maxClasses: Int,
        maxStrings: Int
    ): ParsedDexPart {
        if (data.size < 112) return ParsedDexPart(0, emptyList(), emptyList())
        if (data[0] != 'd'.code.toByte() || data[1] != 'e'.code.toByte() ||
            data[2] != 'x'.code.toByte() || data[3] != '\n'.code.toByte()
        ) {
            return ParsedDexPart(0, emptyList(), emptyList())
        }

        val stringIdsSize = readI32(data, 56).coerceAtLeast(0)
        val stringIdsOff = readI32(data, 60)
        val typeIdsSize = readI32(data, 64).coerceAtLeast(0)
        val typeIdsOff = readI32(data, 68)
        val classDefsSize = readI32(data, 96).coerceAtLeast(0)
        val classDefsOff = readI32(data, 100)

        fun readStringByIndex(idx: Int): String? {
            if (idx < 0 || idx >= stringIdsSize) return null
            val idPos = stringIdsOff + idx * 4
            if (idPos < 0 || idPos + 4 > data.size) return null
            val strDataOff = readI32(data, idPos)
            if (strDataOff < 0 || strDataOff >= data.size) return null
            return readMutf8String(data, strDataOff)
        }

        fun readTypeByIndex(typeIdx: Int): String? {
            if (typeIdx < 0 || typeIdx >= typeIdsSize) return null
            val tPos = typeIdsOff + typeIdx * 4
            if (tPos < 0 || tPos + 4 > data.size) return null
            val descriptorIdx = readI32(data, tPos)
            return readStringByIndex(descriptorIdx)
        }

        val classes = mutableListOf<String>()
        if (maxClasses > 0 && classDefsOff > 0) {
            for (i in 0 until classDefsSize) {
                val cPos = classDefsOff + i * 32
                if (cPos + 4 > data.size) break
                val classIdx = readI32(data, cPos)
                val desc = readTypeByIndex(classIdx) ?: continue
                val clean = formatDexType(desc) ?: continue
                if (skipCommonLibs && wellKnownPrefixes.any { clean.startsWith(it) }) continue
                classes.add(clean)
                if (classes.size >= maxClasses) break
            }
        }

        val interestingStrings = mutableListOf<String>()
        if (maxStrings > 0 && stringIdsOff > 0) {
            val scanLimit = stringIdsSize.coerceAtMost(25_000)
            for (i in 0 until scanLimit) {
                val s = readStringByIndex(i) ?: continue
                if (s.length !in 6..220) continue
                if (isInterestingString(s)) {
                    interestingStrings.add(s)
                    if (interestingStrings.size >= maxStrings) break
                }
            }
        }

        return ParsedDexPart(classDefsSize, classes, interestingStrings)
    }

    internal fun formatDexType(descriptor: String): String? {
        if (!descriptor.startsWith("L") || !descriptor.endsWith(";")) return null
        return descriptor.substring(1, descriptor.length - 1).replace('/', '.')
    }

    private fun isInterestingString(s: String): Boolean {
        return s.startsWith("https://") ||
            s.startsWith("http://") ||
            s.startsWith("content://") ||
            s.startsWith("android.intent.action.") ||
            s.startsWith("/system/") ||
            s.startsWith("/data/") ||
            s.contains("api.", ignoreCase = true) ||
            s.contains(".so") ||
            s.contains(".tflite") ||
            s.contains("su ") ||
            s.contains("dumpsys ")
    }

    private fun readMutf8String(data: ByteArray, offset: Int): String {
        var p = offset
        // Skip ULEB128 utf16_size
        var shift = 0
        while (p < data.size && shift < 35) {
            val b = data[p++].toInt() and 0xFF
            if ((b and 0x80) == 0) break
            shift += 7
        }
        val start = p
        var end = p
        val cap = (start + 512).coerceAtMost(data.size)
        while (end < cap && data[end] != 0.toByte()) {
            end++
        }
        return if (end > start) String(data, start, end - start, Charsets.UTF_8) else ""
    }

    private fun readI32(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)
}
