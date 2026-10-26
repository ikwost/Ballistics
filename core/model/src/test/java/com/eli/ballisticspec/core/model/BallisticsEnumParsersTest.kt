package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BallisticsEnumParsersTest {

    @Test
    fun `CaliberPreset fromValue parses exact names, display names, and legacy aliases`() {
        assertEquals(CaliberPreset.CAL_223_REM, CaliberPreset.fromValue("CAL_223_REM"))
        assertEquals(CaliberPreset.CAL_223_REM, CaliberPreset.fromValue(".223 Rem / 5.56 NATO"))
        assertEquals(CaliberPreset.CAL_308_WIN, CaliberPreset.fromValue(".308 Win / 7.62 NATO"))
        assertEquals(CaliberPreset.CAL_308_WIN, CaliberPreset.fromValue("308_WIN"))
        assertEquals(CaliberPreset.CAL_65_CREEDMOOR, CaliberPreset.fromValue("6.5 Creedmoor"))
        assertEquals(CaliberPreset.CAL_65_GRENDEL, CaliberPreset.fromValue("6.5 Grendel"))
        assertEquals(CaliberPreset.CAL_9MM, CaliberPreset.fromValue("9mm Luger"))
        assertEquals(CaliberPreset.CAL_300_BLK, CaliberPreset.fromValue(".300 Blackout"))
        assertEquals(CaliberPreset.CAL_22LR, CaliberPreset.fromValue(".22 LR"))
        assertEquals(CaliberPreset.default(), CaliberPreset.fromValue("UNKNOWN_CALIBER"))
    }

    @Test
    fun `GunTypePreset fromValue parses exact names, display names, and legacy aliases`() {
        assertEquals(GunTypePreset.AR15, GunTypePreset.fromValue("AR15"))
        assertEquals(GunTypePreset.AR10, GunTypePreset.fromValue("AR10"))
        assertEquals(GunTypePreset.AR10, GunTypePreset.fromValue("AR-10"))
        assertEquals(GunTypePreset.BOLT_ACTION, GunTypePreset.fromValue("Bolt Action"))
        assertEquals(GunTypePreset.BOLT_ACTION, GunTypePreset.fromValue("RIFLE"))
        assertEquals(GunTypePreset.AK47, GunTypePreset.fromValue("AK-47"))
        assertEquals(GunTypePreset.HANDGUN, GunTypePreset.fromValue("Handgun"))
        assertEquals(GunTypePreset.HANDGUN_RMR, GunTypePreset.fromValue("Handgun + RMR"))
        assertEquals(GunTypePreset.PCC, GunTypePreset.fromValue("PCC"))
        assertEquals(GunTypePreset.default(), GunTypePreset.fromValue("UNKNOWN_TYPE"))
    }

    @Test
    fun `TurretIncrement fromString parses exact names, labels, and legacy formats`() {
        assertEquals(TurretIncrement.MOA_QUARTER, TurretIncrement.fromString("MOA_QUARTER"))
        assertEquals(TurretIncrement.MOA_QUARTER, TurretIncrement.fromString("1/4 MOA"))
        assertEquals(TurretIncrement.MOA_HALF, TurretIncrement.fromString("1/2 MOA"))
        assertEquals(TurretIncrement.MIL_TENTH, TurretIncrement.fromString("0.1 MIL"))
        assertEquals(TurretIncrement.MIL_TENTH, TurretIncrement.fromString("MIL_TENTH"))
        assertEquals(TurretIncrement.MIL_HALF_TENTH, TurretIncrement.fromString("0.05 MIL"))
        assertEquals(TurretIncrement.MOA_QUARTER, TurretIncrement.fromString("INVALID"))
    }

    @Test
    fun `MeasurementUnit and DistanceUnit fromValue parse correctly`() {
        assertEquals(MeasurementUnit.CENTIMETERS, MeasurementUnit.fromValue("cm"))
        assertEquals(MeasurementUnit.CENTIMETERS, MeasurementUnit.fromValue("CENTIMETERS"))
        assertEquals(MeasurementUnit.INCHES, MeasurementUnit.fromValue("in"))
        assertEquals(MeasurementUnit.INCHES, MeasurementUnit.fromValue("INCHES"))

        assertEquals(DistanceUnit.METERS, DistanceUnit.fromValue("m"))
        assertEquals(DistanceUnit.METERS, DistanceUnit.fromValue("METERS"))
        assertEquals(DistanceUnit.YARDS, DistanceUnit.fromValue("yd"))
        assertEquals(DistanceUnit.YARDS, DistanceUnit.fromValue("YARDS"))
    }

    @Test
    fun `VerticalDirection symbol and fromSymbol behave correctly`() {
        assertEquals("UP", VerticalDirection.UP.symbol)
        assertEquals("DOWN", VerticalDirection.DOWN.symbol)

        assertEquals(VerticalDirection.UP, VerticalDirection.fromSymbol("UP"))
        assertEquals(VerticalDirection.UP, VerticalDirection.fromSymbol("U"))
        assertEquals(VerticalDirection.UP, VerticalDirection.fromSymbol(" up "))
        assertEquals(VerticalDirection.DOWN, VerticalDirection.fromSymbol("DOWN"))
        assertEquals(VerticalDirection.DOWN, VerticalDirection.fromSymbol("D"))
        assertEquals(VerticalDirection.DOWN, VerticalDirection.fromSymbol(" down "))
        org.junit.Assert.assertNull(VerticalDirection.fromSymbol("INVALID"))
        org.junit.Assert.assertNull(VerticalDirection.fromSymbol(""))
    }

    @Test
    fun `HorizontalDirection symbol and fromSymbol behave correctly`() {
        assertEquals("R", HorizontalDirection.RIGHT.symbol)
        assertEquals("L", HorizontalDirection.LEFT.symbol)

        assertEquals(HorizontalDirection.RIGHT, HorizontalDirection.fromSymbol("R"))
        assertEquals(HorizontalDirection.RIGHT, HorizontalDirection.fromSymbol("RIGHT"))
        assertEquals(HorizontalDirection.RIGHT, HorizontalDirection.fromSymbol(" r "))
        assertEquals(HorizontalDirection.LEFT, HorizontalDirection.fromSymbol("L"))
        assertEquals(HorizontalDirection.LEFT, HorizontalDirection.fromSymbol("LEFT"))
        assertEquals(HorizontalDirection.LEFT, HorizontalDirection.fromSymbol(" left "))
        org.junit.Assert.assertNull(HorizontalDirection.fromSymbol("INVALID"))
        org.junit.Assert.assertNull(HorizontalDirection.fromSymbol(""))
    }

    @Test
    fun `WindReferenceMode includes COMPASS_NORTH and parses fromValue`() {
        assertEquals(WindReferenceMode.DIRECTION_OF_FIRE, WindReferenceMode.fromValue("DIRECTION_OF_FIRE"))
        assertEquals(WindReferenceMode.COMPASS_NORTH, WindReferenceMode.fromValue("COMPASS_NORTH"))
        assertEquals(WindReferenceMode.CLOCK_FACE, WindReferenceMode.fromValue("CLOCK_FACE"))
        assertEquals(WindReferenceMode.DIRECTION_OF_FIRE, WindReferenceMode.fromValue("UNKNOWN"))
    }

    @Test
    fun `AngularCorrectionUnit families and stadiametric factor calculate correctly`() {
        org.junit.Assert.assertTrue(AngularCorrectionUnit.MIL.isMilFamily)
        org.junit.Assert.assertTrue(AngularCorrectionUnit.CLICKS_MIL.isMilFamily)
        org.junit.Assert.assertFalse(AngularCorrectionUnit.MOA.isMilFamily)
        org.junit.Assert.assertFalse(AngularCorrectionUnit.CLICKS_MOA.isMilFamily)

        org.junit.Assert.assertTrue(AngularCorrectionUnit.MOA.isMoaFamily)
        org.junit.Assert.assertTrue(AngularCorrectionUnit.CLICKS_MOA.isMoaFamily)
        org.junit.Assert.assertFalse(AngularCorrectionUnit.MIL.isMoaFamily)
        org.junit.Assert.assertFalse(AngularCorrectionUnit.CLICKS_MIL.isMoaFamily)

        assertEquals(10.0, AngularCorrectionUnit.MIL.stadiametricFactorCmToMeters, 1e-6)
        assertEquals(10.0, AngularCorrectionUnit.CLICKS_MIL.stadiametricFactorCmToMeters, 1e-6)
        assertEquals(34.377468, AngularCorrectionUnit.MOA.stadiametricFactorCmToMeters, 1e-6)
        assertEquals(34.377468, AngularCorrectionUnit.CLICKS_MOA.stadiametricFactorCmToMeters, 1e-6)

        assertEquals(10.0, UnitConverterUtil.stadiametricFactor(AngularCorrectionUnit.MIL), 1e-6)
        assertEquals(34.377468, UnitConverterUtil.stadiametricFactor(AngularCorrectionUnit.MOA), 1e-6)
    }

    @Test
    fun `WezVarianceDriver contains all expected driver tokens`() {
        assertEquals("wez_variance_wind", WezVarianceDriver.WIND.token)
        assertEquals("wez_variance_cant", WezVarianceDriver.CANT.token)
        assertEquals("wez_variance_precision", WezVarianceDriver.PRECISION.token)
        assertEquals("wez_variance_azimuth", WezVarianceDriver.AZIMUTH.token)
        assertEquals("wez_variance_range", WezVarianceDriver.RANGE.token)
        assertEquals("wez_variance_muzzle_velocity", WezVarianceDriver.MV.token)
        assertEquals("wez_variance_drag", WezVarianceDriver.DRAG.token)
        assertEquals("wez_variance_temperature", WezVarianceDriver.TEMP.token)
        assertEquals("wez_variance_pressure", WezVarianceDriver.PRESS.token)
        assertEquals("wez_variance_inclination", WezVarianceDriver.INC.token)
        assertEquals("wez_variance_none", WezVarianceDriver.NONE.token)
    }
}
