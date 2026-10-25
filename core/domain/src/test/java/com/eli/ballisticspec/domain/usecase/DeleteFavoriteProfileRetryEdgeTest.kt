package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

/** Exercises retry through the real selection use case, including independent store failures. */
class DeleteFavoriteProfileRetryEdgeTest {
    @Test
    fun lookup_failure_then_new_older_selection_preserves_selection_and_all_stores() = runTest {
        val f = Fixture()
        val retry = f.failLookupAfterDelete()
        assertTrue(f.select(f.c) is Result.Success)
        val before = f.snapshot()

        assertTrue(f.delete("A", retry) is Result.Success)

        assertEquals("C", f.profiles.activeProfile.value?.id)
        assertEquals(before, f.snapshot())
        assertEquals(listOf("A"), f.profiles.deletes)
    }

    @Test
    fun lookup_failure_without_selection_change_finishes_automatic_fallback() = runTest {
        val f = Fixture()
        val retry = f.failLookupAfterDelete()
        assertEquals("B", f.profiles.activeProfile.value?.id)

        assertTrue(f.delete("A", retry) is Result.Success)

        f.assertFallbackSynchronized()
    }

    @Test
    fun lookup_failure_then_explicit_clear_preserves_clear_and_all_stores() = runTest {
        val f = Fixture()
        val retry = f.failLookupAfterDelete()
        assertTrue(f.select(null) is Result.Success)
        val before = f.snapshot()

        assertTrue(f.delete("A", retry) is Result.Success)

        assertNull(f.profiles.activeProfile.value)
        assertEquals(before, f.snapshot())
        assertEquals(listOf("A"), f.profiles.deletes)
    }

    @Test
    fun resolved_settings_failure_then_explicit_clear_preserves_clear_and_all_stores() = runTest {
        val f = Fixture()
        f.settings.fail = true
        val result = f.delete("A")
        assertTrue(result is Result.Error)
        val retry = (result as Result.Error).error.retryContext
        assertTrue(retry.deleteCompleted)
        assertTrue(retry.fallbackResolved)
        assertEquals("B", f.profiles.activeProfile.value?.id)
        f.settings.fail = false
        assertTrue(f.select(null) is Result.Success)
        val before = f.snapshot()

        assertTrue(f.delete("A", retry) is Result.Success)

        assertNull(f.profiles.activeProfile.value)
        assertEquals(before, f.snapshot())
        assertEquals(listOf("A"), f.profiles.deletes)
    }

    @Test
    fun failed_fallback_profile_write_with_null_active_still_retries_selection() = runTest {
        val f = Fixture()
        f.profiles.autoSelectAfterDelete = false
        f.profiles.failSave = true
        val result = f.delete("A")
        assertTrue(result is Result.Error)
        val retry = (result as Result.Error).error.retryContext
        assertTrue(retry.deleteCompleted)
        assertTrue(retry.fallbackResolved)
        assertNull(f.profiles.activeProfile.value)
        assertEquals(0, f.settings.updates)
        assertEquals(0, f.session.updates)
        f.profiles.failSave = false

        assertTrue(f.delete("A", retry) is Result.Success)

        f.assertFallbackSynchronized()
    }

    private class Fixture {
        val a = profile("A", 300, false)
        val b = profile("B", 200, true)
        val c = profile("C", 100, false)
        val profiles = Profiles(listOf(a, b, c), a)
        val settings = Settings()
        val session = Session()
        val select = SelectActiveProfileUseCase(profiles, settings, session)
        val delete = DeleteFavoriteProfileUseCase(profiles, select)

        suspend fun failLookupAfterDelete(): ProfileDeleteRetryContext {
            profiles.failLookup = true
            val result = delete("A")
            assertTrue(result is Result.Error)
            val retry = (result as Result.Error).error.retryContext
            assertTrue(retry.deleteCompleted)
            assertFalse(retry.fallbackResolved)
            assertEquals(listOf("A"), profiles.deletes)
            assertEquals("B", profiles.activeProfile.value?.id)
            assertEquals(0, settings.updates)
            assertEquals(0, session.updates)
            profiles.failLookup = false
            return retry
        }

        fun snapshot() = listOf(
            profiles.rows.toList(), profiles.activeProfile.value, profiles.saves.toList(),
            profiles.activeWrites.toList(), profiles.deletes.toList(), profiles.lookups,
            settings.userSettings.value, settings.updates, session.activeCalibration.value, session.updates
        )

        fun assertFallbackSynchronized() {
            assertEquals("B", profiles.activeProfile.value?.id)
            assertEquals(listOf("B"), profiles.rows.filter { it.id == "B" }.map { it.id })
            assertFalse(profiles.rows.any { it.id == "A" })
            assertEquals(listOf("A"), profiles.deletes)
            assertEquals(DistanceUnit.METERS, settings.userSettings.value.distanceUnit)
            assertEquals(VelocityUnit.METERS_PER_SECOND, settings.userSettings.value.velocityUnit)
            assertEquals(DistanceUnit.METERS, session.activeCalibration.value.distanceUnit)
            assertEquals(VelocityUnit.METERS_PER_SECOND, session.activeCalibration.value.velocityUnit)
            assertEquals(b.distanceYards, session.activeCalibration.value.distanceValue)
            assertEquals(b.title, session.activeCalibration.value.metadata.rifleName)
            assertEquals(1, settings.updates)
            assertEquals(1, session.updates)
        }
    }

    private class Profiles(initial: List<ShootingProfile>, active: ShootingProfile) : TargetRepository {
        var rows = initial
        override val activeProfile = MutableStateFlow<ShootingProfile?>(active)
        val deletes = mutableListOf<String>()
        val saves = mutableListOf<String>()
        val activeWrites = mutableListOf<String?>()
        var lookups = 0
        var failLookup = false
        var failSave = false
        var autoSelectAfterDelete = true

        override fun getShootingProfiles() = flow {
            lookups++
            if (failLookup) throw IOException("remaining profiles unavailable after completed delete")
            emit(rows)
        }
        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
            activeWrites += profile?.id
            activeProfile.value = profile
        }
        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
            saves += profile.id
            if (failSave) return Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            rows = rows.filterNot { it.id == profile.id } + profile
            activeProfile.value = profile
            return Result.Success(Unit)
        }
        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
            deletes += id
            rows = rows.filterNot { it.id == id }
            if (activeProfile.value?.id == id) {
                activeProfile.value = if (autoSelectAfterDelete) rows.maxByOrNull { it.timestampEpochMillis } else null
            }
            return Result.Success(Unit)
        }
        override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    }

    private class Settings : UserSettingsRepository {
        override val userSettings = MutableStateFlow(UserSettings())
        var fail = false
        var updates = 0
        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            updates++
            if (fail) throw IOException("settings unavailable after profile selection")
            userSettings.value = transform(userSettings.value)
        }
        override suspend fun resetToDefaults() { userSettings.value = UserSettings() }
    }

    private class Session : ActiveSessionRepository {
        override val activeCalibration = MutableStateFlow(TargetCalibration())
        var updates = 0
        override fun updateCalibration(calibration: TargetCalibration) {
            updates++
            activeCalibration.value = calibration
        }
        override fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) {
            updates++
            activeCalibration.value = transform(activeCalibration.value)
        }
        override fun resetCalibration() { activeCalibration.value = TargetCalibration() }
    }

    companion object {
        private fun profile(id: String, timestamp: Long, metric: Boolean) = ShootingProfile(
            id = id, title = "Profile $id", distanceYards = if (metric) 150f else 250f,
            caliberName = CaliberPreset.CAL_308_WIN.name, unitSymbol = MeasurementUnit.INCHES.name,
            turretIncrementName = TurretIncrement.MOA_QUARTER.name, rifleName = "Rifle $id",
            bulletGrain = "168", velocityFps = if (metric) "800" else "2800",
            distanceUnitName = if (metric) DistanceUnit.METERS.name else DistanceUnit.YARDS.name,
            velocityUnitName = if (metric) VelocityUnit.METERS_PER_SECOND.name else VelocityUnit.FEET_PER_SECOND.name,
            timestampEpochMillis = timestamp
        )
    }
}
