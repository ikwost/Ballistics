package com.eli.ballisticspec.ui.favorites

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.*
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CompletableDeferred

/** Actual use cases with independent, faulting persistence boundaries. */
internal class PartialProfileWriteFixture {
    val profiles = Profiles()
    val settings = Settings()
    val session = Session()
    private val selection = SelectActiveProfileUseCase(profiles, settings, session)
    val favorites = FavoritesViewModel(FavoritesUseCases(GetFavoritesUseCase(profiles), selection,
        DeleteFavoriteProfileUseCase(profiles, selection)), SavedStateHandle())
    private val validator = ValidateProfileInputUseCase()
    private val images = object : ImageFileRepository {
        override suspend fun deleteTempImage(uriString: String?) {}
        override suspend fun copyUriToCache(sourceUriString: String, prefix: String): Result<String, DataError.LocalDatabase> = Result.Success(sourceUriString)
    }
    val form = AddEditProfileViewModel(AddEditProfileUseCases(
        SaveFavoriteProfileUseCase(profiles, selection, validator), validator, GetProfileByIdUseCase(profiles),
        CleanUpTempImageUseCase(images), ObserveActiveCalibrationUseCase(session), ObserveUserSettingsUseCase(settings)
    ), SavedStateHandle())
    private val owner = ViewModelStore().apply { put("favorites", favorites); put("form", form) }
    fun close() = owner.clear()

    fun profile(id: String, metric: Boolean = false, timestamp: Long = 1) = ShootingProfile(
        id=id, title="Profile $id", distanceYards=if(metric) 100f else 200f,
        caliberName=CaliberPreset.CAL_308_WIN.name, unitSymbol=MeasurementUnit.INCHES.name,
        turretIncrementName=TurretIncrement.MOA_QUARTER.name, rifleName="Rifle", bulletGrain="168",
        velocityFps=if(metric) "800" else "2800", distanceUnitName=if(metric) DistanceUnit.METERS.name else DistanceUnit.YARDS.name,
        velocityUnitName=if(metric) VelocityUnit.METERS_PER_SECOND.name else VelocityUnit.FEET_PER_SECOND.name,
        timestampEpochMillis=timestamp)

    class Profiles : TargetRepository {
        val rows = MutableStateFlow<List<ShootingProfile>>(emptyList())
        override val activeProfile = MutableStateFlow<ShootingProfile?>(null)
        val writes = mutableListOf<ShootingProfile>()
        val deletes = mutableListOf<String>()
        var failSave = false
        override fun getShootingProfiles() = rows
        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) { activeProfile.value=profile }
        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
            writes += profile
            if(failSave) return Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            rows.value=(rows.value.filterNot { it.id==profile.id } + profile).sortedByDescending { it.timestampEpochMillis }
            activeProfile.value=profile
            return Result.Success(Unit)
        }
        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
            deletes += id
            val wasActive=activeProfile.value?.id==id
            // Room's DELETE succeeds for an absent row; the repository activates the
            // first remaining row from its timestamp-descending DAO stream.
            rows.value=rows.value.filterNot { it.id==id }.sortedByDescending { it.timestampEpochMillis }
            if(wasActive) activeProfile.value=rows.value.firstOrNull()
            return Result.Success(Unit)
        }
        override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    }
    class Settings : UserSettingsRepository {
        override val userSettings=MutableStateFlow(UserSettings())
        var failUpdate=false
        var updates=0
        var completedUpdates=0
        var writeGate: CompletableDeferred<Unit>?=null
        override suspend fun updateSettings(transform: (UserSettings)->UserSettings) {
            updates++
            writeGate?.await()
            if(failUpdate) throw java.io.IOException("settings failed after profile write")
            userSettings.value=transform(userSettings.value)
            completedUpdates++
        }
        override suspend fun resetToDefaults() { userSettings.value=UserSettings() }
    }
    class Session : ActiveSessionRepository {
        override val activeCalibration=MutableStateFlow(TargetCalibration())
        override fun updateCalibration(calibration: TargetCalibration) { activeCalibration.value=calibration }
        override fun updateCalibration(transform: (TargetCalibration)->TargetCalibration) { activeCalibration.value=transform(activeCalibration.value) }
        override fun resetCalibration() { activeCalibration.value=TargetCalibration() }
    }
}
