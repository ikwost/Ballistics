package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.BallisticError
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DenseTrajectoryPoint
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.StabilityClassification
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UnitSynchronizationError
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import com.eli.ballisticspec.core.model.WezSensitivityAttribution
import com.eli.ballisticspec.core.model.WezTargetSilhouette
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.core.model.WilsonConfidenceInterval
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.AimingMethod
import com.eli.ballisticspec.core.model.displayName
import com.eli.ballisticspec.core.model.nativeName
import com.eli.ballisticspec.core.model.searchRelevance
import com.eli.ballisticspec.core.model.zeroParameters
import com.eli.ballisticspec.domain.ballistics.BallisticTrajectoryDraft
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.export.BallisticCsvEncoder
import com.eli.ballisticspec.domain.favorites.ProfileFormCalculator
import com.eli.ballisticspec.domain.favorites.ProfilePresetDefaults
import com.eli.ballisticspec.domain.match.MatchExchangeManager
import com.eli.ballisticspec.domain.match.MatchWindDraftState
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.sniper.DensityAltitudeResolution
import com.eli.ballisticspec.domain.usecase.TruingInput
import com.eli.ballisticspec.domain.usecase.TruingMode
import com.eli.ballisticspec.domain.usecase.TruingResult
import com.eli.ballisticspec.domain.util.DensityAltitudeRejection
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import platform.Foundation.NSUUID

/** Bootstraps [IosAppGraph] with Apple Foundation, CoreMotion, and CoreBluetooth adapters plus Wave 3 stubs. */
object IosHostBootstrap {
    fun createDefaultGraph(): IosAppGraph {
        val imageFileRepository = IosImageFileRepository()
        val imageAcquisitionRepository = IosImageAcquisitionRepository(imageFileRepository)
        return IosAppGraphFactory.create(
            blePeripheralRepository = IosCoreBluetoothBleRepository(),
            deviceSensorRepository = IosCoreMotionSensorRepository(),
            documentScannerEngine = UnsupportedDocumentScannerEngine(),
            imageAcquisitionRepository = imageAcquisitionRepository,
            imageFileRepository = imageFileRepository,
            shotTimerController = UnsupportedShotTimerController(),
        )
    }

    fun createGraphForPaths(
        databasePath: String,
        userSettingsPath: String,
    ): IosAppGraph {
        val imageFileRepository = IosImageFileRepository(
            cacheDirectoryPath = siblingIosImageCacheDirectory(databasePath),
        )
        val imageAcquisitionRepository = IosImageAcquisitionRepository(imageFileRepository)
        return IosAppGraphFactory.createForPaths(
            databasePath = databasePath,
            userSettingsPath = userSettingsPath,
            blePeripheralRepository = IosCoreBluetoothBleRepository(),
            deviceSensorRepository = IosCoreMotionSensorRepository(),
            documentScannerEngine = UnsupportedDocumentScannerEngine(),
            imageAcquisitionRepository = imageAcquisitionRepository,
            imageFileRepository = imageFileRepository,
            shotTimerController = UnsupportedShotTimerController(),
        )
    }

    fun asCoreMotionRepository(graph: IosAppGraph): IosCoreMotionSensorRepository? =
        graph.deviceSensorRepository as? IosCoreMotionSensorRepository

    fun asCoreBluetoothRepository(graph: IosAppGraph): IosCoreBluetoothBleRepository? =
        graph.blePeripheralRepository as? IosCoreBluetoothBleRepository
}

/** Swift-friendly language option exposing shared NFD-searchable metadata without enum extension overhead. */
data class IosLanguageOption(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isSystem: Boolean,
)

/** Swift-friendly validation result for ballistic custom distance strings. */
data class IosCustomDistanceParseResult(
    val isValid: Boolean,
    val value: Float,
)

/** Swift-friendly snapshot of resolved or converted trajectory parameters (avoids KotlinFloat boxing). */
class IosTrajectoryParamsSnapshot(
    val ammoPresetName: String,
    val zeroDistance: Float,
    val muzzleVelocityMps: Float,
    val ballisticCoefficientG1: Float,
    val sightHeightInches: Float,
    val riserHeightInches: Float,
    val bulletWeightGrains: Float,
    val unitSystem: MeasurementUnitSystem,
    private val customDistances: List<Float>,
) {
    val customDistancesCount: Int
        get() = customDistances.size

    fun customDistanceAt(index: Int): Float =
        customDistances.getOrElse(index) { 0f }
}

/** Mutable request builder accumulated from Swift value types prior to invoking [IosTrajectoryBridge]. */
class IosTrajectoryRequestBuilder(
    private val ammoPresetName: String,
    private val zeroDistance: Float,
    private val muzzleVelocityMps: Float,
    private val ballisticCoefficientG1: Float,
    private val sightHeightInches: Float,
    private val riserHeightInches: Float,
    private val bulletWeightGrains: Float,
    private val unitSystem: MeasurementUnitSystem,
) {
    private val customDistances = mutableListOf<Float>()
    private val overrides = mutableSetOf<ProfileOverride>()

    fun addCustomDistance(distance: Float): IosTrajectoryRequestBuilder {
        customDistances.add(distance)
        return this
    }

    fun addOverride(profileOverride: ProfileOverride): IosTrajectoryRequestBuilder {
        overrides.add(profileOverride)
        return this
    }

    internal fun buildParams(): BallisticTrajectoryParams = BallisticTrajectoryParams(
        ammoPreset = AmmoTrajectoryPreset.entries.firstOrNull { it.name == ammoPresetName }
            ?: AmmoTrajectoryPreset.default(),
        zeroDistance = zeroDistance,
        muzzleVelocityMps = muzzleVelocityMps,
        ballisticCoefficientG1 = ballisticCoefficientG1,
        sightHeightInches = sightHeightInches,
        riserHeightInches = riserHeightInches,
        bulletWeightGrains = bulletWeightGrains,
        unitSystem = unitSystem,
        customDistances = customDistances.toList(),
    )

    internal fun buildOverrides(): Set<ProfileOverride> = overrides.toSet()
}

/** Swift-friendly SKIE sealed outcome carrying pre-computed RFC-4180 CSV alongside trajectory data. */
sealed interface IosTrajectoryOutcome {
    class Success(
        val effectiveParams: IosTrajectoryParamsSnapshot,
        val points: List<TrajectoryPoint>,
        val denseCurvePoints: List<DenseTrajectoryPoint>,
        val hasNearZero: Boolean,
        val nearZeroDistance: Float,
        val farZeroDistance: Float,
        val apexDistance: Float,
        val apexHeightDeviation: Float,
        val defaultCsv: String,
    ) : IosTrajectoryOutcome

    data class Failure(val error: BallisticError) : IosTrajectoryOutcome
}

private fun BallisticTrajectoryParams.toIosSnapshot(): IosTrajectoryParamsSnapshot =
    IosTrajectoryParamsSnapshot(
        ammoPresetName = ammoPreset.name,
        zeroDistance = zeroDistance,
        muzzleVelocityMps = muzzleVelocityMps,
        ballisticCoefficientG1 = ballisticCoefficientG1,
        sightHeightInches = sightHeightInches,
        riserHeightInches = riserHeightInches,
        bulletWeightGrains = bulletWeightGrains,
        unitSystem = unitSystem,
        customDistances = customDistances,
    )

/** Swift-friendly settings facade eliminating multi-argument data-class copy boilerplate across Objective-C. */
class IosSettingsBridge(private val graph: IosAppGraph) {
    fun observeUserSettings(): Flow<UserSettings> = graph.observeUserSettingsUseCase()

    fun allLanguages(): List<IosLanguageOption> = AppLanguage.entries.map { it.toIosOption() }

    fun searchLanguages(query: String): List<IosLanguageOption> {
        if (query.isBlank()) return allLanguages()
        return AppLanguage.entries
            .asSequence()
            .map { language -> language to language.searchRelevance(query) }
            .filter { (_, score) -> score > 0 }
            .sortedByDescending { (_, score) -> score }
            .map { (language, _) -> language.toIosOption() }
            .toList()
    }

    suspend fun updateTheme(themeMode: ThemeMode, nightVisionColor: NightVisionColor) {
        graph.updateUserSettingsUseCase { current ->
            current.copy(
                themeMode = themeMode,
                nightVisionColor = nightVisionColor,
            )
        }
    }

    suspend fun updateLanguage(languageCode: String) {
        val target = if (languageCode.isBlank()) {
            AppLanguage.SYSTEM
        } else {
            AppLanguage.fromCode(languageCode)
        }
        graph.updateUserSettingsUseCase { current ->
            current.copy(language = target)
        }
    }

    suspend fun updateStartScreen(startScreen: AppStartScreen) {
        graph.updateUserSettingsUseCase { current ->
            current.copy(startScreen = startScreen)
        }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        graph.updateUserSettingsUseCase { current ->
            current.copy(keepScreenOn = enabled)
        }
    }

    suspend fun applyUnitSystemPreset(preset: MeasurementUnitSystem): UnitSynchronizationError? =
        graph.applyUnitSystemPresetUseCase(preset).errorOrNull()

    suspend fun changeScaleUnit(unit: MeasurementUnit): UnitSynchronizationError? =
        graph.changeTargetMeasurementUnitUseCase(unit).errorOrNull()

    suspend fun changeDistanceUnit(unit: DistanceUnit): UnitSynchronizationError? =
        graph.changeTargetDistanceUnitUseCase(unit).errorOrNull()

    suspend fun changeTurretIncrement(increment: TurretIncrement): UnitSynchronizationError? =
        graph.changeTargetTurretIncrementUseCase(increment).errorOrNull()

    suspend fun changeVelocityUnit(unit: VelocityUnit): UnitSynchronizationError? =
        graph.changeTargetVelocityUnitUseCase(unit).errorOrNull()

    suspend fun updateBulletWeightUnit(unit: BulletWeightUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(bulletWeightUnit = unit) }
    }

    suspend fun updateTemperatureUnit(unit: TemperatureUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(temperatureUnit = unit) }
    }

    suspend fun updatePressureUnit(unit: PressureUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(pressureUnit = unit) }
    }

    suspend fun updateAltitudeUnit(unit: AltitudeUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(altitudeUnit = unit) }
    }

    suspend fun updateWindSpeedUnit(unit: WindSpeedUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(windSpeedUnit = unit) }
    }

    suspend fun updateEnergyUnit(unit: EnergyUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(energyUnit = unit) }
    }

    suspend fun updateBulletDimensionUnit(unit: BulletDimensionUnit) {
        graph.updateUserSettingsUseCase { current -> current.copy(bulletDimensionUnit = unit) }
    }

    suspend fun updateHideInlineMetricButtons(hide: Boolean) {
        graph.updateUserSettingsUseCase { current -> current.copy(hideInlineMetricButtons = hide) }
    }

    suspend fun updateShowImpactNumbers(show: Boolean) {
        graph.updateUserSettingsUseCase { current -> current.copy(showImpactNumbersOnCanvas = show) }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        graph.updateUserSettingsUseCase { current -> current.copy(hapticFeedbackEnabled = enabled) }
    }

    suspend fun updateAutoMagnifier(enabled: Boolean) {
        graph.updateUserSettingsUseCase { current -> current.copy(autoMagnifierEnabled = enabled) }
    }

    suspend fun updateHighVisRangeHud(enabled: Boolean) {
        graph.updateUserSettingsUseCase { current -> current.copy(highVisRangeHudEnabled = enabled) }
    }

    suspend fun resetUserSettings() {
        graph.resetUserSettingsUseCase()
    }

    suspend fun resetUserSettingsChecked(): UnitSynchronizationError? =
        graph.resetUserSettingsUseCase().errorOrNull()

    fun sampleStringKeys(): List<StringKey> = listOf(
        StringKey.SettingsTitle,
        StringKey.SettingsLoadFailed,
        StringKey.SettingsSaveFailed,
    )

    private fun AppLanguage.toIosOption(): IosLanguageOption = IosLanguageOption(
        code = code,
        displayName = displayName,
        nativeName = nativeName,
        isSystem = this == AppLanguage.SYSTEM,
    )

    private fun Result<Unit, UnitSynchronizationError>.errorOrNull(): UnitSynchronizationError? =
        when (this) {
            is Result.Success -> null
            is Result.Error -> error
        }
}

/** Swift-friendly trajectory helper delegating resolution, simulation, unit conversion, and CSV export to `:core:domain`. */
class IosTrajectoryBridge(private val graph: IosAppGraph) {
    suspend fun summarizeDefault(): BallisticTrajectoryResult? =
        when (val result = graph.calculateBallisticTrajectoryUseCase(BallisticTrajectoryParams())) {
            is Result.Success -> result.data
            is Result.Error -> null
        }

    suspend fun resolveInitialParams(): IosTrajectoryParamsSnapshot {
        val effective = resolveEffectiveParams(BallisticTrajectoryParams(), emptySet())
        return effective.toIosSnapshot()
    }

    suspend fun calculate(request: IosTrajectoryRequestBuilder): IosTrajectoryOutcome {
        val effective = resolveEffectiveParams(request.buildParams(), request.buildOverrides())
        return when (val result = graph.calculateBallisticTrajectoryUseCase(effective)) {
            is Result.Success -> {
                val data = result.data
                val defaultColumns = BallisticColumn.entries.filter { it.defaultVisible }
                val csv = BallisticCsvEncoder.encodeLiveCsv(
                    points = data.points,
                    visibleColumns = defaultColumns,
                    isMetric = data.params.unitSystem == MeasurementUnitSystem.METRIC,
                )
                IosTrajectoryOutcome.Success(
                    effectiveParams = data.params.toIosSnapshot(),
                    points = data.points,
                    denseCurvePoints = data.denseCurvePoints,
                    hasNearZero = data.nearZeroDistance != null,
                    nearZeroDistance = data.nearZeroDistance ?: 0f,
                    farZeroDistance = data.farZeroDistance,
                    apexDistance = data.apexDistance,
                    apexHeightDeviation = data.apexHeightDeviation,
                    defaultCsv = csv,
                )
            }
            is Result.Error -> IosTrajectoryOutcome.Failure(result.error)
        }
    }

    suspend fun encodeLiveCsv(
        request: IosTrajectoryRequestBuilder,
        columnNames: List<String>,
    ): String? {
        val effective = resolveEffectiveParams(request.buildParams(), request.buildOverrides())
        return when (val result = graph.calculateBallisticTrajectoryUseCase(effective)) {
            is Result.Success -> {
                val requestedColumns = columnNames.mapNotNull { name ->
                    BallisticColumn.entries.firstOrNull { it.name == name }
                }
                val columns = requestedColumns.ifEmpty {
                    BallisticColumn.entries.filter { it.defaultVisible }
                }
                BallisticCsvEncoder.encodeLiveCsv(
                    points = result.data.points,
                    visibleColumns = columns,
                    isMetric = result.data.params.unitSystem == MeasurementUnitSystem.METRIC,
                )
            }
            is Result.Error -> null
        }
    }

    fun convertUnitSystem(
        request: IosTrajectoryRequestBuilder,
        targetSystem: MeasurementUnitSystem,
    ): IosTrajectoryParamsSnapshot {
        val params = request.buildParams()
        val draft = BallisticTrajectoryDraft(
            manualParams = params,
            overrides = request.buildOverrides(),
            lastEffectiveUnitSystem = params.unitSystem,
        )
        return draft.withUnitSystem(targetSystem).manualParams.toIosSnapshot()
    }

    fun parseValidCustomDistance(rawInput: String): IosCustomDistanceParseResult {
        val parsed = BallisticTrajectoryDraft.parseValidCustomDistance(rawInput)
        return IosCustomDistanceParseResult(
            isValid = parsed != null,
            value = parsed ?: 0f,
        )
    }

    private suspend fun resolveEffectiveParams(
        manualParams: BallisticTrajectoryParams,
        overrides: Set<ProfileOverride>,
    ): BallisticTrajectoryParams {
        val userSettings = graph.observeUserSettingsUseCase().first()
        val activeProfile = graph.observeActiveProfileUseCase().firstOrNull()
        val calibration = graph.observeActiveCalibrationUseCase().first()
        return graph.resolveBallisticTrajectoryParamsUseCase(
            manualParams = manualParams,
            overrides = overrides,
            activeProfile = activeProfile,
            calibration = calibration,
            userSettings = userSettings,
        )
    }
}

/** Swift-friendly Miller gyroscopic stability readout (avoids KotlinFloat? boxing). */
data class IosStabilityReadout(
    val hasValue: Boolean,
    val factor: Float,
    val classification: StabilityClassification?,
)

/** Swift-friendly U04 velocity unit conversion result. */
data class IosVelocityConversionResult(
    val isVelocityMps: Boolean,
    val velocityValue: String,
    val conversionFailed: Boolean,
)

/** Swift-friendly preset defaults computed via shared [ProfileFormCalculator]. */
data class IosProfilePresetDefaults(
    val caliberName: String,
    val turretIncrementName: String?,
    val ammoPresetName: String?,
    val velocityValue: String,
    val ballisticCoefficient: String,
    val bulletGrain: String,
    val barrelTwistInches: String,
    val bulletLengthInches: String,
    val stability: IosStabilityReadout,
)

/** Swift-friendly SKIE outcome for profile deletion (avoids primitive Boolean async boxing ambiguity). */
data class IosDeleteProfileOutcome(val succeeded: Boolean)

/** Swift-friendly SKIE sealed save outcome for profile creation and editing. */
sealed interface IosProfileSaveOutcome {
    data object Success : IosProfileSaveOutcome
    data class Failure(val error: ProfileSaveError) : IosProfileSaveOutcome
}

/** Swift-friendly profile form draft payload mapped into [ProfileInput]. */
class IosProfileDraftInput(
    val id: String?,
    val title: String,
    val rifleName: String,
    val gunTypeName: String,
    val caliberName: String,
    val bulletGrain: String,
    val velocityFps: String,
    val velocityUnitName: String,
    val ballisticCoefficient: Float,
    val distanceYards: Float,
    val zeroDistanceYards: Float,
    val distanceUnitName: String,
    val unitSymbol: String,
    val turretIncrementName: String,
    val riserHeightInches: Float,
    val barrelTwistInches: Float,
    val bulletLengthInches: Float,
    val twistDirectionName: String,
    val notes: String,
    val imageUri: String?,
)

/** Swift-friendly Favorites & profile facade delegating validation, persistence, sync, and photo copy to `:app:shared`. */
class IosFavoritesBridge(private val graph: IosAppGraph) {
    fun observeFavorites(): Flow<List<ShootingProfile>> = graph.getFavoritesUseCase()

    fun observeActiveProfile(): Flow<ShootingProfile?> = graph.observeActiveProfileUseCase()

    suspend fun getProfileById(id: String): ShootingProfile? = graph.getProfileByIdUseCase(id)

    suspend fun saveProfile(draft: IosProfileDraftInput): IosProfileSaveOutcome {
        val existing = draft.id?.let { graph.getProfileByIdUseCase(it) }
        val input = ProfileInput(
            id = draft.id,
            title = draft.title,
            distanceYards = draft.distanceYards,
            caliberName = draft.caliberName,
            unitSymbol = draft.unitSymbol,
            turretIncrementName = draft.turretIncrementName,
            rifleName = draft.rifleName,
            bulletGrain = draft.bulletGrain,
            velocityFps = draft.velocityFps,
            gunTypeName = draft.gunTypeName,
            riserHeightInches = draft.riserHeightInches,
            zeroDistanceYards = draft.zeroDistanceYards,
            ballisticCoefficient = draft.ballisticCoefficient,
            distanceUnitName = draft.distanceUnitName,
            velocityUnitName = draft.velocityUnitName,
            notes = draft.notes,
            imageUri = draft.imageUri,
            zeroRelativeHumidityPercent = existing?.zeroRelativeHumidityPercent ?: 50.0f,
            zeroPowderTempCelsius = existing?.zeroPowderTempCelsius ?: 15.0f,
            zeroLookAngleDegrees = existing?.zeroLookAngleDegrees ?: 0.0f,
            zeroAzimuthDegrees = existing?.zeroAzimuthDegrees ?: 0.0f,
            zeroLatitudeDegrees = existing?.zeroLatitudeDegrees ?: 0.0f,
            zeroCrosswindMps = existing?.zeroCrosswindMps ?: 0.0f,
            zeroOffsetElevationMeters = existing?.zeroOffsetElevationMeters ?: 0.0f,
            zeroOffsetWindageMeters = existing?.zeroOffsetWindageMeters ?: 0.0f,
            zeroingLevelName = existing?.zeroingLevelName ?: "SIMPLE",
            zeroTemperatureCelsius = existing?.zeroTemperatureCelsius ?: 15.0f,
            zeroPressureHpa = existing?.zeroPressureHpa ?: 1013.25f,
            mvTempTable = existing?.mvTempTable ?: emptyList(),
            isMvTempTableEnabled = existing?.isMvTempTableEnabled ?: false,
            twistDirectionName = draft.twistDirectionName,
            barrelTwistInches = draft.barrelTwistInches,
            bulletLengthInches = draft.bulletLengthInches,
            zeroHeightInches = existing?.zeroHeightInches ?: 0.0f,
            zeroHeightDirectionName = existing?.zeroHeightDirectionName ?: "UP",
            zeroOffsetInches = existing?.zeroOffsetInches ?: 0.0f,
            zeroOffsetDirectionName = existing?.zeroOffsetDirectionName ?: "RIGHT",
            ssfElevation = existing?.ssfElevation ?: 1.0f,
            ssfWindage = existing?.ssfWindage ?: 1.0f,
        )
        return when (val result = graph.saveFavoriteProfileUseCase(input)) {
            is Result.Success -> IosProfileSaveOutcome.Success
            is Result.Error -> IosProfileSaveOutcome.Failure(result.error)
        }
    }

    suspend fun deleteProfile(id: String): IosDeleteProfileOutcome =
        IosDeleteProfileOutcome(succeeded = graph.deleteFavoriteProfileUseCase(id) is Result.Success)

    suspend fun selectActiveProfile(id: String): UnitSynchronizationError? {
        val profile = graph.getProfileByIdUseCase(id)
            ?: return UnitSynchronizationError.PROFILE_WRITE_FAILED
        return when (val result = graph.selectActiveProfileUseCase(profile)) {
            is Result.Success -> null
            is Result.Error -> result.error
        }
    }

    suspend fun cacheImageUri(sourceUriString: String, prefix: String): String =
        graph.imageAcquisitionRepository.copyUriToCache(sourceUriString, prefix)

    fun createCameraTempImage(): CameraTempImage? =
        graph.imageAcquisitionRepository.createCameraTempImage()

    fun calculateStability(
        bulletGrain: String,
        caliberName: String,
        bulletLengthInches: String,
        barrelTwistInches: String,
        velocityValue: String,
        isVelocityMps: Boolean,
    ): IosStabilityReadout {
        val caliber = CaliberPreset.fromValue(caliberName)
        val readout = ProfileFormCalculator.calculateStability(
            bulletGrain = bulletGrain,
            caliberPreset = caliber,
            bulletLengthInches = bulletLengthInches,
            barrelTwistInches = barrelTwistInches,
            velocityValue = velocityValue,
            isVelocityMps = isVelocityMps,
        )
        return IosStabilityReadout(
            hasValue = readout.factor != null,
            factor = readout.factor ?: 0f,
            classification = readout.classification,
        )
    }

    fun convertVelocityUnit(
        rawVelocity: String,
        currentIsMps: Boolean,
        targetIsMps: Boolean,
    ): IosVelocityConversionResult {
        val converted = ProfileFormCalculator.convertVelocityUnit(
            rawVelocity = rawVelocity,
            currentIsMps = currentIsMps,
            targetIsMps = targetIsMps,
        )
        return IosVelocityConversionResult(
            isVelocityMps = converted.isVelocityMps,
            velocityValue = converted.velocityValue,
            conversionFailed = converted.conversionFailed,
        )
    }

    fun defaultsForGunType(
        gunTypeName: String,
        isVelocityMps: Boolean,
        currentVelocity: String,
        currentBc: String,
        currentGrain: String,
    ): IosProfilePresetDefaults = ProfileFormCalculator.defaultsForGunType(
        preset = GunTypePreset.fromValue(gunTypeName),
        isVelocityMps = isVelocityMps,
        currentVelocity = currentVelocity,
        currentBc = currentBc,
        currentGrain = currentGrain,
    ).toIosDefaults()

    fun defaultsForCaliber(
        caliberName: String,
        isVelocityMps: Boolean,
        currentVelocity: String,
        currentBc: String,
        currentGrain: String,
    ): IosProfilePresetDefaults = ProfileFormCalculator.defaultsForCaliber(
        caliber = CaliberPreset.fromValue(caliberName),
        isVelocityMps = isVelocityMps,
        currentVelocity = currentVelocity,
        currentBc = currentBc,
        currentGrain = currentGrain,
    ).toIosDefaults()

    fun defaultsForAmmoPreset(
        ammoPresetName: String,
        isVelocityMps: Boolean,
    ): IosProfilePresetDefaults {
        val preset = AmmoTrajectoryPreset.entries.firstOrNull { it.name == ammoPresetName }
            ?: AmmoTrajectoryPreset.default()
        return ProfileFormCalculator.defaultsForAmmoPreset(
            preset = preset,
            isVelocityMps = isVelocityMps,
        ).toIosDefaults()
    }

    private fun ProfilePresetDefaults.toIosDefaults(): IosProfilePresetDefaults =
        IosProfilePresetDefaults(
            caliberName = selectedCaliber.name,
            turretIncrementName = selectedTurret?.name,
            ammoPresetName = selectedAmmoPreset?.name,
            velocityValue = velocityValue,
            ballisticCoefficient = ballisticCoefficient,
            bulletGrain = bulletGrain,
            barrelTwistInches = barrelTwistInches,
            bulletLengthInches = bulletLengthInches,
            stability = IosStabilityReadout(
                hasValue = stability.factor != null,
                factor = stability.factor ?: 0f,
                classification = stability.classification,
            ),
        )
}

/** Swift-friendly strict match wind parse result (0..50 m/s canonical bounds via [MatchWindDraftState]). */
data class IosWindParseOutcome(
    val isValid: Boolean,
    val hasCanonicalMps: Boolean,
    val canonicalMps: Float,
    val formattedDisplay: String,
)

/** Swift-friendly SKIE sealed outcome for BSPEC1 match export. */
sealed interface IosMatchExportOutcome {
    data class Success(val encoded: String) : IosMatchExportOutcome
    data class Failure(val message: String) : IosMatchExportOutcome
}

/** Swift-friendly SKIE sealed outcome for BSPEC1 match import. */
sealed interface IosMatchImportOutcome {
    data class Success(val sectorId: String, val sectorName: String) : IosMatchImportOutcome
    data class Failure(val message: String) : IosMatchImportOutcome
}

/** Swift-friendly Match Management facade delegating Room hierarchy CRUD and BSPEC1 QR exchange to `:app:shared`. */
class IosMatchBridge(private val graph: IosAppGraph) {
    fun stageDescription(stage: Stage): String = stage.description

    fun observeSectorsWithStages(): Flow<List<SectorWithStages>> =
        graph.sectorRepository.getSectorsWithStages()

    suspend fun createSector(name: String): String {
        val id = NSUUID().UUIDString
        graph.sectorRepository.saveSector(
            Sector(id = id, name = name.trim()),
        )
        return id
    }

    suspend fun deleteSector(sectorId: String) {
        graph.sectorRepository.deleteSector(sectorId)
    }

    suspend fun createStageWithDefaultCard(
        sectorId: String,
        name: String,
        timeLimitSeconds: Int,
        description: String,
        defaultCardName: String,
    ): String {
        val stageId = NSUUID().UUIDString
        graph.sectorRepository.saveStage(
            Stage(
                id = stageId,
                sectorId = sectorId,
                name = name.trim(),
                timeLimitSeconds = timeLimitSeconds.coerceIn(1, 3600),
                description = description.trim(),
            ),
        )
        val cardId = NSUUID().UUIDString
        graph.sectorRepository.saveTargetCard(
            TargetCard(
                id = cardId,
                stageId = stageId,
                cardName = defaultCardName.ifBlank { "DOPE Card" },
            ),
        )
        return stageId
    }

    suspend fun deleteStage(stageId: String) {
        graph.sectorRepository.deleteStage(stageId)
    }

    suspend fun addTargetEntry(
        cardId: String,
        label: String,
        distanceMeters: Float,
        inclinationDegrees: Float,
        azimuthDegrees: Float,
        hasWind: Boolean,
        windSpeedMps: Float,
        hasWindClock: Boolean,
        windDirectionClock: Float,
    ): String {
        val entryId = NSUUID().UUIDString
        val existingCount = graph.sectorRepository.getTargetEntries(cardId).size
        graph.sectorRepository.saveTargetEntry(
            TargetEntry(
                id = entryId,
                cardId = cardId,
                label = label.trim(),
                distanceMeters = distanceMeters,
                inclinationDegrees = inclinationDegrees,
                azimuthDegrees = azimuthDegrees,
                windSpeedMps = if (hasWind) windSpeedMps else null,
                windDirectionClock = if (hasWindClock) windDirectionClock else null,
                sortOrder = existingCount,
            ),
        )
        return entryId
    }

    suspend fun deleteTargetEntry(entryId: String) {
        graph.sectorRepository.deleteTargetEntry(entryId)
    }

    fun parseMatchWindInput(rawText: String, unit: WindSpeedUnit): IosWindParseOutcome {
        if (rawText.isBlank()) {
            return IosWindParseOutcome(
                isValid = true,
                hasCanonicalMps = false,
                canonicalMps = 0f,
                formattedDisplay = "",
            )
        }
        val canonical = MatchWindDraftState.parseCanonicalWindMps(rawText.trim(), unit)
        return IosWindParseOutcome(
            isValid = canonical != null,
            hasCanonicalMps = canonical != null,
            canonicalMps = canonical ?: 0f,
            formattedDisplay = canonical?.let { MatchWindDraftState.formatWindSpeed(it, unit) } ?: rawText,
        )
    }

    suspend fun exportSectorCode(sectorId: String): IosMatchExportOutcome {
        return try {
            val match = graph.sectorRepository.getSectorsWithStages().first()
                .firstOrNull { it.sector.id == sectorId }
                ?: return IosMatchExportOutcome.Failure("Match not found")
            val encoded = MatchExchangeManager.exportToCompressedBase64(match)
            IosMatchExportOutcome.Success(encoded)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Throwable) {
            IosMatchExportOutcome.Failure(t.message ?: "Export failed")
        }
    }

    suspend fun importSectorCode(encoded: String): IosMatchImportOutcome {
        return try {
            val trimmed = encoded.trim()
            if (!trimmed.startsWith(MatchExchangeManager.FORMAT_PREFIX)) {
                return IosMatchImportOutcome.Failure("Code must start with ${MatchExchangeManager.FORMAT_PREFIX}")
            }
            val imported = MatchExchangeManager.importFromCompressedBase64(trimmed)
            graph.sectorRepository.saveSector(imported.sector)
            for (stageWithCards in imported.stages) {
                graph.sectorRepository.saveStage(stageWithCards.stage)
                for (cardWithEntries in stageWithCards.cards) {
                    graph.sectorRepository.saveTargetCard(cardWithEntries.card)
                    graph.sectorRepository.saveTargetEntries(cardWithEntries.entries)
                }
            }
            IosMatchImportOutcome.Success(imported.sector.id, imported.sector.name)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Throwable) {
            IosMatchImportOutcome.Failure(t.message ?: "Invalid match code")
        }
    }
}

/** Swift-friendly Monte Carlo WEZ output exposing unpacked impact points (avoids FloatArray boxing). */
class IosWezOutcome(
    val totalRounds: Int,
    val hitsCount: Int,
    val hitProbabilityPercent: Float,
    val dangerSpaceMeters: Float,
    val primaryMissFactor: String,
    val elevationSpreadCm: Float,
    val windageSpreadCm: Float,
    val hitRatioText: String,
    val wilsonInterval: WilsonConfidenceInterval,
    val ellipse50: WezConfidenceEllipse,
    val ellipse90: WezConfidenceEllipse,
    val sensitivityAttribution: WezSensitivityAttribution,
    private val packedImpacts: FloatArray,
) {
    val impactCount: Int
        get() = packedImpacts.size / 2

    fun impactXCmAt(index: Int): Float =
        packedImpacts.getOrElse(index * 2) { 0f }

    fun impactYCmAt(index: Int): Float =
        packedImpacts.getOrElse(index * 2 + 1) { 0f }
}

/** Swift-friendly SKIE sealed outcome for trajectory truing root-finding. */
sealed interface IosTruingOutcome {
    data class Success(val result: TruingResult) : IosTruingOutcome
    data class Failure(val message: String) : IosTruingOutcome
}

/** Top-level Swift-friendly SKIE weather error kinds mapped from [DataError.Network]. */
enum class IosWeatherError {
    NO_INTERNET,
    TIMEOUT,
    SERVER_ERROR,
    UNKNOWN,
}

/** Swift-friendly SKIE sealed outcome for Open-Meteo atmospheric weather sync. */
sealed interface IosWeatherOutcome {
    data class Success(val atmosphere: AtmosphericConditions) : IosWeatherOutcome
    data class Failure(val error: IosWeatherError) : IosWeatherOutcome
}

/** Swift-friendly SKIE sealed outcome for Density Altitude inversion. */
sealed interface IosDensityAltitudeOutcome {
    data class Success(val atmosphere: AtmosphericConditions) : IosDensityAltitudeOutcome
    data class Rejected(val reason: DensityAltitudeRejection) : IosDensityAltitudeOutcome
}

/** Swift-friendly Sniper Mode facade delegating 3DOF RK4 solving, WEZ, truing, DA, sensors, BLE, and weather. */
class IosSniperBridge(private val graph: IosAppGraph) {
    fun reticleDefinitions(): List<ReticleDefinition> = graph.getReticleDefinitionsUseCase()

    fun observeDeviceSensors(): Flow<DeviceSensorSnapshot> = graph.deviceSensorRepository.observeSensors()

    fun observeBleConnectionState(): StateFlow<BleConnectionState> = graph.blePeripheralRepository.connectionState

    fun observeBleLiveData(): StateFlow<BlePeripheralData?> = graph.blePeripheralRepository.liveData

    fun startBleScan(): Flow<BleDeviceScanResult> = graph.blePeripheralRepository.startScan()

    fun stopBleScan() = graph.blePeripheralRepository.stopScan()

    fun connectBle(deviceAddress: String) = graph.blePeripheralRepository.connect(deviceAddress)

    fun disconnectBle() = graph.blePeripheralRepository.disconnect()

    suspend fun solveFiringSolution(
        distanceMeters: Float,
        lookAngleDegrees: Float,
        cantAngleDegrees: Float,
        azimuthHeadingDegrees: Float,
        targetSpeedMps: Float,
        windSpeedAverageMps: Float,
        windSpeedGustMps: Float,
        windDirectionClockHour: Float,
        stationPressureHpa: Float,
        temperatureCelsius: Float,
        relativeHumidityPercent: Float,
    ): SniperFiringSolution {
        val profile = graph.observeActiveProfileUseCase().firstOrNull()
        val zeroConditions = profile?.zeroParameters?.toZeroConditions() ?: ZeroConditions()
        val atmosphere = AtmosphericConditions(
            stationPressureHpa = stationPressureHpa,
            temperatureCelsius = temperatureCelsius,
            relativeHumidityPercent = relativeHumidityPercent,
        )
        val targetInput = SniperTargetInput(
            distanceMeters = distanceMeters.coerceAtLeast(10f),
            lookAngleDegrees = lookAngleDegrees,
            cantAngleDegrees = cantAngleDegrees,
            targetSpeedMps = targetSpeedMps,
            azimuthHeadingDegrees = azimuthHeadingDegrees,
        )
        val windBracket = WindBracket(
            speedAverageMps = windSpeedAverageMps.coerceAtLeast(0f),
            speedGustMps = windSpeedGustMps.coerceAtLeast(windSpeedAverageMps),
            directionClockHour = windDirectionClockHour,
            directionDegrees = ((windDirectionClockHour % 12f) / 12f) * 360f,
        )
        return graph.calculateSniperSolutionUseCase(
            profile = profile,
            zeroConditions = zeroConditions,
            currentAtmosphere = atmosphere,
            targetInput = targetInput,
            windBracket = windBracket,
        )
    }

    suspend fun runWezForScenario(
        distanceMeters: Float,
        lookAngleDegrees: Float,
        cantAngleDegrees: Float,
        azimuthHeadingDegrees: Float,
        targetSpeedMps: Float,
        windSpeedAverageMps: Float,
        windSpeedGustMps: Float,
        windDirectionClockHour: Float,
        stationPressureHpa: Float,
        temperatureCelsius: Float,
        relativeHumidityPercent: Float,
        silhouetteName: String,
        aspectAngleDegrees: Float,
        mvSdFps: Float,
        rangeErrorSdPercent: Float,
        windSpeedSdMps: Float,
        riflePrecisionMoa: Float,
        cantErrorSdDegrees: Float,
        ballisticCoefficientSdPercent: Float,
        aimingMethodIsDial: Boolean,
    ): IosWezOutcome {
        val nominal = solveFiringSolution(
            distanceMeters = distanceMeters,
            lookAngleDegrees = lookAngleDegrees,
            cantAngleDegrees = cantAngleDegrees,
            azimuthHeadingDegrees = azimuthHeadingDegrees,
            targetSpeedMps = targetSpeedMps,
            windSpeedAverageMps = windSpeedAverageMps,
            windSpeedGustMps = windSpeedGustMps,
            windDirectionClockHour = windDirectionClockHour,
            stationPressureHpa = stationPressureHpa,
            temperatureCelsius = temperatureCelsius,
            relativeHumidityPercent = relativeHumidityPercent,
        )
        val silhouette = WezTargetSilhouette.entries.firstOrNull { it.name == silhouetteName }
            ?: WezTargetSilhouette.IPSC_A_ZONE
        val dimensions = TargetDimensions.forSilhouette(silhouette).copy(aspectAngleDegrees = aspectAngleDegrees)
        val uncertainties = WezUncertainties(
            muzzleVelocitySdFps = mvSdFps,
            rangeErrorSdPercent = rangeErrorSdPercent,
            windSpeedSdMps = windSpeedSdMps,
            riflePrecisionMoa = riflePrecisionMoa,
            cantErrorSdDegrees = cantErrorSdDegrees,
            ballisticCoefficientSdPercent = ballisticCoefficientSdPercent,
            aimingMethod = if (aimingMethodIsDial) AimingMethod.TURRET_DIAL else AimingMethod.RETICLE_HOLD,
            targetAspectAngleDegrees = aspectAngleDegrees,
        )
        val result = graph.simulateWezHitProbabilityUseCase(
            nominalSolution = nominal,
            targetDistanceMeters = distanceMeters.coerceAtLeast(10f),
            targetDimensions = dimensions,
            uncertainties = uncertainties,
        )
        return IosWezOutcome(
            totalRounds = result.totalRounds,
            hitsCount = result.hitsCount,
            hitProbabilityPercent = result.hitProbabilityPercent,
            dangerSpaceMeters = result.dangerSpaceMeters,
            primaryMissFactor = result.primaryMissFactor,
            elevationSpreadCm = result.elevationSpreadCm,
            windageSpreadCm = result.windageSpreadCm,
            hitRatioText = result.hitRatioText,
            wilsonInterval = result.wilsonInterval,
            ellipse50 = result.ellipse50,
            ellipse90 = result.ellipse90,
            sensitivityAttribution = result.sensitivityAttribution,
            packedImpacts = result.impactCoordinatesPacked,
        )
    }

    suspend fun runTrajectoryTruing(
        targetDistanceMeters: Float,
        observedElevationMil: Float,
        isVelocityMode: Boolean,
        stationPressureHpa: Float,
        temperatureCelsius: Float,
        relativeHumidityPercent: Float,
    ): IosTruingOutcome {
        return try {
            val profile = graph.observeActiveProfileUseCase().firstOrNull() ?: defaultTruingProfile()
            val truingInput = TruingInput(
                profile = profile,
                targetDistanceMeters = targetDistanceMeters,
                observedElevationMil = observedElevationMil,
                turretIncrement = TurretIncrement.fromString(profile.turretIncrementName),
                atmosphere = AtmosphericConditions(
                    stationPressureHpa = stationPressureHpa,
                    temperatureCelsius = temperatureCelsius,
                    relativeHumidityPercent = relativeHumidityPercent,
                ),
                mode = if (isVelocityMode) TruingMode.MUZZLE_VELOCITY else TruingMode.BALLISTIC_COEFFICIENT,
            )
            val result = graph.validateTrajectoryTruingUseCase(truingInput)
            IosTruingOutcome.Success(result)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Throwable) {
            IosTruingOutcome.Failure(t.message ?: "Truing calculation failed")
        }
    }

    suspend fun fetchOnlineWeather(latitude: Double, longitude: Double): IosWeatherOutcome =
        when (val result = graph.fetchOnlineAtmosphericDataUseCase(latitude, longitude)) {
            is Result.Success -> IosWeatherOutcome.Success(result.data)
            is Result.Error -> IosWeatherOutcome.Failure(
                when (result.error) {
                    DataError.Network.NO_INTERNET -> IosWeatherError.NO_INTERNET
                    DataError.Network.TIMEOUT -> IosWeatherError.TIMEOUT
                    DataError.Network.SERVER_ERROR -> IosWeatherError.SERVER_ERROR
                    DataError.Network.UNKNOWN -> IosWeatherError.UNKNOWN
                },
            )
        }

    fun resolveDensityAltitudeInput(
        densityAltitudeMeters: Float,
        temperatureCelsius: Float,
        humidityPercent: Float,
    ): IosDensityAltitudeOutcome =
        when (val outcome = DensityAltitudeResolution.resolve(densityAltitudeMeters, temperatureCelsius, humidityPercent)) {
            is DensityAltitudeResolution.Success -> IosDensityAltitudeOutcome.Success(outcome.atmosphere)
            is DensityAltitudeResolution.Rejected -> IosDensityAltitudeOutcome.Rejected(outcome.reason)
        }

    private fun defaultTruingProfile(): ShootingProfile = ShootingProfile(
        id = "default_308_win",
        title = "Default .308 Win",
        distanceYards = 100f,
        caliberName = CaliberPreset.CAL_308_WIN.name,
        unitSymbol = "in",
        turretIncrementName = TurretIncrement.MIL_TENTH.name,
        rifleName = ".308 Win",
        bulletGrain = "175",
        velocityFps = "2600",
        gunTypeName = GunTypePreset.BOLT_ACTION.name,
        ballisticCoefficient = 0.496f,
    )
}

private class UnsupportedDocumentScannerEngine : DocumentScannerEngine {
    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float,
        applyMagicColor: Boolean,
    ): String {
        throw UnsupportedOperationException("iOS VisionKit document scanner pending Phase 4")
    }
}

private class UnsupportedShotTimerController : ShotTimerController {
    override val timerState: StateFlow<TimerState> = MutableStateFlow(TimerState.Idle)
    override val liveRmsFlow: Flow<Float> = emptyFlow()

    override fun startTimerStage(
        delayMs: Long,
        sensitivity: Float,
        lockoutMs: Int,
        parTimeMs: Long?,
        rangeEnvironment: RangeEnvironment,
        operatingMode: TimerOperatingMode,
        targetShots: Int?,
        drillPreset: DrillPreset,
        stageTimeLimitMs: Long?,
    ) = Unit

    override fun stopTimerStage() = Unit
    override fun resetTimerStage() = Unit
    override fun updateSensitivityThreshold(sensitivity: Float) = Unit
    override fun startSensitivityMonitoring(sensitivity: Float) = Unit
    override fun stopSensitivityMonitoring() = Unit
}
