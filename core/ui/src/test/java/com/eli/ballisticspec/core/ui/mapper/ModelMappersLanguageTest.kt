package com.eli.ballisticspec.core.ui.mapper

import com.eli.ballisticspec.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelMappersLanguageTest {

    @Test
    fun `AppLanguage HEBREW metadata maps to correct Hebrew display and native names`() {
        assertEquals("Hebrew", AppLanguage.HEBREW.displayName)
        assertEquals("×¢×‘×¨×™×ª", AppLanguage.HEBREW.nativeName)
        assertEquals("ðŸ‡®ðŸ‡±", AppLanguage.HEBREW.flagEmoji)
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
        assertEquals("English", AppLanguage.ENGLISH.displayName)
        assertEquals("English", AppLanguage.ENGLISH.nativeName)
        assertEquals("ðŸ‡ºðŸ‡¸", AppLanguage.ENGLISH.flagEmoji)

        assertEquals("Spanish", AppLanguage.SPANISH.displayName)
        assertEquals("EspaÃ±ol", AppLanguage.SPANISH.nativeName)
        assertEquals("ðŸ‡ªðŸ‡¸", AppLanguage.SPANISH.flagEmoji)

        assertEquals("Russian", AppLanguage.RUSSIAN.displayName)
        assertEquals("Ð ÑƒÑÑÐºÐ¸Ð¹", AppLanguage.RUSSIAN.nativeName)
        assertEquals("ðŸ‡·ðŸ‡º", AppLanguage.RUSSIAN.flagEmoji)
    }
}
