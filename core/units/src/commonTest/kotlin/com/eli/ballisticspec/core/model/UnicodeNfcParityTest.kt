package com.eli.ballisticspec.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnicodeNfcParityTest {
    @Test
    fun canonicalEquivalentsShareAKey() {
        assertEquals("école", ProfileTitlePolicy.key("  E\u0301cole  "))
        assertEquals(ProfileTitlePolicy.key("école"), ProfileTitlePolicy.key("e\u0301cole"))
        assertEquals("\uAC00", ProfileTitlePolicy.key("\u1100\u1161"))
    }

    @Test
    fun lowercasesWithoutUsingTheDeviceLocale() {
        assertEquals("i", ProfileTitlePolicy.key("I"))
        assertEquals("i\u0307", ProfileTitlePolicy.key("\u0130"))
        assertEquals("\u0131", ProfileTitlePolicy.key("\u0131"))
        assertEquals("ος", ProfileTitlePolicy.key("ΟΣ"))
    }

    @Test
    fun titleValidationUsesRawLengthAndRejectsBlankNames() {
        assertTrue(ProfileTitlePolicy.isValid("x".repeat(50)))
        assertFalse(ProfileTitlePolicy.isValid(" " + "x".repeat(50)))
        assertFalse(ProfileTitlePolicy.isValid(" \t "))
    }
}
