package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.ApkPackerDetector
import dev.anjelojcr.slimdroid.tools.BinaryAxmlDecoder
import dev.anjelojcr.slimdroid.tools.ColorFormatHelper
import dev.anjelojcr.slimdroid.tools.DevUtilityLab
import dev.anjelojcr.slimdroid.tools.DexExplorer
import dev.anjelojcr.slimdroid.tools.ScreenTextExtractor
import dev.anjelojcr.slimdroid.tools.SystemInfoProReader
import dev.anjelojcr.slimdroid.tools.UiHierarchyNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DevToolsProEnginesTest {

    @Test
    fun packerDetectorIdentifiesMlCoreAnd360AndCleanApks() {
        val mlCore = ApkPackerDetector.detect(
            listOf("AndroidManifest.xml", "assets/core_model.tflite", "lib/arm64-v8a/libml_core.so"),
            "o.o"
        )
        assertTrue(mlCore.isPacked)
        assertTrue(mlCore.packerName.contains("ML_Core"))

        val jiagu = ApkPackerDetector.detect(
            listOf("lib/arm64-v8a/libjiagu.so", "classes.dex"),
            "com.stub.StubApp"
        )
        assertTrue(jiagu.isPacked)
        assertEquals("360 Jiagu", jiagu.packerName)

        val clean = ApkPackerDetector.detect(
            listOf("AndroidManifest.xml", "classes.dex", "lib/arm64-v8a/libnative.so"),
            "dev.anjelojcr.slimdroid.SlimDroidApp"
        )
        assertFalse(clean.isPacked)
        assertEquals("None", clean.packerName)
    }

    @Test
    fun colorFormatHelperComputesHexCmykHslAndParsesHex() {
        val pureBlue = ColorFormatHelper.analyze(0xFF0080FF.toInt())
        assertEquals("#0080FF", pureBlue.hexRgb)
        assertEquals("#FF0080FF", pureBlue.hexArgb)
        assertEquals(0, pureBlue.red)
        assertEquals(128, pureBlue.green)
        assertEquals(255, pureBlue.blue)
        assertTrue(pureBlue.cmyk.contains("C 100%"))
        assertTrue(pureBlue.hsl.contains("H 210°"))

        assertEquals(0xFFFFA500.toInt(), ColorFormatHelper.parseHexColor("#FFA500"))
        assertEquals(0x80112233.toInt(), ColorFormatHelper.parseHexColor("80112233"))
        assertNull(ColorFormatHelper.parseHexColor("not-a-color"))
    }

    @Test
    fun devUtilityLabFormatsAndMinifiesAndValidatesJson() {
        val (pretty, err1) = DevUtilityLab.formatJson("{\"a\":1,\"b\":[true,null,\"hi\"]}", 2)
        assertNull(err1)
        assertNotNull(pretty)
        assertTrue(pretty!!.contains("\n  \"a\": 1"))

        val (mini, err2) = DevUtilityLab.minifyJson(pretty)
        assertNull(err2)
        assertEquals("{\"a\":1,\"b\":[true,null,\"hi\"]}", mini)

        val (bad, err3) = DevUtilityLab.formatJson("{\"unterminated\": [1, 2")
        assertNull(bad)
        assertNotNull(err3)
    }

    @Test
    fun devUtilityLabHashesAndBase64AndMultilineOps() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", DevUtilityLab.hashHex("abc", "MD5"))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", DevUtilityLab.hashHex("abc", "SHA-256"))

        val encoded = DevUtilityLab.base64Encode("DroidForge v4.1!")
        assertEquals("DroidForge v4.1!", DevUtilityLab.base64Decode(encoded))

        val cleaned = DevUtilityLab.deduplicateLines(
            DevUtilityLab.removeBlankLines(
                DevUtilityLab.trimLines("  b \n\n a \n b ")
            )
        )
        assertEquals("b\na", cleaned)
        assertEquals("a\nb", DevUtilityLab.sortLines(cleaned))
        assertEquals("b\na", DevUtilityLab.reverseLines("a\nb"))
        assertEquals("-a!\n-b!", DevUtilityLab.wrapLines("a\nb", "-", "!"))
        val st = DevUtilityLab.stats("hello world\n\nfoo")
        assertEquals(3, st.lines)
        assertEquals(2, st.nonEmptyLines)
        assertEquals(3, st.words)
    }

    @Test
    fun systemInfoGetPropParserAndScreenTextExtractorAndDexTypeFormat() {
        val props = SystemInfoProReader.parseGetProp(
            "[ro.build.version.release]: [15]\n[ro.product.model]: [Pixel 9 Pro]\n"
        )
        assertEquals(2, props.size)
        assertEquals("ro.build.version.release", props[0].key)
        assertEquals("15", props[0].value)

        val nodes = listOf(
            UiHierarchyNode("TextView", "title", "Hola Mundo", "", "pkg", "[0,0][100,50]", 100, 50, false, true),
            UiHierarchyNode("ImageView", "icon", "", "Cerrar menú", "pkg", "[0,0][48,48]", 48, 48, true, true),
            UiHierarchyNode("View", "", "", "", "pkg", "[0,0][10,10]", 10, 10, false, true)
        )
        val texts = ScreenTextExtractor.extractFromNodes(nodes)
        assertEquals(2, texts.size)
        assertEquals("Hola Mundo", texts[0].text)
        assertEquals("Cerrar menú", texts[1].text)

        assertEquals("dev.anjelojcr.slimdroid.MainActivity", DexExplorer.formatDexType("Ldev/anjelojcr/slimdroid/MainActivity;"))
        assertEquals("<manifest/>", BinaryAxmlDecoder.decode("<manifest/>".toByteArray()))
    }
}
