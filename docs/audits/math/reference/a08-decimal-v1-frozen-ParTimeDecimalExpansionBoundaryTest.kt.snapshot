package com.eli.ballisticspec.ui.shottimer

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ParTimeDecimalExpansionBoundaryTest {
    private val parser = Class.forName("com.eli.ballisticspec.shottimer.ui.components.ParTimeDialogKt")
        .getDeclaredMethod("parseParMillis", String::class.java).apply { isAccessible = true }
    private fun parse(raw: String): Long? = parser.invoke(null, raw) as Long?

    @Test fun safeLargeExponentRejected() = assertEquals(null, parse("1e1000"))
    @Test fun safeSmallExponentRejected() = assertEquals(null, parse("1e-1000"))
    @Test fun scientificMinimumAccepted() = assertEquals(1L, parse("1e-3"))
    @Test fun scientificFractionTruncatesDown() = assertEquals(1500L, parse("1.5009e0"))
    @Test fun scientificMaximumAccepted() = assertEquals(Long.MAX_VALUE, parse("9223372036854775807e-3"))
    @Test fun scientificAdjacentAboveMaximumRejected() = assertEquals(null, parse("9223372036854775808e-3"))
    @Test fun scientificAboveMaximumBeforeTruncationRejected() = assertEquals(null, parse("9223372036854775807.1e-3"))
    @Test fun justBelowMinimumRejected() = assertEquals(null, parse("0.000999999999999999999"))
    @Test fun decimalMinimumAccepted() = assertEquals(1L, parse("0.001"))

    @Test fun boundedStructuralProbeRecordsLegacyExpansion() {
        val seconds = BigDecimal("1e1000")
        assertEquals(1, seconds.precision())
        assertEquals(-1000, seconds.scale())
        val legacyMillis = seconds.movePointRight(3)
        assertEquals(1004, legacyMillis.precision())
        assertEquals(0, legacyMillis.scale())
        val exceedsMaximumSeconds = seconds > BigDecimal.valueOf(Long.MAX_VALUE, 3)
        assertEquals(true, exceedsMaximumSeconds)
        assertEquals(null, parse("1e1000"))
        println("A08_DECIMAL_PROBE input=1e1000 parsed_precision=1 parsed_scale=-1000 legacy_expanded_precision=1004 legacy_expanded_scale=0 exceeds_max_seconds=true actual_parser_result=null")
        println("A08_DECIMAL_ENV java=" + System.getProperty("java.version") + " vm=" + System.getProperty("java.vm.name") + " os=" + System.getProperty("os.name"))
    }
}
