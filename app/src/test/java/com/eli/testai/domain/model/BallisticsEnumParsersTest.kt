package com.eli.testai.domain.model

import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.TurretIncrement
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
}
