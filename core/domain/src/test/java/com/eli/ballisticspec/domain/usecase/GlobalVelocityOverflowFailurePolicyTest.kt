package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

/** Global float-text conversion contract, distinct from the manual form's Int formatting. */
class GlobalVelocityOverflowFailurePolicyTest {
    @Test fun legacyProfileMaximumMps_toFps_rejectsBeforeAnyStoreMutation() = runTest {
        val f=Fixture(Float.MAX_VALUE.toString(), "800", VelocityUnit.METERS_PER_SECOND)
        val profile=f.profiles.activeProfile.value
        val calibration=f.session.activeCalibration.value
        val settings=f.settings.userSettings.value
        f.change(VelocityUnit.FEET_PER_SECOND)
        f.assertUnchanged(profile, calibration, settings)
    }
    @Test fun calibrationMaximumMps_toFps_rejectsBeforeAnyStoreMutation() = runTest {
        val f=Fixture("800", Float.MAX_VALUE.toString(), VelocityUnit.METERS_PER_SECOND)
        val profile=f.profiles.activeProfile.value
        val calibration=f.session.activeCalibration.value
        val settings=f.settings.userSettings.value
        f.change(VelocityUnit.FEET_PER_SECOND)
        f.assertUnchanged(profile, calibration, settings)
    }
    @Test fun sameUnitMaximum_preservesOriginalFloatTextAndTag() = runTest {
        val raw=Float.MAX_VALUE.toString()
        val f=Fixture(raw, raw, VelocityUnit.METERS_PER_SECOND)
        f.change(VelocityUnit.METERS_PER_SECOND)
        f.assertVelocity(raw, VelocityUnit.METERS_PER_SECOND)
        assertEquals(listOf("calibration", "profile", "settings"), f.events)
    }
    @Test fun finiteFpsToMps_retainsFloatFormatting() = runTest {
        val f=Fixture("1000", "1000", VelocityUnit.FEET_PER_SECOND)
        f.change(VelocityUnit.METERS_PER_SECOND)
        f.assertVelocity("304.80002", VelocityUnit.METERS_PER_SECOND)
    }
    @Test fun finiteMpsToFps_aboveIntRange_remainsSupported() = runTest {
        val f=Fixture("3.0E9", "3.0E9", VelocityUnit.METERS_PER_SECOND)
        f.change(VelocityUnit.FEET_PER_SECOND)
        val value=f.profiles.activeProfile.value!!.velocityFps.toFloat()
        assertTrue(value.isFinite())
        assertEquals(9.84252e9f, value, 2048f)
        assertTrue(value>Int.MAX_VALUE)
        assertEquals(value, f.session.activeCalibration.value.metadata.velocityFps.toFloat(), 0f)
        assertEquals(VelocityUnit.FEET_PER_SECOND.name, f.profiles.activeProfile.value!!.velocityUnitName)
        assertEquals(VelocityUnit.FEET_PER_SECOND, f.settings.userSettings.value.velocityUnit)
    }
    @Test fun adjacentFloatRepresentabilityBoundary_acceptsFiniteAndRejectsOverflowWithoutWrites() = runTest {
        // Independently enumerated IEEE-754 adjacent MPS inputs for the stored Float factor.
        val accepted=Float.fromBits(0x7e9c0ebe)
        val rejected=Float.fromBits(0x7e9c0ebf)
        assertEquals(Math.nextUp(accepted), rejected, 0f)
        val finite=Fixture(accepted.toString(), accepted.toString(), VelocityUnit.METERS_PER_SECOND)
        finite.change(VelocityUnit.FEET_PER_SECOND)
        assertEquals(Float.MAX_VALUE, finite.profiles.activeProfile.value!!.velocityFps.toFloat(), 0f)
        val overflow=Fixture(rejected.toString(), "800", VelocityUnit.METERS_PER_SECOND)
        val profile=overflow.profiles.activeProfile.value
        val calibration=overflow.session.activeCalibration.value
        val settings=overflow.settings.userSettings.value
        overflow.change(VelocityUnit.FEET_PER_SECOND)
        overflow.assertUnchanged(profile, calibration, settings)
    }
    @Test fun blankAndMalformedText_keepExistingRawTextAndDestinationTagBehavior() = runTest {
        for(raw in listOf("", "legacy-not-numeric")) {
            val f=Fixture(raw, raw, VelocityUnit.METERS_PER_SECOND)
            f.change(VelocityUnit.FEET_PER_SECOND)
            f.assertVelocity(raw, VelocityUnit.FEET_PER_SECOND)
        }
    }

    private class Fixture(profileText: String, calibrationText: String, unit: VelocityUnit) {
        val events=mutableListOf<String>()
        val profiles=Profiles(events, ShootingProfile("legacy", "Legacy", 100f,
            CaliberPreset.CAL_308_WIN.name, MeasurementUnit.INCHES.name, TurretIncrement.MOA_QUARTER.name,
            "Rifle", "168", profileText, velocityUnitName=unit.name))
        val session=Session(events, TargetCalibration(velocityUnit=unit, metadata=TargetMetadata(velocityFps=calibrationText)))
        val settings=Settings(events, UserSettings(velocityUnit=unit))
        val change=ChangeTargetVelocityUnitUseCase(UpdateUnitPreferencesUseCase(settings, session, profiles))
        fun assertUnchanged(profile: ShootingProfile?, calibration: TargetCalibration, preferences: UserSettings) {
            assertEquals("A failed preflight must perform no writes", emptyList<String>(), events)
            assertEquals(profile, profiles.activeProfile.value)
            assertEquals(calibration, session.activeCalibration.value)
            assertEquals(preferences, settings.userSettings.value)
        }
        fun assertVelocity(text: String, unit: VelocityUnit) {
            assertEquals(text, profiles.activeProfile.value!!.velocityFps)
            assertEquals(unit.name, profiles.activeProfile.value!!.velocityUnitName)
            assertEquals(text, session.activeCalibration.value.metadata.velocityFps)
            assertEquals(unit, session.activeCalibration.value.velocityUnit)
            assertEquals(unit, settings.userSettings.value.velocityUnit)
        }
    }
    private class Profiles(private val events: MutableList<String>, profile: ShootingProfile) : TargetRepository {
        override val activeProfile=MutableStateFlow<ShootingProfile?>(profile)
        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) { activeProfile.value=profile }
        override fun getShootingProfiles()=MutableStateFlow(listOfNotNull(activeProfile.value))
        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
            events+="profile"; activeProfile.value=profile; return Result.Success(Unit)
        }
        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
        override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    }
    private class Settings(private val events: MutableList<String>, initial: UserSettings) : UserSettingsRepository {
        override val userSettings=MutableStateFlow(initial)
        override suspend fun updateSettings(transform: (UserSettings)->UserSettings) { events+="settings"; userSettings.value=transform(userSettings.value) }
        override suspend fun resetToDefaults() { userSettings.value=UserSettings() }
    }
    private class Session(private val events: MutableList<String>, initial: TargetCalibration) : ActiveSessionRepository {
        override val activeCalibration=MutableStateFlow(initial)
        override fun updateCalibration(calibration: TargetCalibration) { events+="calibration"; activeCalibration.value=calibration }
        override fun updateCalibration(transform: (TargetCalibration)->TargetCalibration) { updateCalibration(transform(activeCalibration.value)) }
        override fun resetCalibration() { updateCalibration(TargetCalibration()) }
    }
}
