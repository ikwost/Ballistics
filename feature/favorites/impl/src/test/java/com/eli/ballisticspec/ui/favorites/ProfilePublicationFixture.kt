package com.eli.ballisticspec.ui.favorites

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.savedStateJson
import com.eli.ballisticspec.domain.repository.*
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before

/** Gates exercise the actual use cases' suspension points; no use case is mocked. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ProfilePublicationFixture {
    protected lateinit var dispatcher: TestDispatcher
    protected lateinit var repository: PublicationTargetRepository
    protected lateinit var settings: PublicationSettingsRepository
    protected lateinit var images: PublicationImageRepository
    protected lateinit var handle: SavedStateHandle
    protected lateinit var cases: AddEditProfileUseCases
    protected lateinit var vm: AddEditProfileViewModel

    @Before fun fixture() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        repository = PublicationTargetRepository()
        settings = PublicationSettingsRepository()
        images = PublicationImageRepository()
        handle = SavedStateHandle()
        val session = object : ActiveSessionRepository {
            override val activeCalibration = MutableStateFlow(TargetCalibration())
            override fun updateCalibration(calibration: TargetCalibration) { activeCalibration.value = calibration }
            override fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) { activeCalibration.value = transform(activeCalibration.value) }
            override fun resetCalibration() { activeCalibration.value = TargetCalibration() }
        }
        val validator = ValidateProfileInputUseCase()
        cases = AddEditProfileUseCases(
            SaveFavoriteProfileUseCase(repository, SelectActiveProfileUseCase(repository, settings, session), validator),
            validator, GetProfileByIdUseCase(repository), CleanUpTempImageUseCase(images),
            ObserveActiveCalibrationUseCase(session), ObserveUserSettingsUseCase(settings)
        )
        vm = AddEditProfileViewModel(cases, handle)
    }
    @After fun closeFixture() { Dispatchers.resetMain() }
    protected fun drain() = dispatcher.scheduler.runCurrent()
    protected fun action(action: AddEditProfileUiAction) = vm.onAction(action)
    protected fun load(profile: ShootingProfile = storedProfile()) {
        repository.profiles = listOf(profile)
        action(AddEditProfileUiAction.InitWithProfile(profile.id)); drain()
    }
    protected fun draft(): ProfileFormDraft? = handle.get<String>("profile_form_draft")?.let {
        savedStateJson.decodeFromString<ProfileFormDraft>(it)
    }
    protected fun storedProfile(id: String = "existing", title: String = "Stored") = ShootingProfile(
        id = id, title = title, rifleName = title, distanceYards = 100f,
        caliberName = CaliberPreset.CAL_308_WIN.name, unitSymbol = MeasurementUnit.INCHES.name,
        turretIncrementName = TurretIncrement.MOA_QUARTER.name, bulletGrain = "168", velocityFps = "2800",
        ballisticCoefficient = .5f, barrelTwistInches = 10f, bulletLengthInches = 1.2f,
        dragModelName = "G7", powderTempSensitivityFpsPerF = 1.75f,
        trueClickValueRatio = 1.025f, defaultReticleId = "retained-reticle", zeroLatitudeDegrees = 42f,
        zeroTemperatureCelsius = 12f, zeroPressureHpa = 995f, zeroRelativeHumidityPercent = 61f,
        zeroPowderTempCelsius = 18f, zeroLookAngleDegrees = 3f, zeroAzimuthDegrees = 123f,
        zeroCrosswindMps = 2f, zeroOffsetElevationMeters = .01f, zeroOffsetWindageMeters = -.02f
    )
}

class PublicationTargetRepository : TargetRepository {
    var profiles: List<ShootingProfile> = emptyList()
    val reads = ArrayDeque<CompletableDeferred<List<ShootingProfile>>>()
    var readStarts = 0
    val writes = mutableListOf<ShootingProfile>()
    val writeGates = mutableMapOf<String, CompletableDeferred<Result<Unit, DataError.LocalDatabase>>>()
    override val activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) { activeProfile.value = profile }
    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flow {
        readStarts++
        emit(if (reads.isEmpty()) profiles else reads.removeFirst().await())
    }
    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        writes.add(profile)
        val result = writeGates.remove(profile.title)?.await() ?: Result.Success(Unit)
        if (result is Result.Success) profiles = profiles.filterNot { it.id == profile.id } + profile
        return result
    }
    override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
}

class PublicationSettingsRepository : UserSettingsRepository {
    var value = UserSettings()
    val reads = ArrayDeque<CompletableDeferred<UserSettings>>()
    var readStarts = 0
    override val userSettings: Flow<UserSettings> = flow {
        readStarts++
        emit(if (reads.isEmpty()) value else reads.removeFirst().await())
    }
    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) { value = transform(value) }
    override suspend fun resetToDefaults() { value = UserSettings() }
}

class PublicationImageRepository : ImageFileRepository {
    val started = mutableListOf<String?>()
    val completed = mutableListOf<String?>()
    val gates = mutableMapOf<String, CompletableDeferred<Unit>>()
    override suspend fun deleteTempImage(uriString: String?) {
        started.add(uriString)
        gates.remove(uriString)?.await()
        completed.add(uriString)
    }
    override suspend fun copyUriToCache(sourceUriString: String, prefix: String): Result<String, DataError.LocalDatabase> = Result.Success(sourceUriString)
}
