package com.eli.ballisticspec.core.ui.mapper

import com.eli.ballisticspec.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageSearchMapperTest {

    @Test
    fun `search by country in English matches correct language`() {
        // United States -> English
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("United States"))
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("USA"))
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("America"))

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

        // China -> Chinese
        assertTrue(AppLanguage.CHINESE_SIMPLIFIED.matchesLanguageSearch("China"))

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
    }

    @Test
    fun `search by native language name matches correct language`() {
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("English"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("EspaÃ±ol"))
        assertTrue(AppLanguage.SPANISH.matchesLanguageSearch("espanol")) // diacritic-insensitive
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("PortuguÃªs"))
        assertTrue(AppLanguage.PORTUGUESE.matchesLanguageSearch("portugues"))
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("FranÃ§ais"))
        assertTrue(AppLanguage.FRENCH.matchesLanguageSearch("francais"))
        assertTrue(AppLanguage.GERMAN.matchesLanguageSearch("Deutsch"))
        assertTrue(AppLanguage.ITALIAN.matchesLanguageSearch("Italiano"))
        assertTrue(AppLanguage.RUSSIAN.matchesLanguageSearch("Ð ÑƒÑÑÐºÐ¸Ð¹"))
        assertTrue(AppLanguage.JAPANESE.matchesLanguageSearch("æ—¥æœ¬èªž"))
        assertTrue(AppLanguage.KOREAN.matchesLanguageSearch("í•œêµ­ì–´"))
        assertTrue(AppLanguage.CHINESE_SIMPLIFIED.matchesLanguageSearch("ç®€ä½“ä¸­æ–‡"))
        assertTrue(AppLanguage.ARABIC.matchesLanguageSearch("Ø§Ù„Ø¹Ø±Ø¨ÙŠØ©"))
        assertTrue(AppLanguage.HINDI.matchesLanguageSearch("à¤¹à¤¿à¤¨à¥à¤¦à¥€"))
        assertTrue(AppLanguage.INDONESIAN.matchesLanguageSearch("Bahasa Indonesia"))
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("TÃ¼rkÃ§e"))
        assertTrue(AppLanguage.TURKISH.matchesLanguageSearch("turkce"))
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("Tiáº¿ng Viá»‡t"))
        assertTrue(AppLanguage.VIETNAMESE.matchesLanguageSearch("tieng viet"))
        assertTrue(AppLanguage.POLISH.matchesLanguageSearch("Polski"))
        assertTrue(AppLanguage.UKRAINIAN.matchesLanguageSearch("Ð£ÐºÑ€Ð°Ñ—Ð½ÑÑŒÐºÐ°"))
        assertTrue(AppLanguage.HEBREW.matchesLanguageSearch("×¢×‘×¨×™×ª"))
    }

    @Test
    fun `search by country code letters matches correct language`() {
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("US"))
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("USA"))
        assertTrue(AppLanguage.ENGLISH.matchesLanguageSearch("GB"))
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
    }

    @Test
    fun `relevance sorting places highest matching language first`() {
        val testQueries = listOf(
            "US" to AppLanguage.ENGLISH,
            "Spain" to AppLanguage.SPANISH,
            "DE" to AppLanguage.GERMAN,
            "UA" to AppLanguage.UKRAINIAN,
            "Israel" to AppLanguage.HEBREW,
            "Brazil" to AppLanguage.PORTUGUESE,
            "Japan" to AppLanguage.JAPANESE,
            "Turkey" to AppLanguage.TURKISH,
            "France" to AppLanguage.FRENCH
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
        assertFalse(AppLanguage.ENGLISH.matchesLanguageSearch("xyz123"))
        assertFalse(AppLanguage.SPANISH.matchesLanguageSearch("xyz123"))
        assertFalse(AppLanguage.GERMAN.matchesLanguageSearch("xyz123"))
    }
}
