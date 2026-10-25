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

    @Test
    fun `Arabic regional varieties map to expected display and native names and flags`() {
        assertEquals("Arabic (Standard)", AppLanguage.ARABIC.displayName)
        assertEquals("العربية (الفصحى)", AppLanguage.ARABIC.nativeName)
        assertEquals("🌐", AppLanguage.ARABIC.flagEmoji)

        assertEquals("Egyptian Arabic", AppLanguage.ARABIC_EGYPT.displayName)
        assertEquals("العربية (المصرية)", AppLanguage.ARABIC_EGYPT.nativeName)
        assertEquals("🇪🇬", AppLanguage.ARABIC_EGYPT.flagEmoji)

        assertEquals("Maghrebi Arabic", AppLanguage.ARABIC_MAGHREBI.displayName)
        assertEquals("العربية (المغاربية / الدارجة)", AppLanguage.ARABIC_MAGHREBI.nativeName)
        assertEquals("🇲🇦", AppLanguage.ARABIC_MAGHREBI.flagEmoji)

        assertEquals("North Levantine Arabic", AppLanguage.ARABIC_NORTH_LEVANTINE.displayName)
        assertEquals("العربية (الشامية الشمالية)", AppLanguage.ARABIC_NORTH_LEVANTINE.nativeName)
        assertEquals("🇱🇧", AppLanguage.ARABIC_NORTH_LEVANTINE.flagEmoji)

        assertEquals("South Levantine / Spoken Israeli Arabic", AppLanguage.ARABIC_SOUTH_LEVANTINE.displayName)
        assertEquals("العربية (الشامية الجنوبية / المحكية)", AppLanguage.ARABIC_SOUTH_LEVANTINE.nativeName)
        assertEquals("🇮🇱", AppLanguage.ARABIC_SOUTH_LEVANTINE.flagEmoji)

        assertEquals("Mesopotamian Arabic", AppLanguage.ARABIC_MESOPOTAMIAN.displayName)
        assertEquals("العربية (العراقية)", AppLanguage.ARABIC_MESOPOTAMIAN.nativeName)
        assertEquals("🇮🇶", AppLanguage.ARABIC_MESOPOTAMIAN.flagEmoji)

        assertEquals("Sudanese Arabic", AppLanguage.ARABIC_SUDANESE.displayName)
        assertEquals("العربية (السودانية)", AppLanguage.ARABIC_SUDANESE.nativeName)
        assertEquals("🇸🇩", AppLanguage.ARABIC_SUDANESE.flagEmoji)
    }

    @Test
    fun `new high-market languages map to expected display and native names and flags`() {
        assertEquals("Urdu", AppLanguage.URDU.displayName)
        assertEquals("اردو", AppLanguage.URDU.nativeName)
        assertEquals("🇵🇰", AppLanguage.URDU.flagEmoji)

        assertEquals("Afrikaans", AppLanguage.AFRIKAANS.displayName)
        assertEquals("Afrikaans", AppLanguage.AFRIKAANS.nativeName)
        assertEquals("🇿🇦", AppLanguage.AFRIKAANS.flagEmoji)

        assertEquals("Slovak", AppLanguage.SLOVAK.displayName)
        assertEquals("Slovenčina", AppLanguage.SLOVAK.nativeName)
        assertEquals("🇸🇰", AppLanguage.SLOVAK.flagEmoji)

        assertEquals("Croatian", AppLanguage.CROATIAN.displayName)
        assertEquals("Hrvatski", AppLanguage.CROATIAN.nativeName)
        assertEquals("🇭🇷", AppLanguage.CROATIAN.flagEmoji)

        assertEquals("Serbian", AppLanguage.SERBIAN.displayName)
        assertEquals("Српски", AppLanguage.SERBIAN.nativeName)
        assertEquals("🇷🇸", AppLanguage.SERBIAN.flagEmoji)

        assertEquals("Bulgarian", AppLanguage.BULGARIAN.displayName)
        assertEquals("Български", AppLanguage.BULGARIAN.nativeName)
        assertEquals("🇧🇬", AppLanguage.BULGARIAN.flagEmoji)

        assertEquals("Slovenian", AppLanguage.SLOVENIAN.displayName)
        assertEquals("Slovenščina", AppLanguage.SLOVENIAN.nativeName)
        assertEquals("🇸🇮", AppLanguage.SLOVENIAN.flagEmoji)

        assertEquals("Lithuanian", AppLanguage.LITHUANIAN.displayName)
        assertEquals("Lietuvių", AppLanguage.LITHUANIAN.nativeName)
        assertEquals("🇱🇹", AppLanguage.LITHUANIAN.flagEmoji)

        assertEquals("Latvian", AppLanguage.LATVIAN.displayName)
        assertEquals("Latviešu", AppLanguage.LATVIAN.nativeName)
        assertEquals("🇱🇻", AppLanguage.LATVIAN.flagEmoji)

        assertEquals("Estonian", AppLanguage.ESTONIAN.displayName)
        assertEquals("Eesti", AppLanguage.ESTONIAN.nativeName)
        assertEquals("🇪🇪", AppLanguage.ESTONIAN.flagEmoji)

        assertEquals("Catalan", AppLanguage.CATALAN.displayName)
        assertEquals("Català", AppLanguage.CATALAN.nativeName)
        assertEquals("🇪🇸", AppLanguage.CATALAN.flagEmoji)

        assertEquals("Marathi", AppLanguage.MARATHI.displayName)
        assertEquals("मराठी", AppLanguage.MARATHI.nativeName)
        assertEquals("🇮🇳", AppLanguage.MARATHI.flagEmoji)

        assertEquals("Telugu", AppLanguage.TELUGU.displayName)
        assertEquals("తెలుగు", AppLanguage.TELUGU.nativeName)
        assertEquals("🇮🇳", AppLanguage.TELUGU.flagEmoji)

        assertEquals("Tamil", AppLanguage.TAMIL.displayName)
        assertEquals("தமிழ்", AppLanguage.TAMIL.nativeName)
        assertEquals("🇮🇳", AppLanguage.TAMIL.flagEmoji)

        assertEquals("Gujarati", AppLanguage.GUJARATI.displayName)
        assertEquals("ગુજરાતી", AppLanguage.GUJARATI.nativeName)
        assertEquals("🇮🇳", AppLanguage.GUJARATI.flagEmoji)

        assertEquals("Kannada", AppLanguage.KANNADA.displayName)
        assertEquals("ಕನ್ನಡ", AppLanguage.KANNADA.nativeName)
        assertEquals("🇮🇳", AppLanguage.KANNADA.flagEmoji)

        assertEquals("Punjabi", AppLanguage.PUNJABI.displayName)
        assertEquals("ਪੰਜਾਬੀ", AppLanguage.PUNJABI.nativeName)
        assertEquals("🇮🇳", AppLanguage.PUNJABI.flagEmoji)

        assertEquals("Malayalam", AppLanguage.MALAYALAM.displayName)
        assertEquals("മലയാളം", AppLanguage.MALAYALAM.nativeName)
        assertEquals("🇮🇳", AppLanguage.MALAYALAM.flagEmoji)

        assertEquals("Swahili", AppLanguage.SWAHILI.displayName)
        assertEquals("Kiswahili", AppLanguage.SWAHILI.nativeName)
        assertEquals("🇰🇪", AppLanguage.SWAHILI.flagEmoji)

        assertEquals("Kazakh", AppLanguage.KAZAKH.displayName)
        assertEquals("Қазақша", AppLanguage.KAZAKH.nativeName)
        assertEquals("🇰🇿", AppLanguage.KAZAKH.flagEmoji)

        assertEquals("Burmese", AppLanguage.BURMESE.displayName)
        assertEquals("မြန်မာစာ", AppLanguage.BURMESE.nativeName)
        assertEquals("🇲🇲", AppLanguage.BURMESE.flagEmoji)

        assertEquals("Uzbek", AppLanguage.UZBEK.displayName)
        assertEquals("Oʻzbekcha", AppLanguage.UZBEK.nativeName)
        assertEquals("🇺🇿", AppLanguage.UZBEK.flagEmoji)

        assertEquals("Amharic", AppLanguage.AMHARIC.displayName)
        assertEquals("አማርኛ", AppLanguage.AMHARIC.nativeName)
        assertEquals("🇪🇹", AppLanguage.AMHARIC.flagEmoji)

        assertEquals("Nepali", AppLanguage.NEPALI.displayName)
        assertEquals("नेपाली", AppLanguage.NEPALI.nativeName)
        assertEquals("🇳🇵", AppLanguage.NEPALI.flagEmoji)

        assertEquals("Sinhala", AppLanguage.SINHALA.displayName)
        assertEquals("සිංහල", AppLanguage.SINHALA.nativeName)
        assertEquals("🇱🇰", AppLanguage.SINHALA.flagEmoji)

        assertEquals("Khmer", AppLanguage.KHMER.displayName)
        assertEquals("ភាសាខ្មែរ", AppLanguage.KHMER.nativeName)
        assertEquals("🇰🇭", AppLanguage.KHMER.flagEmoji)

        assertEquals("Azerbaijani", AppLanguage.AZERBAIJANI.displayName)
        assertEquals("Azərbaycan", AppLanguage.AZERBAIJANI.nativeName)
        assertEquals("🇦🇿", AppLanguage.AZERBAIJANI.flagEmoji)

        assertEquals("Belarusian", AppLanguage.BELARUSIAN.displayName)
        assertEquals("Беларуская", AppLanguage.BELARUSIAN.nativeName)
        assertEquals("🇧🇾", AppLanguage.BELARUSIAN.flagEmoji)

        assertEquals("Georgian", AppLanguage.GEORGIAN.displayName)
        assertEquals("ქართული", AppLanguage.GEORGIAN.nativeName)
        assertEquals("🇬🇪", AppLanguage.GEORGIAN.flagEmoji)

        assertEquals("Armenian", AppLanguage.ARMENIAN.displayName)
        assertEquals("Հայերեն", AppLanguage.ARMENIAN.nativeName)
        assertEquals("🇦🇲", AppLanguage.ARMENIAN.flagEmoji)
    }
}
