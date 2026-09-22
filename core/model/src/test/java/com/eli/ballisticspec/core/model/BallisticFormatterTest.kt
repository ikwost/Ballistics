package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BallisticFormatterTest {

    @Test
    fun formatElevation_arrows_precise() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = 5.25f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("▲ 5.25", formatted)
    }

    @Test
    fun formatElevation_arrows_negative() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = -1.50f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("▼ 1.50", formatted)
    }

    @Test
    fun formatElevation_letters_rounded() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = 5.23f,
            style = HoldIndicatorStyle.LETTERS,
            precision = HoldPrecision.ROUNDED,
            clickSizeMil = 0.1f
        )
        assertEquals("5.2 U", formatted)
    }

    @Test
    fun formatElevation_plusMinus_precise() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = 5.25f,
            style = HoldIndicatorStyle.PLUS_MINUS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("+5.25", formatted)
    }

    @Test
    fun formatWindage_arrows_leftAndRight() {
        val left = BallisticFormatter.formatWindage(
            windageMil = 1.50f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        val right = BallisticFormatter.formatWindage(
            windageMil = -1.50f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("◄ 1.50", left)
        assertEquals("► 1.50", right)
    }

    @Test
    fun formatWindage_letters() {
        val left = BallisticFormatter.formatWindage(
            windageMil = 1.50f,
            style = HoldIndicatorStyle.LETTERS,
            precision = HoldPrecision.PRECISE
        )
        val right = BallisticFormatter.formatWindage(
            windageMil = -1.50f,
            style = HoldIndicatorStyle.LETTERS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("1.50 L", left)
        assertEquals("1.50 R", right)
    }
}
