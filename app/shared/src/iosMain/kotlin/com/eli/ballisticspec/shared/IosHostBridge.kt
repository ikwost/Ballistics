package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Bootstraps [IosAppGraph] with safe Phase 3 stub hardware ports prior to Phase 4 Apple adapters. */
object IosHostBootstrap {
    fun createDefaultGraph(): IosAppGraph = IosAppGraphFactory.create(
        blePeripheralRepository = UnsupportedBlePeripheralRepository(),
        deviceSensorRepository = UnsupportedDeviceSensorRepository(),
        documentScannerEngine = UnsupportedDocumentScannerEngine(),
        imageAcquisitionRepository = UnsupportedImageAcquisitionRepository(),
        imageFileRepository = UnsupportedImageFileRepository(),
        shotTimerController = UnsupportedShotTimerController(),
    )

    fun createGraphForPaths(
        databasePath: String,
        userSettingsPath: String,
    ): IosAppGraph = IosAppGraphFactory.createForPaths(
        databasePath = databasePath,
        userSettingsPath = userSettingsPath,
        blePeripheralRepository = UnsupportedBlePeripheralRepository(),
        deviceSensorRepository = UnsupportedDeviceSensorRepository(),
        documentScannerEngine = UnsupportedDocumentScannerEngine(),
        imageAcquisitionRepository = UnsupportedImageAcquisitionRepository(),
        imageFileRepository = UnsupportedImageFileRepository(),
        shotTimerController = UnsupportedShotTimerController(),
    )
}

/** Swift-friendly settings facade eliminating multi-argument data-class copy boilerplate across Objective-C. */
class IosSettingsBridge(private val graph: IosAppGraph) {
    fun observeUserSettings(): Flow<UserSettings> = graph.observeUserSettingsUseCase()

    suspend fun updateTheme(themeMode: ThemeMode, nightVisionColor: NightVisionColor) {
        graph.updateUserSettingsUseCase { current ->
            current.copy(
                themeMode = themeMode,
                nightVisionColor = nightVisionColor,
            )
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

    suspend fun resetUserSettings() {
        graph.resetUserSettingsUseCase()
    }

    fun sampleStringKeys(): List<StringKey> = listOf(
        StringKey.SettingsTitle,
        StringKey.SettingsLoadFailed,
        StringKey.SettingsSaveFailed,
    )
}

/** Swift-friendly trajectory helper evaluating default exterior ballistics without Kotlin default-arg shims. */
class IosTrajectoryBridge(private val graph: IosAppGraph) {
    suspend fun summarizeDefault(): BallisticTrajectoryResult? =
        when (val result = graph.calculateBallisticTrajectoryUseCase(BallisticTrajectoryParams())) {
            is Result.Success -> result.data
            is Result.Error -> null
        }
}

private class UnsupportedBlePeripheralRepository : BlePeripheralRepository {
    override val connectionState: StateFlow<BleConnectionState> =
        MutableStateFlow(BleConnectionState.DISCONNECTED)
    override val liveData: StateFlow<BlePeripheralData?> = MutableStateFlow(null)

    override fun startScan(): Flow<BleDeviceScanResult> = emptyFlow()
    override fun stopScan() = Unit
    override fun connect(deviceAddress: String) = Unit
    override fun disconnect() = Unit
}

private class UnsupportedDeviceSensorRepository : DeviceSensorRepository {
    override fun observeSensors(): Flow<DeviceSensorSnapshot> = emptyFlow()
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

private class UnsupportedImageAcquisitionRepository : ImageAcquisitionRepository {
    override suspend fun copyUriToCache(sourceUriString: String, prefix: String): String {
        throw UnsupportedOperationException("iOS image acquisition pending Phase 4")
    }

    override fun createCameraTempImage(): CameraTempImage? = null
}

private class UnsupportedImageFileRepository : ImageFileRepository {
    override suspend fun deleteTempImage(uriString: String?) = Unit

    override suspend fun copyUriToCache(
        sourceUriString: String,
        prefix: String,
    ): Result<String, DataError.LocalDatabase> = Result.Error(DataError.LocalDatabase.WRITE_FAILED)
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
