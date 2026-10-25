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
    fun `AppLanguage fromCode parses US and UK English distinct regional dialects`() {
        assertEquals(AppLanguage.ENGLISH_US, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH_US, AppLanguage.fromCode("en-US"))
        assertEquals(AppLanguage.ENGLISH_US, AppLanguage.fromCode("en_US"))
        assertEquals(AppLanguage.ENGLISH_US, AppLanguage.fromCode("EN-US"))
        @Suppress("DEPRECATION")
        assertEquals(AppLanguage.ENGLISH, AppLanguage.ENGLISH_US)

        assertEquals(AppLanguage.ENGLISH_UK, AppLanguage.fromCode("en-GB"))
        assertEquals(AppLanguage.ENGLISH_UK, AppLanguage.fromCode("en_GB"))
        assertEquals(AppLanguage.ENGLISH_UK, AppLanguage.fromCode("en-UK"))
        assertEquals(AppLanguage.ENGLISH_UK, AppLanguage.fromCode("en_uk"))
    }

    @Test
    fun `AppLanguage fromCode parses major languages and region sub-tags`() {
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
    fun `AppLanguage fromCode parses 15 new languages and regional aliases`() {
        assertEquals(AppLanguage.DUTCH, AppLanguage.fromCode("nl"))
        assertEquals(AppLanguage.DUTCH, AppLanguage.fromCode("nl-NL"))
        assertEquals(AppLanguage.THAI, AppLanguage.fromCode("th"))
        assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.fromCode("zh-TW"))
        assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.fromCode("zh-HK"))
        assertEquals(AppLanguage.SWEDISH, AppLanguage.fromCode("sv"))
        assertEquals(AppLanguage.NORWEGIAN, AppLanguage.fromCode("nb"))
        assertEquals(AppLanguage.NORWEGIAN, AppLanguage.fromCode("no"))
        assertEquals(AppLanguage.DANISH, AppLanguage.fromCode("da"))
        assertEquals(AppLanguage.FINNISH, AppLanguage.fromCode("fi"))
        assertEquals(AppLanguage.CZECH, AppLanguage.fromCode("cs"))
        assertEquals(AppLanguage.GREEK, AppLanguage.fromCode("el"))
        assertEquals(AppLanguage.ROMANIAN, AppLanguage.fromCode("ro"))
        assertEquals(AppLanguage.HUNGARIAN, AppLanguage.fromCode("hu"))
        assertEquals(AppLanguage.MALAY, AppLanguage.fromCode("ms"))
        assertEquals(AppLanguage.FILIPINO, AppLanguage.fromCode("fil"))
        assertEquals(AppLanguage.FILIPINO, AppLanguage.fromCode("tl"))
        assertEquals(AppLanguage.BENGALI, AppLanguage.fromCode("bn"))
        assertEquals(AppLanguage.PERSIAN, AppLanguage.fromCode("fa"))
    }

    @Test
    fun `AppLanguage fromCode falls back to SYSTEM for blank or unrecognized codes`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("   "))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("xyz-99"))
    }

    @Test
    fun `AppLanguage fromCode parses Arabic regional varieties with BCP47 and ISO codes`() {
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar-SA"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar-AE"))

        assertEquals(AppLanguage.ARABIC_EGYPT, AppLanguage.fromCode("ar-EG"))
        assertEquals(AppLanguage.ARABIC_EGYPT, AppLanguage.fromCode("ar_eg"))
        assertEquals(AppLanguage.ARABIC_EGYPT, AppLanguage.fromCode("arz"))

        assertEquals(AppLanguage.ARABIC_MAGHREBI, AppLanguage.fromCode("ar-MA"))
        assertEquals(AppLanguage.ARABIC_MAGHREBI, AppLanguage.fromCode("ar-DZ"))
        assertEquals(AppLanguage.ARABIC_MAGHREBI, AppLanguage.fromCode("ary"))
        assertEquals(AppLanguage.ARABIC_MAGHREBI, AppLanguage.fromCode("arq"))

        assertEquals(AppLanguage.ARABIC_NORTH_LEVANTINE, AppLanguage.fromCode("ar-LB"))
        assertEquals(AppLanguage.ARABIC_NORTH_LEVANTINE, AppLanguage.fromCode("ar-SY"))
        assertEquals(AppLanguage.ARABIC_NORTH_LEVANTINE, AppLanguage.fromCode("apc"))

        assertEquals(AppLanguage.ARABIC_SOUTH_LEVANTINE, AppLanguage.fromCode("ar-IL"))
        assertEquals(AppLanguage.ARABIC_SOUTH_LEVANTINE, AppLanguage.fromCode("ar-JO"))
        assertEquals(AppLanguage.ARABIC_SOUTH_LEVANTINE, AppLanguage.fromCode("ajp"))

        assertEquals(AppLanguage.ARABIC_MESOPOTAMIAN, AppLanguage.fromCode("ar-IQ"))
        assertEquals(AppLanguage.ARABIC_MESOPOTAMIAN, AppLanguage.fromCode("acm"))

        assertEquals(AppLanguage.ARABIC_SUDANESE, AppLanguage.fromCode("ar-SD"))
        assertEquals(AppLanguage.ARABIC_SUDANESE, AppLanguage.fromCode("apd"))
    }

    @Test
    fun `AppLanguage codes are distinct and counts are complete`() {
        assertEquals("he", AppLanguage.HEBREW.code)
        assertEquals("en-US", AppLanguage.ENGLISH_US.code)
        assertEquals("en-GB", AppLanguage.ENGLISH_UK.code)

        val nonSystemLanguages = AppLanguage.entries.filter { it != AppLanguage.SYSTEM }
        val distinctCodes = nonSystemLanguages.map { it.code }.toSet()
        assertEquals(nonSystemLanguages.size, distinctCodes.size)
        // 1 (System) + 2 (en-US, en-GB) + 17 (other existing) + 15 (added) + 6 (Arabic regional) + 20 (high-market added) + 10 (Play Store added) = 71 entries
        assertEquals(71, AppLanguage.entries.size)
    }

    @Test
    fun `AppLanguage fromCode parses 20 new high-market languages and regional aliases`() {
        assertEquals(AppLanguage.URDU, AppLanguage.fromCode("ur"))
        assertEquals(AppLanguage.URDU, AppLanguage.fromCode("ur-PK"))
        assertEquals(AppLanguage.AFRIKAANS, AppLanguage.fromCode("af"))
        assertEquals(AppLanguage.AFRIKAANS, AppLanguage.fromCode("af-ZA"))
        assertEquals(AppLanguage.SLOVAK, AppLanguage.fromCode("sk"))
        assertEquals(AppLanguage.SLOVAK, AppLanguage.fromCode("sk-SK"))
        assertEquals(AppLanguage.CROATIAN, AppLanguage.fromCode("hr"))
        assertEquals(AppLanguage.CROATIAN, AppLanguage.fromCode("hr-HR"))
        assertEquals(AppLanguage.SERBIAN, AppLanguage.fromCode("sr"))
        assertEquals(AppLanguage.SERBIAN, AppLanguage.fromCode("sr-RS"))
        assertEquals(AppLanguage.BULGARIAN, AppLanguage.fromCode("bg"))
        assertEquals(AppLanguage.BULGARIAN, AppLanguage.fromCode("bg-BG"))
        assertEquals(AppLanguage.SLOVENIAN, AppLanguage.fromCode("sl"))
        assertEquals(AppLanguage.SLOVENIAN, AppLanguage.fromCode("sl-SI"))
        assertEquals(AppLanguage.LITHUANIAN, AppLanguage.fromCode("lt"))
        assertEquals(AppLanguage.LITHUANIAN, AppLanguage.fromCode("lt-LT"))
        assertEquals(AppLanguage.LATVIAN, AppLanguage.fromCode("lv"))
        assertEquals(AppLanguage.LATVIAN, AppLanguage.fromCode("lv-LV"))
        assertEquals(AppLanguage.ESTONIAN, AppLanguage.fromCode("et"))
        assertEquals(AppLanguage.ESTONIAN, AppLanguage.fromCode("et-EE"))
        assertEquals(AppLanguage.CATALAN, AppLanguage.fromCode("ca"))
        assertEquals(AppLanguage.CATALAN, AppLanguage.fromCode("ca-ES"))
        assertEquals(AppLanguage.MARATHI, AppLanguage.fromCode("mr"))
        assertEquals(AppLanguage.MARATHI, AppLanguage.fromCode("mr-IN"))
        assertEquals(AppLanguage.TELUGU, AppLanguage.fromCode("te"))
        assertEquals(AppLanguage.TELUGU, AppLanguage.fromCode("te-IN"))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode("ta"))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode("ta-IN"))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode("gu"))
        assertEquals(AppLanguage.GUJARATI, AppLanguage.fromCode("gu-IN"))
        assertEquals(AppLanguage.KANNADA, AppLanguage.fromCode("kn"))
        assertEquals(AppLanguage.KANNADA, AppLanguage.fromCode("kn-IN"))
        assertEquals(AppLanguage.PUNJABI, AppLanguage.fromCode("pa"))
        assertEquals(AppLanguage.PUNJABI, AppLanguage.fromCode("pa-IN"))
        assertEquals(AppLanguage.MALAYALAM, AppLanguage.fromCode("ml"))
        assertEquals(AppLanguage.MALAYALAM, AppLanguage.fromCode("ml-IN"))
        assertEquals(AppLanguage.SWAHILI, AppLanguage.fromCode("sw"))
        assertEquals(AppLanguage.SWAHILI, AppLanguage.fromCode("sw-KE"))
        assertEquals(AppLanguage.KAZAKH, AppLanguage.fromCode("kk"))
        assertEquals(AppLanguage.KAZAKH, AppLanguage.fromCode("kk-KZ"))
    }

    @Test
    fun `AppLanguage fromCode parses 10 new Play Store languages and regional aliases`() {
        assertEquals(AppLanguage.BURMESE, AppLanguage.fromCode("my"))
        assertEquals(AppLanguage.BURMESE, AppLanguage.fromCode("my-MM"))
        assertEquals(AppLanguage.UZBEK, AppLanguage.fromCode("uz"))
        assertEquals(AppLanguage.UZBEK, AppLanguage.fromCode("uz-UZ"))
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromCode("am"))
        assertEquals(AppLanguage.AMHARIC, AppLanguage.fromCode("am-ET"))
        assertEquals(AppLanguage.NEPALI, AppLanguage.fromCode("ne"))
        assertEquals(AppLanguage.NEPALI, AppLanguage.fromCode("ne-NP"))
        assertEquals(AppLanguage.SINHALA, AppLanguage.fromCode("si"))
        assertEquals(AppLanguage.SINHALA, AppLanguage.fromCode("si-LK"))
        assertEquals(AppLanguage.KHMER, AppLanguage.fromCode("km"))
        assertEquals(AppLanguage.KHMER, AppLanguage.fromCode("km-KH"))
        assertEquals(AppLanguage.AZERBAIJANI, AppLanguage.fromCode("az"))
        assertEquals(AppLanguage.AZERBAIJANI, AppLanguage.fromCode("az-AZ"))
        assertEquals(AppLanguage.BELARUSIAN, AppLanguage.fromCode("be"))
        assertEquals(AppLanguage.BELARUSIAN, AppLanguage.fromCode("be-BY"))
        assertEquals(AppLanguage.GEORGIAN, AppLanguage.fromCode("ka"))
        assertEquals(AppLanguage.GEORGIAN, AppLanguage.fromCode("ka-GE"))
        assertEquals(AppLanguage.ARMENIAN, AppLanguage.fromCode("hy"))
        assertEquals(AppLanguage.ARMENIAN, AppLanguage.fromCode("hy-AM"))
    }
}
