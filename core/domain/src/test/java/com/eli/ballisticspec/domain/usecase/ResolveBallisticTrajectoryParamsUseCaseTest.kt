package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ResolveBallisticTrajectoryParamsUseCaseTest {

    private lateinit var useCase: ResolveBallisticTrajectoryParamsUseCase

    @Before
    fun setUp() {
        useCase = ResolveBallisticTrajectoryParamsUseCase()
    }

    @Test
    fun `merges profile into params when active profile is present`() {
        val manual = BallisticTrajectoryParams()
        val profile = ShootingProfile(
            id = "test-1",
            title = "Test AR-15",
            distanceYards = 200f,
            caliberName = ".223 Rem",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "AR-15",
            bulletGrain = "77",
            velocityFps = "2750",
            gunTypeName = "AR15",
            riserHeightInches = 0.5f,
            zeroDistanceYards = 100f,
            ballisticCoefficient = 0.372f
        )
        val calibration = TargetCalibration()
        val settings = UserSettings()

        val resolved = useCase(
            manualParams = manual,
            overrides = emptySet(),
            activeProfile = profile,
            calibration = calibration,
            userSettings = settings
        )

        assertEquals(100f, resolved.zeroDistance)
        assertEquals(0.372f, resolved.ballisticCoefficientG1)
        assertEquals(77f, resolved.bulletWeightGrains)
        assertEquals(2.60f, resolved.sightHeightInches)
        assertEquals(0.5f, resolved.riserHeightInches)
    }

    @Test
    fun `honors manual overrides over profile defaults`() {
        val manual = BallisticTrajectoryParams(
            zeroDistance = 300f,
            muzzleVelocityMps = 950f
        )
        val profile = ShootingProfile(
            id = "test-1",
            title = "Test Rifle",
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "168",
            velocityFps = "2650",
            zeroDistanceYards = 100f
        )
        val overrides = setOf(ProfileOverride.ZERO_DISTANCE, ProfileOverride.MUZZLE_VELOCITY)

        val resolved = useCase(
            manualParams = manual,
            overrides = overrides,
            activeProfile = profile,
            calibration = TargetCalibration(),
            userSettings = UserSettings()
        )

        assertEquals(300f, resolved.zeroDistance)
        assertEquals(950f, resolved.muzzleVelocityMps)
    }

    @Test
    fun `falls back to target calibration when no profile active`() {
        val manual = BallisticTrajectoryParams()
        val calibration = TargetCalibration(
            caliber = com.eli.ballisticspec.core.model.CaliberPreset.CAL_308_WIN,
            zeroDistanceValue = 250f,
            gunType = GunTypePreset.BOLT_ACTION
        )

        val resolved = useCase(
            manualParams = manual,
            overrides = emptySet(),
            activeProfile = null,
            calibration = calibration,
            userSettings = UserSettings()
        )

        assertEquals(250f, resolved.zeroDistance)
        assertEquals(GunTypePreset.BOLT_ACTION.baseSightHeightInches, resolved.sightHeightInches)
    }

    @Test
    fun `respects calibration meters per second velocity without conversion`() {
        val manual = BallisticTrajectoryParams()
        val calibration = TargetCalibration(
            velocityUnit = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata(velocityFps = "850")
        )

        val resolved = useCase(
            manualParams = manual,
            overrides = emptySet(),
            activeProfile = null,
            calibration = calibration,
            userSettings = UserSettings()
        )

        assertEquals(850f, resolved.muzzleVelocityMps, 0.01f)
    }

    @Test
    fun `converts calibration feet per second velocity to meters per second`() {
        val manual = BallisticTrajectoryParams()
        val calibration = TargetCalibration(
            velocityUnit = com.eli.ballisticspec.core.model.VelocityUnit.FEET_PER_SECOND,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata(velocityFps = "2750")
        )

        val resolved = useCase(
            manualParams = manual,
            overrides = emptySet(),
            activeProfile = null,
            calibration = calibration,
            userSettings = UserSettings()
        )

        val expectedMps = com.eli.ballisticspec.core.model.UnitConverterUtil.fpsToMps(2750f)
        assertEquals(expectedMps, resolved.muzzleVelocityMps, 0.01f)
    }

    @Test
    fun `falls back to preset default velocity when calibration velocity is out of bounds`() {
        val manual = BallisticTrajectoryParams()
        val calibration = TargetCalibration(
            velocityUnit = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata(velocityFps = "10") // below 30 m/s minimum
        )

        val resolved = useCase(
            manualParams = manual,
            overrides = emptySet(),
            activeProfile = null,
            calibration = calibration,
            userSettings = UserSettings()
        )

        assertEquals(AmmoTrajectoryPreset.default().defaultMuzzleVelocityMps, resolved.muzzleVelocityMps, 0.01f)
    }

    @Test
    fun `selected ammo preset mass takes precedence over active profile mass`() {
        val profile = ShootingProfile(
            id = "308-profile",
            title = "308 Profile",
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "175",
            velocityFps = "2600"
        )
        val resolved = useCase(
            manualParams = BallisticTrajectoryParams(ammoPreset = AmmoTrajectoryPreset.NATO_556_M855),
            overrides = setOf(ProfileOverride.AMMO_PRESET),
            activeProfile = profile,
            calibration = TargetCalibration(),
            userSettings = UserSettings()
        )

        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, resolved.ammoPreset)
        assertEquals(62f, resolved.bulletWeightGrains, 0f)
    }

    @Test
    fun `selected ammo preset mass takes precedence over calibration mass`() {
        val resolved = useCase(
            manualParams = BallisticTrajectoryParams(ammoPreset = AmmoTrajectoryPreset.NATO_556_M855),
            overrides = setOf(ProfileOverride.AMMO_PRESET),
            activeProfile = null,
            calibration = TargetCalibration(
                caliber = com.eli.ballisticspec.core.model.CaliberPreset.CAL_308_WIN,
                metadata = com.eli.ballisticspec.core.model.TargetMetadata(bulletGrain = "175", velocityFps = "")
            ),
            userSettings = UserSettings()
        )

        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, resolved.ammoPreset)
        assertEquals(62f, resolved.bulletWeightGrains, 0f)
    }

    @Test
    fun `local metric override converts imperial profile zero distance`() {
        val profile = ShootingProfile(
            id = "yard-profile",
            title = "Yard Profile",
            distanceYards = 200f,
            caliberName = ".308 Win",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "175",
            velocityFps = "2600",
            distanceUnitName = DistanceUnit.YARDS.name,
            zeroDistanceYards = 200f
        )
        val resolved = useCase(
            manualParams = BallisticTrajectoryParams(unitSystem = MeasurementUnitSystem.METRIC),
            overrides = setOf(ProfileOverride.UNIT_SYSTEM),
            activeProfile = profile,
            calibration = TargetCalibration(),
            userSettings = UserSettings()
        )
        assertEquals(MeasurementUnitSystem.METRIC, resolved.unitSystem)
        assertEquals(182.88f, resolved.zeroDistance, 0.001f)
    }

    @Test
    fun `local metric override keeps default 100 imperial profile zero distance at 100`() {
        val profile = ShootingProfile(
            id = "yard-profile",
            title = "Yard Profile",
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "175",
            velocityFps = "2600",
            distanceUnitName = DistanceUnit.YARDS.name,
            zeroDistanceYards = 100f
        )
        val resolved = useCase(
            manualParams = BallisticTrajectoryParams(unitSystem = MeasurementUnitSystem.METRIC),
            overrides = setOf(ProfileOverride.UNIT_SYSTEM),
            activeProfile = profile,
            calibration = TargetCalibration(),
            userSettings = UserSettings()
        )
        assertEquals(MeasurementUnitSystem.METRIC, resolved.unitSystem)
        assertEquals(100f, resolved.zeroDistance, 0.001f)
    }

    @Test
    fun `imperial table converts metric calibration zero distance`() {
        val resolved = useCase(
            manualParams = BallisticTrajectoryParams(),
            overrides = emptySet(),
            activeProfile = null,
            calibration = TargetCalibration(distanceUnit = DistanceUnit.METERS, zeroDistanceValue = 200f),
            userSettings = UserSettings()
        )
        assertEquals(MeasurementUnitSystem.IMPERIAL, resolved.unitSystem)
        assertEquals(218.7227f, resolved.zeroDistance, 0.001f)
    }

    @Test
    fun `imperial table keeps default 100 metric calibration zero distance at 100`() {
        val resolved = useCase(
            manualParams = BallisticTrajectoryParams(),
            overrides = emptySet(),
            activeProfile = null,
            calibration = TargetCalibration(distanceUnit = DistanceUnit.METERS, zeroDistanceValue = 100f),
            userSettings = UserSettings()
        )
        assertEquals(MeasurementUnitSystem.IMPERIAL, resolved.unitSystem)
        assertEquals(100f, resolved.zeroDistance, 0.001f)
    }

    @Test
    fun `display unit change does not raise short physical zero to ten new units`() {
        val manual = BallisticTrajectoryParams(unitSystem = MeasurementUnitSystem.METRIC)
        val profile = ShootingProfile(
            id = "short-zero", title = "Short zero", distanceYards = 10f,
            caliberName = ".308 Win", unitSymbol = "in", turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle", bulletGrain = "175", velocityFps = "2600",
            distanceUnitName = DistanceUnit.YARDS.name, zeroDistanceYards = 10f
        )
        val overrides = setOf(ProfileOverride.UNIT_SYSTEM)
        val fromProfile = useCase(manual, overrides, profile, TargetCalibration(), UserSettings())
        val fromCalibration = useCase(
            manual, overrides, null,
            TargetCalibration(distanceUnit = DistanceUnit.YARDS, zeroDistanceValue = 10f), UserSettings()
        )
        assertEquals(9.144f, fromProfile.zeroDistance, 0.001f)
        assertEquals(9.144f, fromCalibration.zeroDistance, 0.001f)
    }
}
