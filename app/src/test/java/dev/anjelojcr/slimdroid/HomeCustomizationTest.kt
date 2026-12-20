package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.HomeBgPreset
import dev.anjelojcr.slimdroid.tools.HomeCustomizationConfig
import dev.anjelojcr.slimdroid.tools.HomeCustomizationManager
import dev.anjelojcr.slimdroid.tools.HomeSection
import dev.anjelojcr.slimdroid.tools.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCustomizationTest {

    @Test
    fun configSerializeAndParseRoundtripWithClampingAndLegacyIgnored() {
        val original = HomeCustomizationConfig(
            palette = ThemePalette.EMERALD,
            bgPreset = HomeBgPreset.AURORA_GREEN,
            bgDimAlpha = 0.99f, // should clamp to 0.85f
            cardOpacity = 0.20f, // should clamp to 0.55f
            applyBgAppWide = true,
            customHeaderTitle = "Mi DroidForge Pro",
            sectionOrder = listOf(HomeSection.PRO_SHORTCUTS, HomeSection.TELEMETRY),
            hiddenSections = setOf(HomeSection.DPI_DENSITY),
            proToolRouteNames = listOf("SYSTEM_DOCTOR", "LOCAL_WEB_PANEL")
        )
        val json = HomeCustomizationManager.serializeConfig(original)
        val parsed = HomeCustomizationManager.parseConfig(json)

        assertEquals(ThemePalette.EMERALD, parsed.palette)
        assertEquals(HomeBgPreset.AURORA_GREEN, parsed.bgPreset)
        assertEquals(0.85f, parsed.bgDimAlpha, 0.001f)
        assertEquals(0.55f, parsed.cardOpacity, 0.001f)
        assertTrue(parsed.applyBgAppWide)
        assertEquals("Mi DroidForge Pro", parsed.customHeaderTitle)
        assertEquals(HomeSection.PRO_SHORTCUTS, parsed.sectionOrder[0])
        assertEquals(HomeSection.TELEMETRY, parsed.sectionOrder[1])
        assertEquals(HomeSection.entries.size, parsed.sectionOrder.size)
        assertEquals(setOf(HomeSection.DPI_DENSITY), parsed.hiddenSections)
        assertEquals(listOf("SYSTEM_DOCTOR", "LOCAL_WEB_PANEL"), parsed.proToolRouteNames)

        // Legacy v5.1.0 JSON containing removed PINNED_APPS parses safely without failing
        val legacy = """{"palette":"AMETHYST","sectionOrder":["PINNED_APPS","TELEMETRY"],"pinnedAppPackages":["com.whatsapp"]}"""
        val parsedLegacy = HomeCustomizationManager.parseConfig(legacy)
        assertEquals(ThemePalette.AMETHYST, parsedLegacy.palette)
        assertEquals(HomeSection.TELEMETRY, parsedLegacy.sectionOrder[0])
        assertEquals(HomeSection.entries.size, parsedLegacy.sectionOrder.size)
    }

    @Test
    fun normalizeAndMoveSectionHandleDuplicatesAndBounds() {
        val normalized = HomeCustomizationManager.normalizeSectionOrder(
            listOf(HomeSection.PRO_SHORTCUTS, HomeSection.PRO_SHORTCUTS, HomeSection.QUICK_CONTROLS)
        )
        assertEquals(HomeSection.PRO_SHORTCUTS, normalized[0])
        assertEquals(HomeSection.QUICK_CONTROLS, normalized[1])
        assertEquals(HomeSection.entries.size, normalized.size)

        // Cannot move index 0 upward
        val clampedUp = HomeCustomizationManager.moveSection(normalized, HomeSection.PRO_SHORTCUTS, -1)
        assertEquals(HomeSection.PRO_SHORTCUTS, clampedUp[0])

        // Moving down swaps cleanly
        val movedDown = HomeCustomizationManager.moveSection(normalized, HomeSection.PRO_SHORTCUTS, 1)
        assertEquals(HomeSection.QUICK_CONTROLS, movedDown[0])
        assertEquals(HomeSection.PRO_SHORTCUTS, movedDown[1])

        // Cannot move last element downward
        val last = movedDown.last()
        val clampedDown = HomeCustomizationManager.moveSection(movedDown, last, 1)
        assertEquals(last, clampedDown.last())
    }

    @Test
    fun providesFiveSampleGradientBackgrounds() {
        val samples = HomeBgPreset.entries.filter {
            it != HomeBgPreset.NONE && it != HomeBgPreset.CUSTOM_IMAGE
        }
        assertEquals(5, samples.size)
        assertEquals(8, ThemePalette.entries.size)
    }
}
