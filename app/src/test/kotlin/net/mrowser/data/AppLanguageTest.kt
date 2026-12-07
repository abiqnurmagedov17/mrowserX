package net.mrowser.data

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {

    @Test fun `the picker offers system plus the eight languages`() {
        assertEquals(9, AppLanguage.CODES.size)
        assertEquals(AppLanguage.SYSTEM, AppLanguage.CODES.first())
        assertEquals(
            listOf("en", "in", "zh", "ja", "vi", "de", "ko", "es"),
            AppLanguage.CHOICES.map { it.code }
        )
    }

    @Test fun `every choice maps to its locale`() {
        assertEquals(Locale.ENGLISH, AppLanguage.localeFor("en"))
        // The stored code is the legacy "in" of Android's values-in folders; the locale
        // itself canonicalises to the same value however it is built.
        assertEquals(Locale.forLanguageTag("in"), AppLanguage.localeFor("in"))
        assertEquals(Locale.SIMPLIFIED_CHINESE, AppLanguage.localeFor("zh"))
        assertEquals(Locale.JAPANESE, AppLanguage.localeFor("ja"))
        assertEquals(Locale.forLanguageTag("vi"), AppLanguage.localeFor("vi"))
        assertEquals(Locale.GERMAN, AppLanguage.localeFor("de"))
        assertEquals(Locale.KOREAN, AppLanguage.localeFor("ko"))
        assertEquals(Locale.forLanguageTag("es"), AppLanguage.localeFor("es"))
    }

    @Test fun `system and unknown codes have no locale`() {
        assertNull(AppLanguage.localeFor(AppLanguage.SYSTEM))
        assertNull(AppLanguage.localeFor("xx"))
        assertNull(AppLanguage.localeFor(""))
    }

    @Test fun `snap keeps known codes and defaults the rest to system`() {
        for (code in AppLanguage.CODES) assertEquals(code, AppLanguage.snap(code))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.snap("fr"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.snap(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.snap(""))
    }

    @Test fun `every choice carries its endonym`() {
        val names = AppLanguage.CHOICES.associate { it.code to it.endonym }
        assertEquals("English", names["en"])
        assertEquals("Bahasa Indonesia", names["in"])
        assertEquals("简体中文", names["zh"])
        assertEquals("日本語", names["ja"])
        assertEquals("Tiếng Việt", names["vi"])
        assertEquals("Deutsch", names["de"])
        assertEquals("한국어", names["ko"])
        assertEquals("Español", names["es"])
        assertTrue(AppLanguage.CHOICES.all { it.endonym.isNotBlank() })
    }
}
