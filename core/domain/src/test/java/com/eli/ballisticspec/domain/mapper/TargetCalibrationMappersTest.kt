package com.eli.ballisticspec.domain.mapper

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class TargetCalibrationMappersTest {

    @Test
    fun `ShootingProfile applyToCalibration correctly sets parameters and preserves reference points`() {
        val current = TargetCalibration(
            referenceP1 = PointF(10f, 20f),
            referenceP2 = PointF(100f, 20f),
            referenceLength = 1.0f
        )
        val profile = ShootingProfile(
            id = "profile-1",
            title = "Custom 6.5 Creedmoor",
            distanceYards = 200f,
            caliberName = CaliberPreset.CAL_65_CREEDMOOR.name,
            unitSymbol = MeasurementUnit.CENTIMETERS.name,
            turretIncrementName = TurretIncrement.MIL_TENTH.name,
            rifleName = "Bergara B14",
            bulletGrain = "140",
            velocityFps = "2710",
            ballisticCoefficient = 0.584f,
            notes = "Wind 5mph",
            gunTypeName = GunTypePreset.BOLT_ACTION.name,
            zeroDistanceYards = 100f,
            riserHeightInches = 0.25f,
            distanceUnitName = DistanceUnit.METERS.name
        )

        val updated = profile.applyToCalibration(current)

        assertEquals(PointF(10f, 20f), updated.referenceP1)
        assertEquals(PointF(100f, 20f), updated.referenceP2)
        assertEquals(2.54f, updated.referenceLength, 0.0001f)
        assertEquals(1.0f, updated.referenceLengthInches, 0.0001f)
        assertEquals(GunTypePreset.BOLT_ACTION, updated.gunType)
        assertEquals(CaliberPreset.CAL_65_CREEDMOOR, updated.caliber)
        assertEquals(TurretIncrement.MIL_TENTH, updated.turretIncrement)
        assertEquals(MeasurementUnit.CENTIMETERS, updated.unit)
        assertEquals(DistanceUnit.METERS, updated.distanceUnit)
        assertEquals(200f, updated.distanceValue)
        assertEquals(100f, updated.zeroDistanceValue)
        assertEquals(0.25f, updated.riserHeightInches)
        assertEquals("Custom 6.5 Creedmoor", updated.metadata.rifleName)
        assertEquals("140", updated.metadata.bulletGrain)
        assertEquals("2710", updated.metadata.velocityFps)
        assertEquals(0.584f, updated.metadata.ballisticCoefficient)
        assertEquals("Wind 5mph", updated.metadata.weatherNotes)
    }

    @Test
    fun `UserSettings applyToCalibration updates units and turret increment when hasActiveProfile is false`() {
        val current = TargetCalibration(
            referenceP1 = PointF(5f, 5f),
            referenceP2 = PointF(50f, 5f),
            unit = MeasurementUnit.INCHES,
            distanceUnit = DistanceUnit.YARDS,
            turretIncrement = TurretIncrement.MOA_HALF
        )
        val settings = UserSettings(
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_TENTH
        )

        val updated = settings.applyToCalibration(current, hasActiveProfile = false)

        assertEquals(MeasurementUnit.CENTIMETERS, updated.unit)
        assertEquals(DistanceUnit.METERS, updated.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, updated.turretIncrement)
        assertEquals(2.54f, updated.referenceLength, 0.0001f)
        assertEquals(100.0f, updated.distanceValue, 0.001f)
        assertEquals(100.0f, updated.zeroDistanceValue, 0.001f)
        assertEquals(PointF(5f, 5f), updated.referenceP1)
    }

    @Test
    fun `UserSettings applyToCalibration updates units but preserves turret increment when hasActiveProfile is true`() {
        val current = TargetCalibration(
            referenceP1 = PointF(5f, 5f),
            referenceP2 = PointF(50f, 5f),
            unit = MeasurementUnit.INCHES,
            distanceUnit = DistanceUnit.YARDS,
            turretIncrement = TurretIncrement.MOA_HALF
        )
        val settings = UserSettings(
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_TENTH
        )

        val updated = settings.applyToCalibration(current, hasActiveProfile = true)

        assertEquals(MeasurementUnit.CENTIMETERS, updated.unit)
        assertEquals(DistanceUnit.METERS, updated.distanceUnit)
        assertEquals(TurretIncrement.MOA_HALF, updated.turretIncrement)
        assertEquals(PointF(5f, 5f), updated.referenceP1)
    }
}
