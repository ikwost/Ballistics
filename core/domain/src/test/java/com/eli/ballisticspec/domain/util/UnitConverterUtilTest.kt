package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.DistanceUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitConverterUtilTest {

    @Test
    fun `convertYardsToMeters accurately converts yards to meters`() {
        assertEquals(91.44f, UnitConverterUtil.convertYardsToMeters(100f), 0.01f)
        assertEquals(0f, UnitConverterUtil.convertYardsToMeters(0f), 0.01f)
    }

    @Test
    fun `convertMetersToYards accurately converts meters to yards`() {
        assertEquals(109.361f, UnitConverterUtil.convertMetersToYards(100f), 0.1f)
    }

    @Test
    fun `nominal distance conversion preserves default 100 and converts non-default values`() {
        assertEquals(100f, UnitConverterUtil.convertNominalDistanceYardsToMeters(100f), 0.001f)
        assertEquals(100f, UnitConverterUtil.convertNominalDistanceYardsToMeters(91.44f), 0.001f)
        assertEquals(100f, UnitConverterUtil.convertNominalDistanceYardsToMeters(109.36133f), 0.001f)
        assertEquals(100f, UnitConverterUtil.convertNominalDistanceMetersToYards(100f), 0.001f)
        assertEquals(100f, UnitConverterUtil.convertNominalDistanceMetersToYards(91.44f), 0.001f)
        assertEquals(100f, UnitConverterUtil.convertNominalDistanceMetersToYards(109.36133f), 0.001f)

        assertEquals(182.88f, UnitConverterUtil.convertNominalDistanceYardsToMeters(200f), 0.001f)
        assertEquals(218.72266f, UnitConverterUtil.convertNominalDistanceMetersToYards(200f), 0.001f)
    }

    @Test
    fun `fpsToMps and mpsToFps conversion accuracy`() {
        val fps = 3000f
        val mps = UnitConverterUtil.fpsToMps(fps)
        assertEquals(914.4f, mps, 0.1f)
        assertEquals(fps, UnitConverterUtil.mpsToFps(mps), 0.1f)
    }

    @Test
    fun `fpsToMpsString formats string numbers correctly`() {
        assertEquals("914", UnitConverterUtil.fpsToMpsString("3000"))
        assertEquals("", UnitConverterUtil.fpsToMpsString("invalid"))
        assertEquals("", UnitConverterUtil.fpsToMpsString(""))
    }

    @Test
    fun `mpsToFpsString formats string numbers with appropriate rounding`() {
        assertEquals("3000", UnitConverterUtil.mpsToFpsString("914.4"))
        assertEquals("", UnitConverterUtil.mpsToFpsString("abc"))
    }

    @Test
    fun `formatDistanceValue formats without altering numerical value`() {
        assertEquals("100", UnitConverterUtil.formatDistanceValue(100f, DistanceUnit.METERS))
        assertEquals("100", UnitConverterUtil.formatDistanceValue(100f, DistanceUnit.YARDS))
    }

    @Test
    fun `parseDistanceToYards parses numeric strings cleanly`() {
        assertEquals(100f, UnitConverterUtil.parseDistanceToYards("100", DistanceUnit.METERS)!!, 0.01f)
        assertEquals(100f, UnitConverterUtil.parseDistanceToYards("100", DistanceUnit.YARDS)!!, 0.01f)
        assertNull(UnitConverterUtil.parseDistanceToYards("invalid", DistanceUnit.METERS))
    }

    @Test
    fun `filterDecimal strips non-numeric characters and limits decimal places`() {
        assertEquals("123.45", UnitConverterUtil.filterDecimal("123.4567", 2))
        assertEquals("100", UnitConverterUtil.filterDecimal("100abc", 2))
        assertEquals("50.5", UnitConverterUtil.filterDecimal("50.5", 2))
        assertEquals("-15.2", UnitConverterUtil.filterDecimal("-15.25", 1, allowNegative = true))
        assertEquals("-50", UnitConverterUtil.filterDecimal("-50abc", 1, allowNegative = true))
        assertEquals("-", UnitConverterUtil.filterDecimal("-", 1, allowNegative = true))
        assertEquals("15.2", UnitConverterUtil.filterDecimal("-15.2", 1, allowNegative = false))
        assertEquals("12.5", UnitConverterUtil.filterDecimal("12,5", 2))
        assertEquals("-15.2", UnitConverterUtil.filterDecimal(" -15,25 ", 1, allowNegative = true))
        assertEquals("1.23", UnitConverterUtil.filterDecimal("1,234,5", 2))
        assertEquals("4.75", UnitConverterUtil.filterDecimal(" -4,75 ", 2, allowNegative = false))
    }

    @Test
    fun `inchesToCm and cmToInches conversion accuracy`() {
        assertEquals(2.54f, UnitConverterUtil.inchesToCm(1f), 0.001f)
        assertEquals(1f, UnitConverterUtil.cmToInches(2.54f), 0.001f)
    }

    @Test
    fun `moaToMil and milToMoa conversion accuracy`() {
        val moa = 3.43775f
        val mil = UnitConverterUtil.moaToMil(moa)
        assertEquals(1.0f, mil, 0.01f)
        assertEquals(moa, UnitConverterUtil.milToMoa(mil), 0.01f)
    }

    @Test
    fun `formatWholeOrDecimal formats integers and decimals cleanly`() {
        assertEquals("100", UnitConverterUtil.formatWholeOrDecimal(100.0f))
        assertEquals("100.4", UnitConverterUtil.formatWholeOrDecimal(100.43f))
    }

    @Test
    fun `stadiametricFactor calculates proper MIL and MOA factors`() {
        assertEquals(10.0, UnitConverterUtil.stadiametricFactor(AngularCorrectionUnit.MIL), 1e-6)
        assertEquals(10.0, UnitConverterUtil.stadiametricFactor(AngularCorrectionUnit.CLICKS_MIL), 1e-6)
        assertEquals(34.377468, UnitConverterUtil.stadiametricFactor(AngularCorrectionUnit.MOA), 1e-6)
        assertEquals(34.377468, UnitConverterUtil.stadiametricFactor(AngularCorrectionUnit.CLICKS_MOA), 1e-6)
    }
}
