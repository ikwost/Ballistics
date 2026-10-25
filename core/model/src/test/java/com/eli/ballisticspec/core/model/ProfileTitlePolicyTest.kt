package com.eli.ballisticspec.core.model

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class ProfileTitlePolicyTest {
    @Test fun canonicalAndWhitespace() {
        assertEquals(ProfileTitlePolicy.key("\u00a0Cafe\u0301 "), ProfileTitlePolicy.key("CAF\u00c9"))
        assertNotEquals(ProfileTitlePolicy.key("A B"), ProfileTitlePolicy.key("A  B"))
    }
    @Test fun localeIndependent() {
        val prior = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals("i", ProfileTitlePolicy.key("I"))
            assertNotEquals(ProfileTitlePolicy.key("I"), ProfileTitlePolicy.key("\u0131"))
            assertNotEquals(ProfileTitlePolicy.key("I"), ProfileTitlePolicy.key("\u0130"))
        } finally { Locale.setDefault(prior) }
    }
    @Test fun notFullCaseFold() {
        assertNotEquals(ProfileTitlePolicy.key("\u00df"), ProfileTitlePolicy.key("ss"))
        assertNotEquals(ProfileTitlePolicy.key("\u03c3"), ProfileTitlePolicy.key("\u03c2"))
        assertNotEquals(ProfileTitlePolicy.key("\uff21"), ProfileTitlePolicy.key("A"))
    }
    @Test fun lengthAndBlank() {
        assertTrue(ProfileTitlePolicy.isValid("a".repeat(50)))
        assertFalse(ProfileTitlePolicy.isValid("a".repeat(51)))
        assertFalse(ProfileTitlePolicy.isValid(" \u00a0 "))
        assertFalse(ProfileTitlePolicy.isValid(" ".repeat(50) + "a"))
    }
}
