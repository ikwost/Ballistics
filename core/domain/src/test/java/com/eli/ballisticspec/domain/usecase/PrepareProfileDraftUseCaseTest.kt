package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PrepareProfileDraftUseCaseTest {

    private lateinit var useCase: PrepareProfileDraftUseCase

    @Before
    fun setUp() {
        useCase = PrepareProfileDraftUseCase()
    }

    @Test
    fun `resolves defaults from editing profile when provided`() {
        val editingProfile = ShootingProfile(
            id = "profile-1",
            title = "Hunting .308",
            distanceYards = 200f,
            caliberName = ".308 Win",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rem 700",
            bulletGrain = "168",
            velocityFps = "2650",
            gunTypeName = "BOLT_ACTION",
            riserHeightInches = 0.0f,
            zeroDistanceYards = 100f
        )

        val resolved = useCase(
            editingProfile = editingProfile,
            activeCalibration = null,
            userSettings = null,
            draft = null
        )

        assertEquals("Hunting .308", resolved.profileTitle)
        assertEquals(GunTypePreset.BOLT_ACTION, resolved.selectedGunType)
        assertEquals(CaliberPreset.CAL_308_WIN, resolved.selectedCaliber)
        assertEquals(TurretIncrement.MOA_QUARTER, resolved.selectedTurret)
        assertEquals("168", resolved.bulletGrain)
        assertEquals("2650", resolved.velocityValue)
    }

    @Test
    fun `resolves defaults from saved draft when draft is present`() {
        val draft = ProfileDraftData(
            profileTitle = "Custom AR Build",
            gunTypeName = "AR15",
            caliberName = ".223 Rem",
            bulletGrain = "69",
            velocityValue = "2850"
        )

        val resolved = useCase(
            editingProfile = null,
            activeCalibration = null,
            userSettings = null,
            draft = draft
        )

        assertEquals("Custom AR Build", resolved.profileTitle)
        assertEquals(GunTypePreset.AR15, resolved.selectedGunType)
        assertEquals(CaliberPreset.CAL_223_REM, resolved.selectedCaliber)
        assertEquals("69", resolved.bulletGrain)
        assertEquals("2850", resolved.velocityValue)
    }

    @Test
    fun `resolves defaults from active calibration when no editing profile`() {
        val calibration = TargetCalibration(
            gunType = GunTypePreset.AK47,
            caliber = CaliberPreset.CAL_762_39,
            turretIncrement = TurretIncrement.MOA_HALF,
            distanceUnit = DistanceUnit.METERS,
            unit = MeasurementUnit.CENTIMETERS
        )

        val resolved = useCase(
            editingProfile = null,
            activeCalibration = calibration,
            userSettings = null,
            draft = null
        )

        assertEquals(GunTypePreset.AK47, resolved.selectedGunType)
        assertEquals(CaliberPreset.CAL_762_39, resolved.selectedCaliber)
        assertEquals(TurretIncrement.MOA_HALF, resolved.selectedTurret)
        assertTrue(resolved.isMetric)
        assertEquals(DistanceUnit.METERS, resolved.selectedDistanceUnit)
        assertEquals(MeasurementUnit.CENTIMETERS, resolved.selectedUnit)
    }

    @Test
    fun `metric calibration distance remains metric when preparing profile draft`() {
        val calibration = TargetCalibration(
            distanceUnit = DistanceUnit.METERS,
            distanceValue = 100f,
            zeroDistanceValue = 100f
        )

        val resolved = useCase(
            editingProfile = null,
            activeCalibration = calibration,
            userSettings = null,
            draft = null
        )

        assertEquals(DistanceUnit.METERS, resolved.selectedDistanceUnit)
        assertEquals("100", resolved.distanceValue)
        assertEquals("100", resolved.zeroDistanceValue)
    }

    @Test
    fun `untouched default calibration with metric user settings resolves 100 meters`() {
        val resolved = useCase(
            editingProfile = null,
            activeCalibration = TargetCalibration(),
            userSettings = UserSettings(
                unitSystem = MeasurementUnitSystem.METRIC,
                scaleUnit = MeasurementUnit.CENTIMETERS,
                distanceUnit = DistanceUnit.METERS,
                turretIncrement = TurretIncrement.MIL_TENTH,
                velocityUnit = VelocityUnit.METERS_PER_SECOND
            ),
            draft = null
        )

        assertTrue(resolved.isMetric)
        assertEquals(DistanceUnit.METERS, resolved.selectedDistanceUnit)
        assertEquals(MeasurementUnit.CENTIMETERS, resolved.selectedUnit)
        assertEquals("100", resolved.distanceValue)
        assertEquals("100", resolved.zeroDistanceValue)
    }
}
