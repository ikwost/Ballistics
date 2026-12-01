package com.eli.ballisticspec.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnicodeNfdSearchParityTest {
    @Test
    fun stripsCombiningMarksAndPreservesSupplementaryLettersAndSymbols() {
        assertEquals("Francais", "Français".stripDiacritics())
        assertEquals("Cafe", "Cafe\u0301".stripDiacritics())
        assertEquals("A\uD801\uDC00\uD83D\uDE00", "A\uD801\uDC00\uD83D\uDE00\uDB40\uDD00".stripDiacritics())
    }

    @Test
    fun preservesLanguageCodeNameAndKeywordRanking() {
        assertEquals(1000, AppLanguage.ENGLISH_US.searchRelevance(" EN-us "))
        assertEquals(950, AppLanguage.ENGLISH_US.searchRelevance("English (US)"))
        assertEquals(850, AppLanguage.ENGLISH_US.searchRelevance("United States"))
        assertEquals(950, AppLanguage.FRENCH.searchRelevance("francais"))
        assertEquals(850, AppLanguage.GERMAN.searchRelevance("osterreich"))
        assertFalse(AppLanguage.ENGLISH_UK.matchesLanguageSearch("United States"))
        assertTrue(AppLanguage.SYSTEM.matchesLanguageSearch(" "))
    }
}
