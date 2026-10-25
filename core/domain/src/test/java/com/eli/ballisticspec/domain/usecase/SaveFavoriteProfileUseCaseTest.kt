package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class TestSaveTargetRepository : TargetRepository {
    var forcedError: DataError.LocalDatabase? = null
    var saveCalls = 0
    var activationCalls = 0
    val items = mutableListOf<ShootingProfile>()
    private val flow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        activationCalls++
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flow

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        saveCalls++
        forcedError?.let { return Result.Error(it) }
        items.removeAll { it.id == profile.id }
        items.add(profile)
        flow.value = items.toList()
        _activeProfile.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        items.removeAll { it.id == id }
        flow.value = items.toList()
        if (_activeProfile.value?.id == id) {
            _activeProfile.value = null
        }
        return Result.Success(Unit)
    }
}

private class FakeTestUserSettingsRepository : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
    private val _settings = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
    override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = _settings
    override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
        _settings.value = transform(_settings.value)
    }
    override suspend fun resetToDefaults() {
        _settings.value = com.eli.ballisticspec.core.model.UserSettings()
    }
}

class SaveFavoriteProfileUseCaseTest {

    private lateinit var repository: TestSaveTargetRepository
    private lateinit var selectActiveProfileUseCase: SelectActiveProfileUseCase
    private lateinit var useCase: SaveFavoriteProfileUseCase

    @Before
    fun setUp() {
        repository = TestSaveTargetRepository()
        val userSettingsRepo = FakeTestUserSettingsRepository()
        val activeSessionRepo = com.eli.ballisticspec.domain.test.FakeActiveSessionRepository()
        selectActiveProfileUseCase = SelectActiveProfileUseCase(repository, userSettingsRepo, activeSessionRepo)
        useCase = SaveFavoriteProfileUseCase(repository, selectActiveProfileUseCase)
    }

    @Test
    fun saveProfile_succeeds_for_valid_input() = runTest {
        val input = ProfileInput(
            title = "Precision 6.5 Creedmoor",
            distanceYards = 300f,
            caliberName = "6.5 Creedmoor",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Tikka T3x",
            bulletGrain = "140",
            velocityFps = "2710",
            ballisticCoefficient = 0.535f,
            zeroDistanceYards = 100f
        )

        val result = useCase(input)
        assertTrue(result is Result.Success)
        assertEquals(1, repository.items.size)
        assertEquals("Precision 6.5 Creedmoor", repository.items[0].title)
        assertTrue(repository.items[0].isActive)
    }

    @Test
    fun saveProfile_fails_on_empty_title() = runTest {
        val input = ProfileInput(
            title = "   ",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "55",
            velocityFps = "3000"
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.EmptyTitle, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_duplicate_title_case_insensitive() = runTest {
        useCase(
            ProfileInput(
                title = "Alpha Rifle",
                distanceYards = 100f,
                caliberName = ".223 Rem",
                unitSymbol = "INCHES",
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Alpha",
                bulletGrain = "55",
                velocityFps = "3000"
            )
        )

        val duplicateResult = useCase(
            ProfileInput(
                title = "alpha rifle",
                distanceYards = 200f,
                caliberName = ".308 Win",
                unitSymbol = "INCHES",
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Alpha 2",
                bulletGrain = "168",
                velocityFps = "2650"
            )
        )

        assertTrue(duplicateResult is Result.Error)
        assertEquals(ProfileSaveError.DuplicateTitle, (duplicateResult as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_out_of_range_velocity() = runTest {
        val input = ProfileInput(
            title = "Hyper Velocity Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "99999" // Out of 100..5000 range
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidVelocity, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_invalid_ballistic_coefficient() = runTest {
        val input = ProfileInput(
            title = "Invalid BC Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "3000",
            ballisticCoefficient = 5.0f // Out of 0.01..1.50 range
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidBallisticCoefficient, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_invalid_bullet_grain() = runTest {
        val input = ProfileInput(
            title = "Invalid Grain Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "9999", // Out of 1..1000 range
            velocityFps = "3000"
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidGrain, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_succeeds_for_metric_velocity_under_100mps() = runTest {
        val input = ProfileInput(
            title = "Subsonic 300 BLK",
            distanceYards = 100f,
            caliberName = ".300 BLK",
            unitSymbol = "cm",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Remington 700",
            bulletGrain = "220",
            velocityFps = "300", // 300 m/s is valid metric velocity (< 1000 fps if misconstrued as FPS, but valid MPS)
            velocityUnitName = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name,
            distanceUnitName = com.eli.ballisticspec.core.model.DistanceUnit.METERS.name
        )

        val result = useCase(input)
        assertTrue(result is Result.Success)
    }

    @Test
    fun saveProfile_fails_on_metric_velocity_out_of_bounds() = runTest {
        val input = ProfileInput(
            title = "Too Slow Metric",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "cm",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "20", // Below 30 m/s
            velocityUnitName = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name,
            distanceUnitName = com.eli.ballisticspec.core.model.DistanceUnit.METERS.name
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidVelocity, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_notes_too_long() = runTest {
        val input = ProfileInput(
            title = "Long Notes Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "3000",
            notes = "A".repeat(301)
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.NotesTooLong, (result as Result.Error).error)
    }

    private fun validBoundaryInput() = ProfileInput(title = "Boundary Rifle", distanceYards = 100f,
        caliberName = "CAL_308_WIN", unitSymbol = "INCHES", turretIncrementName = "MIL_TENTH",
        rifleName = "Boundary Rifle", bulletGrain = "", velocityFps = "800",
        velocityUnitName = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name,
        distanceUnitName = com.eli.ballisticspec.core.model.DistanceUnit.METERS.name)
    private suspend fun assertRejectedWithoutWrites(input: ProfileInput, expected: ProfileSaveError = ProfileSaveError.DatabaseError) {
        val beforeSave = repository.saveCalls
        val beforeActivation = repository.activationCalls
        val beforeItems = repository.items.toList()
        val result = useCase(input)
        assertTrue("Unsupported request must reject: $input", result is Result.Error)
        assertEquals(expected, (result as Result.Error).error)
        assertEquals(beforeSave, repository.saveCalls); assertEquals(beforeActivation, repository.activationCalls)
        assertEquals(beforeItems, repository.items)
    }
    @Test fun advancedNonfiniteValuesRejectBeforeWritesAndCorrectedRequestRecovers() = runTest {
        val b = validBoundaryInput()
        val fields: List<(Float) -> ProfileInput> = listOf(
            { b.copy(zeroTemperatureCelsius = it) }, { b.copy(zeroPressureHpa = it) },
            { b.copy(zeroRelativeHumidityPercent = it) }, { b.copy(zeroPowderTempCelsius = it) },
            { b.copy(zeroLookAngleDegrees = it) }, { b.copy(zeroAzimuthDegrees = it) },
            { b.copy(zeroCrosswindMps = it) }, { b.copy(zeroOffsetElevationMeters = it) },
            { b.copy(zeroOffsetWindageMeters = it) }, { b.copy(barrelTwistInches = it) },
            { b.copy(bulletLengthInches = it) }, { b.copy(ssfElevation = it) }, { b.copy(ssfWindage = it) },
            { b.copy(zeroHeightInches = it) }, { b.copy(zeroOffsetInches = it) },
            { b.copy(zeroLatitudeDegrees = it) }, { b.copy(riserHeightInches = it) })
        fields.forEach { field -> listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach {
            assertRejectedWithoutWrites(field(it))
        } }
        assertTrue(useCase(b) is Result.Success)
        val saved = repository.items.single()
        assertEquals("800", saved.velocityFps)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name, saved.velocityUnitName)
        assertEquals("", saved.bulletGrain)
    }
    @Test fun advancedSupportedBoundariesAndRequiredPositiveFieldsAreEnforced() = runTest {
        val b = validBoundaryInput()
        val bad = listOf(b.copy(zeroPressureHpa = 299.99f), b.copy(zeroPressureHpa = 1100.01f),
            b.copy(zeroRelativeHumidityPercent = -.01f), b.copy(zeroRelativeHumidityPercent = 100.01f),
            b.copy(zeroOffsetElevationMeters = -1.0001f), b.copy(zeroOffsetElevationMeters = 1.0001f),
            b.copy(zeroOffsetWindageMeters = -1.0001f), b.copy(zeroOffsetWindageMeters = 1.0001f),
            b.copy(zeroLatitudeDegrees = -90.001f), b.copy(zeroLatitudeDegrees = 90.001f),
            b.copy(riserHeightInches = -.001f)) + listOf(0f, -1f).flatMap { v -> listOf(
                b.copy(barrelTwistInches = v), b.copy(bulletLengthInches = v), b.copy(ssfElevation = v), b.copy(ssfWindage = v)) }
        bad.forEach { assertRejectedWithoutWrites(it) }
        listOf(-1f, 1f).forEach { sign ->
            val good = b.copy(title = "Boundary $sign", zeroRelativeHumidityPercent = if(sign < 0) 0f else 100f,
                zeroOffsetElevationMeters = sign, zeroOffsetWindageMeters = sign,
                zeroLatitudeDegrees = sign * 90f, zeroPressureHpa = if(sign < 0) 300f else 1100f)
            assertTrue(useCase(good) is Result.Success)
            val saved = repository.items.last()
            assertEquals(sign, saved.zeroOffsetElevationMeters, 0f); assertEquals(sign, saved.zeroOffsetWindageMeters, 0f)
            assertEquals(sign * 90f, saved.zeroLatitudeDegrees, 0f)
        }
    }
    @Test fun rawDistancesRejectOutwardValuesBeforeRoundedDisplayAndEndpointsRemainValid() = runTest {
        val b = validBoundaryInput()
        for (unit in listOf(com.eli.ballisticspec.core.model.DistanceUnit.METERS, com.eli.ballisticspec.core.model.DistanceUnit.YARDS)) {
            val max = if(unit == com.eli.ballisticspec.core.model.DistanceUnit.METERS) 2743f else 3000f
            for(v in listOf(.99f, max + .01f)) {
                assertRejectedWithoutWrites(b.copy(distanceUnitName = unit.name, distanceYards = v), ProfileSaveError.InvalidDistance)
                assertRejectedWithoutWrites(b.copy(distanceUnitName = unit.name, zeroDistanceYards = v), ProfileSaveError.InvalidZeroDistance)
            }
            for(v in listOf(1f, max)) assertTrue(useCase(b.copy(title = "$unit $v", distanceUnitName = unit.name,
                distanceYards = v, zeroDistanceYards = v)) is Result.Success)
        }
    }
    @Test fun editingPreservesExactMetadataAbsentFromInputWhileNewProfilesUseDefaults() = runTest {
        assertTrue(useCase(validBoundaryInput()) is Result.Success)
        val initial = repository.items.single()
        assertEquals("G1", initial.dragModelName); assertEquals(0f, initial.powderTempSensitivityFpsPerF, 0f)
        assertEquals(1f, initial.trueClickValueRatio, 0f); assertEquals("mil_dot", initial.defaultReticleId)
        val stored = initial.copy(dragModelName = "G7", powderTempSensitivityFpsPerF = .75f,
            trueClickValueRatio = 1.035f, defaultReticleId = "christmas_tree_mil")
        repository.saveShootingProfile(stored)
        assertTrue(useCase(validBoundaryInput().copy(id = stored.id, title = "Edited", velocityFps = "810")) is Result.Success)
        val actual = repository.items.single()
        assertEquals("810", actual.velocityFps); assertEquals("Edited", actual.title)
        assertEquals(stored.dragModelName, actual.dragModelName)
        assertEquals(stored.powderTempSensitivityFpsPerF, actual.powderTempSensitivityFpsPerF, 0f)
        assertEquals(stored.trueClickValueRatio, actual.trueClickValueRatio, 0f)
        assertEquals(stored.defaultReticleId, actual.defaultReticleId)
    }

    @Test fun b13InvalidNodesRejectBothFlagsBeforeWritesAndRecover() = runTest {
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val invalid = listOf(listOf(n,n),listOf(n,n.copy(velocityFps=2900f)),
            listOf(n.copy(temperatureCelsius=-0f),n.copy(temperatureCelsius=0f))) +
            listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY).flatMap { v ->
                listOf(listOf(n.copy(temperatureCelsius=v)),listOf(n.copy(velocityFps=v)))
            } + listOf(listOf(n.copy(velocityFps=0f)),listOf(n.copy(velocityFps=-1f)))
        assertTrue(useCase(validBoundaryInput()) is Result.Success)
        val original = repository.items.single()
        for(enabled in listOf(false,true)) for(table in invalid) {
            assertRejectedWithoutWrites(validBoundaryInput().copy(id=original.id,mvTempTable=table,isMvTempTableEnabled=enabled))
            assertEquals(original,repository.items.single())
        }
        val raw = listOf(n.copy(temperatureCelsius=35f),n.copy(temperatureCelsius=-10f))
        assertTrue(useCase(validBoundaryInput().copy(id=original.id,mvTempTable=raw,isMvTempTableEnabled=false)) is Result.Success)
        assertEquals(raw,repository.items.single().mvTempTable)
        org.junit.Assert.assertFalse(repository.items.single().isMvTempTableEnabled)
    }


    private fun titleInput(title: String, id: String? = null) = ProfileInput(
        id = id, title = title, distanceYards = 100f, caliberName = ".308 Win",
        unitSymbol = "INCHES", turretIncrementName = "MOA_QUARTER", rifleName = "Rifle",
        bulletGrain = "175", velocityFps = "2800"
    )
    @Test fun canonicalTitleDuplicate() = runTest {
        assertTrue(useCase(titleInput("Caf\u00e9")) is Result.Success)
        val before = repository.saveCalls
        assertEquals(Result.Error(ProfileSaveError.DuplicateTitle), useCase(titleInput("  CAFE\u0301  ")))
        assertEquals(before, repository.saveCalls)
    }
    @Test fun rawTitleLengthBoundaries() = runTest {
        assertTrue(useCase(titleInput("A".repeat(50))) is Result.Success)
        val before = repository.saveCalls
        assertEquals(Result.Error(ProfileSaveError.DatabaseError), useCase(titleInput("B".repeat(51))))
        assertEquals(Result.Error(ProfileSaveError.DatabaseError), useCase(titleInput(" ".repeat(50) + "B")))
        assertEquals(before, repository.saveCalls)
    }
    @Test fun typedDuplicateDoesNotActivate() = runTest {
        repository.forcedError = DataError.LocalDatabase.DUPLICATE_PROFILE_TITLE
        assertEquals(Result.Error(ProfileSaveError.DuplicateTitle), useCase(titleInput("Race loser")))
        assertEquals(1, repository.saveCalls); assertEquals(0, repository.activationCalls)
    }
    @Test fun unrelatedFailureStaysGeneric() = runTest {
        repository.forcedError = DataError.LocalDatabase.WRITE_FAILED
        assertEquals(Result.Error(ProfileSaveError.DatabaseError), useCase(titleInput("Failure")))
        assertEquals(0, repository.activationCalls)
    }
}



