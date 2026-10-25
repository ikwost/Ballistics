package com.eli.ballisticspec.core.ui.mapper

import com.eli.ballisticspec.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageSearchMapperTest {

    @Test
    fun `search by country in English matches correct language`() {
        // United States -> English (US)
        assertTrue(AppLanguage.ENGLISH_US.matchesLanguageSearch("United States"))
        assertTrue(AppLanguage.ENGLISH_US.matchesLanguageSearch("USA"))
        assertTrue(AppLanguage.ENGLISH_US.matchesLanguageSearch("America"))

        // United Kingdom -> English (UK)
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("United Kingdom"))
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("UK"))
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("Britain"))
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("England"))

        // Spain / Mexico -> Spanish
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("Spain"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("Mexico"))

        // Germany / Austria -> German
        assertTrue(AppLanguage.GERMAN.matchesLanguageSearch("Germany"))
        assertTrue(AppLanguage.GERMAN.matchesLanguageSearch("Austria"))

        // Brazil / Portugal -> Portuguese
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("Brazil"))
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("Portugal"))

        // France / Switzerland -> French
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("France"))

        // Italy -> Italian
        assertTrue(AppLanguage.ITALIAN.matchesLanguageSearch("Italy"))

        // Russia / Belarus -> Russian
        assertTrue(AppLanguage.RUSSIAN.matchesLanguageSearch("Russia"))
        assertTrue(AppLanguage.RUSSIAN.matchesLanguageSearch("Belarus"))

        // Japan -> Japanese
        assertTrue(AppLanguage.JAPANESE.matchesLanguageSearch("Japan"))

        // South Korea -> Korean
        assertTrue(AppLanguage.KOREAN.matchesLanguageSearch("South Korea"))
        assertTrue(AppLanguage.KOREAN.matchesLanguageSearch("Korea"))

        // China -> Chinese Simplified
        assertTrue(AppLanguage.CHINESE_SIMPLIFIED.matchesLanguageSearch("China"))

        // Taiwan / Hong Kong -> Chinese Traditional
        assertTrue(AppLanguage.CHINESE_TRADITIONAL.matchesLanguageSearch("Taiwan"))
        assertTrue(AppLanguage.CHINESE_TRADITIONAL.matchesLanguageSearch("Hong Kong"))

        // Saudi Arabia / Egypt -> Arabic
        assertTrue(AppLanguage.ARABIC.matchesLanguageSearch("Saudi Arabia"))
        assertTrue(AppLanguage.ARABIC.matchesLanguageSearch("Egypt"))

        // India -> Hindi
        assertTrue(AppLanguage.HINDI.matchesLanguageSearch("India"))

        // Indonesia -> Indonesian
        assertTrue(AppLanguage.INDONESIAN.matchesLanguageSearch("Indonesia"))

        // Turkey -> Turkish
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("Turkey"))

        // Vietnam -> Vietnamese
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("Vietnam"))

        // Poland -> Polish
        assertTrue(AppLanguage.POLISH.matchesLanguageSearch("Poland"))

        // Ukraine -> Ukrainian
        assertTrue(AppLanguage.UKRAINIAN.matchesLanguageSearch("Ukraine"))

        // Israel -> Hebrew
        assertTrue(AppLanguage.HEBREW.matchesLanguageSearch("Israel"))

        // Netherlands -> Dutch
        assertTrue(AppLanguage.DUTCH.matchesLanguageSearch("Netherlands"))
        assertTrue(AppLanguage.DUTCH.matchesLanguageSearch("Holland"))

        // Thailand -> Thai
        assertTrue(AppLanguage.THAI.matchesLanguageSearch("Thailand"))

        // Sweden -> Swedish
        assertTrue(AppLanguage.SWEDISH.matchesLanguageSearch("Sweden"))

        // Norway -> Norwegian
        assertTrue(AppLanguage.NORWEGIAN.matchesLanguageSearch("Norway"))

        // Denmark -> Danish
        assertTrue(AppLanguage.DANISH.matchesLanguageSearch("Denmark"))

        // Finland -> Finnish
        assertTrue(AppLanguage.FINNISH.matchesLanguageSearch("Finland"))

        // Czechia -> Czech
        assertTrue(AppLanguage.CZECH.matchesLanguageSearch("Czech"))

        // Greece -> Greek
        assertTrue(AppLanguage.GREEK.matchesLanguageSearch("Greece"))

        // Romania -> Romanian
        assertTrue(AppLanguage.ROMANIAN.matchesLanguageSearch("Romania"))

        // Hungary -> Hungarian
        assertTrue(AppLanguage.HUNGARIAN.matchesLanguageSearch("Hungary"))

        // Malaysia -> Malay
        assertTrue(AppLanguage.MALAY.matchesLanguageSearch("Malaysia"))

        // Philippines -> Filipino
        assertTrue(AppLanguage.FILIPINO.matchesLanguageSearch("Philippines"))

        // Bangladesh -> Bengali
        assertTrue(AppLanguage.BENGALI.matchesLanguageSearch("Bangladesh"))

        // Iran -> Persian
        assertTrue(AppLanguage.PERSIAN.matchesLanguageSearch("Iran"))

        // Pakistan -> Urdu
        assertTrue(AppLanguage.URDU.matchesLanguageSearch("Pakistan"))

        // South Africa / Namibia -> Afrikaans
        assertTrue(AppLanguage.AFRIKAANS.matchesLanguageSearch("South Africa"))
        assertTrue(AppLanguage.AFRIKAANS.matchesLanguageSearch("Namibia"))

        // Slovakia -> Slovak
        assertTrue(AppLanguage.SLOVAK.matchesLanguageSearch("Slovakia"))

        // Croatia -> Croatian
        assertTrue(AppLanguage.CROATIAN.matchesLanguageSearch("Croatia"))

        // Serbia -> Serbian
        assertTrue(AppLanguage.SERBIAN.matchesLanguageSearch("Serbia"))

        // Bulgaria -> Bulgarian
        assertTrue(AppLanguage.BULGARIAN.matchesLanguageSearch("Bulgaria"))

        // Slovenia -> Slovenian
        assertTrue(AppLanguage.SLOVENIAN.matchesLanguageSearch("Slovenia"))

        // Lithuania -> Lithuanian
        assertTrue(AppLanguage.LITHUANIAN.matchesLanguageSearch("Lithuania"))

        // Latvia -> Latvian
        assertTrue(AppLanguage.LATVIAN.matchesLanguageSearch("Latvia"))

        // Estonia -> Estonian
        assertTrue(AppLanguage.ESTONIAN.matchesLanguageSearch("Estonia"))

        // Catalonia / Andorra -> Catalan
        assertTrue(AppLanguage.CATALAN.matchesLanguageSearch("Catalonia"))
        assertTrue(AppLanguage.CATALAN.matchesLanguageSearch("Andorra"))

        // Kenya / Tanzania -> Swahili
        assertTrue(AppLanguage.SWAHILI.matchesLanguageSearch("Kenya"))
        assertTrue(AppLanguage.SWAHILI.matchesLanguageSearch("Tanzania"))

        // Kazakhstan -> Kazakh
        assertTrue(AppLanguage.KAZAKH.matchesLanguageSearch("Kazakhstan"))
    }

    @Test
    fun `search by native language name matches correct language`() {
        assertTrue(AppLanguage.ENGLISH_US.matchesLanguageSearch("English"))
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("English"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("Español"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("espanol")) // diacritic-insensitive
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("Português"))
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("portugues"))
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("Français"))
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("francais"))
        assertTrue(AppLanguage.GERMAN.matchesLanguageSearch("Deutsch"))
        assertTrue(AppLanguage.ITALIAN.matchesLanguageSearch("Italiano"))
        assertTrue(AppLanguage.RUSSIAN.matchesLanguageSearch("Русский"))
        assertTrue(AppLanguage.JAPANESE.matchesLanguageSearch("日本語"))
        assertTrue(AppLanguage.KOREAN.matchesLanguageSearch("한국어"))
        assertTrue(AppLanguage.CHINESE_SIMPLIFIED.matchesLanguageSearch("简体中文"))
        assertTrue(AppLanguage.CHINESE_TRADITIONAL.matchesLanguageSearch("繁體中文"))
        assertTrue(AppLanguage.ARABIC.matchesLanguageSearch("العربية"))
        assertTrue(AppLanguage.HINDI.matchesLanguageSearch("हिन्दी"))
        assertTrue(AppLanguage.INDONESIAN.matchesLanguageSearch("Bahasa Indonesia"))
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("Türkçe"))
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("turkce"))
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("Tiếng Việt"))
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("tieng viet"))
        assertTrue(AppLanguage.POLISH.matchesLanguageSearch("Polski"))
        assertTrue(AppLanguage.UKRAINIAN.matchesLanguageSearch("Українська"))
        assertTrue(AppLanguage.HEBREW.matchesLanguageSearch("עברית"))
        assertTrue(AppLanguage.DUTCH.matchesLanguageSearch("Nederlands"))
        assertTrue(AppLanguage.THAI.matchesLanguageSearch("ไทย"))
        assertTrue(AppLanguage.SWEDISH.matchesLanguageSearch("Svenska"))
        assertTrue(AppLanguage.NORWEGIAN.matchesLanguageSearch("Norsk"))
        assertTrue(AppLanguage.DANISH.matchesLanguageSearch("Dansk"))
        assertTrue(AppLanguage.FINNISH.matchesLanguageSearch("Suomi"))
        assertTrue(AppLanguage.CZECH.matchesLanguageSearch("Čeština"))
        assertTrue(AppLanguage.GREEK.matchesLanguageSearch("Ελληνικά"))
        assertTrue(AppLanguage.ROMANIAN.matchesLanguageSearch("Română"))
        assertTrue(AppLanguage.HUNGARIAN.matchesLanguageSearch("Magyar"))
        assertTrue(AppLanguage.MALAY.matchesLanguageSearch("Bahasa Melayu"))
        assertTrue(AppLanguage.FILIPINO.matchesLanguageSearch("Filipino"))
        assertTrue(AppLanguage.FILIPINO.matchesLanguageSearch("Tagalog"))
        assertTrue(AppLanguage.BENGALI.matchesLanguageSearch("বাংলা"))
        assertTrue(AppLanguage.PERSIAN.matchesLanguageSearch("فارسی"))
        assertTrue(AppLanguage.URDU.matchesLanguageSearch("اردو"))
        assertTrue(AppLanguage.AFRIKAANS.matchesLanguageSearch("Afrikaans"))
        assertTrue(AppLanguage.SLOVAK.matchesLanguageSearch("Slovenčina"))
        assertTrue(AppLanguage.CROATIAN.matchesLanguageSearch("Hrvatski"))
        assertTrue(AppLanguage.SERBIAN.matchesLanguageSearch("Српски"))
        assertTrue(AppLanguage.BULGARIAN.matchesLanguageSearch("Български"))
        assertTrue(AppLanguage.SLOVENIAN.matchesLanguageSearch("Slovenščina"))
        assertTrue(AppLanguage.LITHUANIAN.matchesLanguageSearch("Lietuvių"))
        assertTrue(AppLanguage.LATVIAN.matchesLanguageSearch("Latviešu"))
        assertTrue(AppLanguage.ESTONIAN.matchesLanguageSearch("Eesti"))
        assertTrue(AppLanguage.CATALAN.matchesLanguageSearch("Català"))
        assertTrue(AppLanguage.MARATHI.matchesLanguageSearch("मराठी"))
        assertTrue(AppLanguage.TELUGU.matchesLanguageSearch("తెలుగు"))
        assertTrue(AppLanguage.TAMIL.matchesLanguageSearch("தமிழ்"))
        assertTrue(AppLanguage.GUJARATI.matchesLanguageSearch("ગુજરાતી"))
        assertTrue(AppLanguage.KANNADA.matchesLanguageSearch("ಕನ್ನಡ"))
        assertTrue(AppLanguage.PUNJABI.matchesLanguageSearch("ਪੰਜਾਬੀ"))
        assertTrue(AppLanguage.MALAYALAM.matchesLanguageSearch("മലയാളം"))
        assertTrue(AppLanguage.SWAHILI.matchesLanguageSearch("Kiswahili"))
        assertTrue(AppLanguage.KAZAKH.matchesLanguageSearch("Қазақша"))
    }

    @Test
    fun `search by country code letters matches correct language`() {
        assertTrue(AppLanguage.ENGLISH_US.matchesLanguageSearch("US"))
        assertTrue(AppLanguage.ENGLISH_US.matchesLanguageSearch("USA"))
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("GB"))
        assertTrue(AppLanguage.ENGLISH_UK.matchesLanguageSearch("GBR"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("ES"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("ESP"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("MX"))
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("BR"))
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("BRA"))
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("FR"))
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("FRA"))
        assertTrue(AppLanguage.GERMAN.matchesLanguageSearch("DE"))
        assertTrue(AppLanguage.GERMAN.matchesLanguageSearch("DEU"))
        assertTrue(AppLanguage.ITALIAN.matchesLanguageSearch("IT"))
        assertTrue(AppLanguage.ITALIAN.matchesLanguageSearch("ITA"))
        assertTrue(AppLanguage.RUSSIAN.matchesLanguageSearch("RU"))
        assertTrue(AppLanguage.RUSSIAN.matchesLanguageSearch("RUS"))
        assertTrue(AppLanguage.JAPANESE.matchesLanguageSearch("JP"))
        assertTrue(AppLanguage.JAPANESE.matchesLanguageSearch("JPN"))
        assertTrue(AppLanguage.KOREAN.matchesLanguageSearch("KR"))
        assertTrue(AppLanguage.KOREAN.matchesLanguageSearch("KOR"))
        assertTrue(AppLanguage.CHINESE_SIMPLIFIED.matchesLanguageSearch("CN"))
        assertTrue(AppLanguage.CHINESE_SIMPLIFIED.matchesLanguageSearch("CHN"))
        assertTrue(AppLanguage.CHINESE_TRADITIONAL.matchesLanguageSearch("TW"))
        assertTrue(AppLanguage.CHINESE_TRADITIONAL.matchesLanguageSearch("HK"))
        assertTrue(AppLanguage.ARABIC.matchesLanguageSearch("SA"))
        assertTrue(AppLanguage.ARABIC.matchesLanguageSearch("SAU"))
        assertTrue(AppLanguage.HINDI.matchesLanguageSearch("IN"))
        assertTrue(AppLanguage.HINDI.matchesLanguageSearch("IND"))
        assertTrue(AppLanguage.INDONESIAN.matchesLanguageSearch("ID"))
        assertTrue(AppLanguage.INDONESIAN.matchesLanguageSearch("IDN"))
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("TR"))
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("TUR"))
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("VN"))
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("VNM"))
        assertTrue(AppLanguage.POLISH.matchesLanguageSearch("PL"))
        assertTrue(AppLanguage.POLISH.matchesLanguageSearch("POL"))
        assertTrue(AppLanguage.UKRAINIAN.matchesLanguageSearch("UA"))
        assertTrue(AppLanguage.UKRAINIAN.matchesLanguageSearch("UKR"))
        assertTrue(AppLanguage.HEBREW.matchesLanguageSearch("IL"))
        assertTrue(AppLanguage.HEBREW.matchesLanguageSearch("ISR"))
        assertTrue(AppLanguage.DUTCH.matchesLanguageSearch("NL"))
        assertTrue(AppLanguage.THAI.matchesLanguageSearch("TH"))
        assertTrue(AppLanguage.SWEDISH.matchesLanguageSearch("SE"))
        assertTrue(AppLanguage.NORWEGIAN.matchesLanguageSearch("NO"))
        assertTrue(AppLanguage.DANISH.matchesLanguageSearch("DK"))
        assertTrue(AppLanguage.FINNISH.matchesLanguageSearch("FI"))
        assertTrue(AppLanguage.CZECH.matchesLanguageSearch("CZ"))
        assertTrue(AppLanguage.GREEK.matchesLanguageSearch("GR"))
        assertTrue(AppLanguage.ROMANIAN.matchesLanguageSearch("RO"))
        assertTrue(AppLanguage.HUNGARIAN.matchesLanguageSearch("HU"))
        assertTrue(AppLanguage.MALAY.matchesLanguageSearch("MY"))
        assertTrue(AppLanguage.FILIPINO.matchesLanguageSearch("PH"))
        assertTrue(AppLanguage.BENGALI.matchesLanguageSearch("BD"))
        assertTrue(AppLanguage.PERSIAN.matchesLanguageSearch("IR"))
        assertTrue(AppLanguage.URDU.matchesLanguageSearch("PK"))
        assertTrue(AppLanguage.AFRIKAANS.matchesLanguageSearch("ZA"))
        assertTrue(AppLanguage.SLOVAK.matchesLanguageSearch("SK"))
        assertTrue(AppLanguage.CROATIAN.matchesLanguageSearch("HR"))
        assertTrue(AppLanguage.SERBIAN.matchesLanguageSearch("RS"))
        assertTrue(AppLanguage.BULGARIAN.matchesLanguageSearch("BG"))
        assertTrue(AppLanguage.SLOVENIAN.matchesLanguageSearch("SI"))
        assertTrue(AppLanguage.LITHUANIAN.matchesLanguageSearch("LT"))
        assertTrue(AppLanguage.LATVIAN.matchesLanguageSearch("LV"))
        assertTrue(AppLanguage.ESTONIAN.matchesLanguageSearch("EE"))
        assertTrue(AppLanguage.SWAHILI.matchesLanguageSearch("KE"))
        assertTrue(AppLanguage.KAZAKH.matchesLanguageSearch("KZ"))

        assertTrue(AppLanguage.BURMESE.matchesLanguageSearch("Myanmar"))
        assertTrue(AppLanguage.BURMESE.matchesLanguageSearch("MM"))

        assertTrue(AppLanguage.UZBEK.matchesLanguageSearch("Uzbekistan"))
        assertTrue(AppLanguage.UZBEK.matchesLanguageSearch("UZ"))

        assertTrue(AppLanguage.AMHARIC.matchesLanguageSearch("Ethiopia"))
        assertTrue(AppLanguage.AMHARIC.matchesLanguageSearch("ET"))

        assertTrue(AppLanguage.NEPALI.matchesLanguageSearch("Nepal"))
        assertTrue(AppLanguage.NEPALI.matchesLanguageSearch("NP"))

        assertTrue(AppLanguage.SINHALA.matchesLanguageSearch("Sri Lanka"))
        assertTrue(AppLanguage.SINHALA.matchesLanguageSearch("LK"))

        assertTrue(AppLanguage.KHMER.matchesLanguageSearch("Cambodia"))
        assertTrue(AppLanguage.KHMER.matchesLanguageSearch("KH"))

        assertTrue(AppLanguage.AZERBAIJANI.matchesLanguageSearch("Azerbaijan"))
        assertTrue(AppLanguage.AZERBAIJANI.matchesLanguageSearch("AZ"))

        assertTrue(AppLanguage.BELARUSIAN.matchesLanguageSearch("Belarus"))
        assertTrue(AppLanguage.BELARUSIAN.matchesLanguageSearch("BY"))

        assertTrue(AppLanguage.GEORGIAN.matchesLanguageSearch("Georgia"))
        assertTrue(AppLanguage.GEORGIAN.matchesLanguageSearch("GE"))

        assertTrue(AppLanguage.ARMENIAN.matchesLanguageSearch("Armenia"))
        assertTrue(AppLanguage.ARMENIAN.matchesLanguageSearch("AM"))
    }

    @Test
    fun `relevance sorting places highest matching language first`() {
        val testQueries = listOf(
            "US" to AppLanguage.ENGLISH_US,
            "Spain" to AppLanguage.SPANISH,
            "DE" to AppLanguage.GERMAN,
            "UA" to AppLanguage.UKRAINIAN,
            "Israel" to AppLanguage.HEBREW,
            "Brazil" to AppLanguage.PORTUGUESE,
            "Japan" to AppLanguage.JAPANESE,
            "Turkey" to AppLanguage.TURKISH,
            "France" to AppLanguage.FRENCH,
            "Netherlands" to AppLanguage.DUTCH
        )

        for ((query, expectedTop) in testQueries) {
            val topMatch = AppLanguage.entries
                .filter { it.matchesLanguageSearch(query) }
                .maxByOrNull { it.searchRelevance(query) }

            assertEquals("Expected $expectedTop at top for query '$query'", expectedTop, topMatch)
        }
    }

    @Test
    fun `blank query matches all languages`() {
        for (lang in AppLanguage.entries) {
            assertTrue(lang.matchesLanguageSearch(""))
            assertTrue(lang.matchesLanguageSearch("   "))
        }
    }

    @Test
    fun `non-matching query returns false`() {
        assertFalse(AppLanguage.ENGLISH_US.matchesLanguageSearch("xyz123"))
        assertFalse(AppLanguage.ENGLISH_UK.matchesLanguageSearch("xyz123"))
        assertFalse(AppLanguage.SPANISH.matchesLanguageSearch("xyz123"))
        assertFalse(AppLanguage.GERMAN.matchesLanguageSearch("xyz123"))
    }

    @Test
    fun `Arabic regional varieties match specific dialect and country searches`() {
        assertTrue(AppLanguage.ARABIC_EGYPT.matchesLanguageSearch("Egypt"))
        assertTrue(AppLanguage.ARABIC_EGYPT.matchesLanguageSearch("Egyptian"))
        assertTrue(AppLanguage.ARABIC_EGYPT.matchesLanguageSearch("Masri"))

        assertTrue(AppLanguage.ARABIC_MAGHREBI.matchesLanguageSearch("Morocco"))
        assertTrue(AppLanguage.ARABIC_MAGHREBI.matchesLanguageSearch("Algeria"))
        assertTrue(AppLanguage.ARABIC_MAGHREBI.matchesLanguageSearch("Darija"))

        assertTrue(AppLanguage.ARABIC_NORTH_LEVANTINE.matchesLanguageSearch("Lebanon"))
        assertTrue(AppLanguage.ARABIC_NORTH_LEVANTINE.matchesLanguageSearch("Syria"))
        assertTrue(AppLanguage.ARABIC_NORTH_LEVANTINE.matchesLanguageSearch("Shami"))

        assertTrue(AppLanguage.ARABIC_SOUTH_LEVANTINE.matchesLanguageSearch("Israel"))
        assertTrue(AppLanguage.ARABIC_SOUTH_LEVANTINE.matchesLanguageSearch("ערבית מדוברת"))
        assertTrue(AppLanguage.ARABIC_SOUTH_LEVANTINE.matchesLanguageSearch("Spoken Israeli Arabic"))

        assertTrue(AppLanguage.ARABIC_MESOPOTAMIAN.matchesLanguageSearch("Iraq"))
        assertTrue(AppLanguage.ARABIC_MESOPOTAMIAN.matchesLanguageSearch("Mesopotamian"))

        assertTrue(AppLanguage.ARABIC_SUDANESE.matchesLanguageSearch("Sudan"))
        assertTrue(AppLanguage.ARABIC_SUDANESE.matchesLanguageSearch("Sudanese"))
    }
}
