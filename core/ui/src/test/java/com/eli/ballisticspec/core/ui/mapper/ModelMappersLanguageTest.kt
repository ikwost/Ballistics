package com.eli.ballisticspec.core.ui.mapper

import com.eli.ballisticspec.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelMappersLanguageTest {

    @Test
    fun `AppLanguage HEBREW metadata maps to correct Hebrew display and native names`() {
        assertEquals("Hebrew", AppLanguage.HEBREW.displayName)
        assertEquals("עברית", AppLanguage.HEBREW.nativeName)
        assertEquals("🇮🇱", AppLanguage.HEBREW.flagEmoji)
    }

    @Test
    fun `all AppLanguage entries have non-empty displayName, nativeName, and flagEmoji`() {
        for (lang in AppLanguage.entries) {
            assertTrue("displayName for $lang should not be blank", lang.displayName.isNotBlank())
            assertTrue("nativeName for $lang should not be blank", lang.nativeName.isNotBlank())
            assertTrue("flagEmoji for $lang should not be blank", lang.flagEmoji.isNotBlank())
        }
    }

    @Test
    fun `common languages map to expected display and native names`() {
        assertEquals("English (US)", AppLanguage.ENGLISH_US.displayName)
        assertEquals("English (US)", AppLanguage.ENGLISH_US.nativeName)
        assertEquals("🇺🇸", AppLanguage.ENGLISH_US.flagEmoji)

        assertEquals("English (UK)", AppLanguage.ENGLISH_UK.displayName)
        assertEquals("English (UK)", AppLanguage.ENGLISH_UK.nativeName)
        assertEquals("🇬🇧", AppLanguage.ENGLISH_UK.flagEmoji)

        assertEquals("Spanish", AppLanguage.SPANISH.displayName)
        assertEquals("Español", AppLanguage.SPANISH.nativeName)
        assertEquals("🇪🇸", AppLanguage.SPANISH.flagEmoji)

        assertEquals("Russian", AppLanguage.RUSSIAN.displayName)
        assertEquals("Русский", AppLanguage.RUSSIAN.nativeName)
        assertEquals("🇷🇺", AppLanguage.RUSSIAN.flagEmoji)

        assertEquals("Dutch", AppLanguage.DUTCH.displayName)
        assertEquals("Nederlands", AppLanguage.DUTCH.nativeName)
        assertEquals("🇳🇱", AppLanguage.DUTCH.flagEmoji)

        assertEquals("Chinese (Traditional)", AppLanguage.CHINESE_TRADITIONAL.displayName)
        assertEquals("繁體中文", AppLanguage.CHINESE_TRADITIONAL.nativeName)
        assertEquals("🇹🇼", AppLanguage.CHINESE_TRADITIONAL.flagEmoji)
    }
}
