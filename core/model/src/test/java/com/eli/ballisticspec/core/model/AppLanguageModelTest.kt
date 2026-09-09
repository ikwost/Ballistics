package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageModelTest {

    @Test
    fun `AppLanguage fromCode parses Hebrew with modern and legacy BCP47 codes`() {
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("he"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("iw"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("he-IL"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("iw-IL"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("he_IL"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("HE"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("IW"))
    }

    @Test
    fun `AppLanguage fromCode parses other major languages and region sub-tags`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en-US"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en_GB"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromCode("es-ES"))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromCode("ru"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromCode("de"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromCode("zh-CN"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromCode("zh-cn"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("in"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("id"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("id-ID"))
    }

    @Test
    fun `AppLanguage fromCode falls back to SYSTEM for blank or unrecognized codes`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("   "))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("xyz-99"))
    }

    @Test
    fun `AppLanguage codes are distinct and Hebrew has standard code`() {
        assertEquals("he", AppLanguage.HEBREW.code)

        val nonSystemLanguages = AppLanguage.entries.filter { it != AppLanguage.SYSTEM }
        val distinctCodes = nonSystemLanguages.map { it.code }.toSet()
        assertEquals(nonSystemLanguages.size, distinctCodes.size)
    }
}
