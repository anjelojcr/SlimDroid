package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.core.AppLanguage
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLocaleManagerTest {

    @Test
    fun parsesLanguageCodesSafely() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("EN"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("system"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(null))
    }

    @Test
    fun resolvesSpanishAndEnglishCorrectly() {
        assertTrue(AppLocaleManager.resolveIsSpanish(AppLanguage.SPANISH, "en-US"))
        assertFalse(AppLocaleManager.resolveIsSpanish(AppLanguage.ENGLISH, "es-PE"))
        assertTrue(AppLocaleManager.resolveIsSpanish(AppLanguage.SYSTEM, "es-PE"))
        assertTrue(AppLocaleManager.resolveIsSpanish(AppLanguage.SYSTEM, "es"))
        assertFalse(AppLocaleManager.resolveIsSpanish(AppLanguage.SYSTEM, "en-US"))
        assertFalse(AppLocaleManager.resolveIsSpanish(AppLanguage.SYSTEM, "pt-BR"))
    }
}
