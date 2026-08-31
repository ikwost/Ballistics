package com.eli.testai.shottimer.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.model.DrillPreset
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotRecord
import com.eli.testai.core.model.ShotTimerSession
import com.eli.testai.core.model.StartDelayMode
import com.eli.testai.core.model.TimerOperatingMode
import com.eli.testai.core.model.TimerState
import com.eli.testai.core.ui.AppSnackbarManager
import com.eli.testai.core.ui.UiSnackbar
import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.shottimer.service.ShotTimerService
import com.eli.testai.shottimer.ui.state.ShotTimerConfigManager
import com.eli.testai.shottimer.ui.state.ShotTimerServiceCoordinator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

data class ShotTimerProfileState(
    val activeProfile: ShootingProfile? = null,
    val availableProfiles: ImmutableList<ShootingProfile> = persistentListOf()
)

sealed interface ShotTimerUiState {
    data class Ready(
        val timerState: TimerState,
        val activeProfile: ShootingProfile?,
        val displayRifleName: String?,
        val displayCaliberName: String?,
        val isCustomRifle: Boolean,
        val availableProfiles: ImmutableList<ShootingProfile> = persistentListOf(),
        val sensitivityThreshold: Float,
        val echoLockoutMs: Int,
        val delayMode: StartDelayMode,
        val parTimeMillis: Long?,
        val rangeEnvironment: RangeEnvironment,
        val operatingMode: TimerOperatingMode,
        val drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
        val liveRms: Float = 0.0f,
        val highVisHud: Boolean,
        val splits: ImmutableList<ShotRecord>,
        val metrics: CalculateShotSplitsUseCase.SplitMetrics
    ) : ShotTimerUiState
}

sealed interface ShotTimerUiAction {
    data object StartTimer : ShotTimerUiAction
    data object StopTimer : ShotTimerUiAction
    data object ResetTimer : ShotTimerUiAction
    data class SelectDelayMode(val mode: StartDelayMode) : ShotTimerUiAction
    data class SelectSensitivity(val threshold: Float) : ShotTimerUiAction
    data class SelectLockout(val lockoutMs: Int) : ShotTimerUiAction
    data class SelectParTime(val parTimeMs: Long?) : ShotTimerUiAction
    data class SelectRangeEnvironment(val env: RangeEnvironment) : ShotTimerUiAction
    data class SelectOperatingMode(val mode: TimerOperatingMode) : ShotTimerUiAction
    data class SelectDrillPreset(val preset: DrillPreset) : ShotTimerUiAction
    data class SelectProfile(val profile: ShootingProfile) : ShotTimerUiAction
    data class SelectGunTypePreset(val preset: GunTypePreset) : ShotTimerUiAction
    data class SetCustomRifle(val rifleName: String, val caliberName: String) : ShotTimerUiAction
    data object ClearRifleSelection : ShotTimerUiAction
    data object StartSensitivityTest : ShotTimerUiAction
    data object StopSensitivityTest : ShotTimerUiAction
    data class SaveSession(val title: String, val notes: String, val linkTargetAnalysisId: String?) : ShotTimerUiAction
}

class ShotTimerViewModel(
    private val saveSessionUseCase: SaveShotTimerSessionUseCase,
    private val calculateShotSplitsUseCase: CalculateShotSplitsUseCase,
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase,
    private val appSnackbarManager: AppSnackbarManager,
    savedStateHandle: SavedStateHandle,
    getShootingProfilesUseCase: GetShootingProfilesUseCase,
    observeActiveProfileUseCase: ObserveActiveProfileUseCase,
    observeUserSettingsUseCase: ObserveUserSettingsUseCase
) : ViewModel() {

    val configManager = ShotTimerConfigManager(savedStateHandle)
    val serviceCoordinator = ShotTimerServiceCoordinator()

    private val profilesFlow = combine(
        observeActiveProfileUseCase(),
        getShootingProfilesUseCase()
    ) { active, available ->
        ShotTimerProfileState(
            activeProfile = active,
            availableProfiles = available.toImmutableList()
        )
    }

    fun bindService(service: ShotTimerService) {
        serviceCoordinator.bindService(service, viewModelScope)
    }

    val liveRmsFlow: StateFlow<Float> = serviceCoordinator.liveRmsFlow

    private var cachedSplits: List<ShotRecord> = emptyList()
    private var cachedMetrics: CalculateShotSplitsUseCase.SplitMetrics = CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L)

    fun unbindService() {
        serviceCoordinator.unbindService()
    }

    val uiState: StateFlow<ShotTimerUiState> = combine(
        serviceCoordinator.serviceState,
        configManager.configFlow,
        profilesFlow,
        observeUserSettingsUseCase()
    ) { service, config, profiles, settings ->
        val isCustomRifle = config.customRifleName != null
        val displayRifleName = config.customRifleName ?: profiles.activeProfile?.title
        val displayCaliberName = config.customCaliberName ?: profiles.activeProfile?.caliberName

        val splits = when (val state = service.timerState) {
            is TimerState.Recording -> state.currentSplits
            is TimerState.Stopped -> state.splits
            else -> emptyList()
        }
        val metrics = if (splits == cachedSplits) {
            cachedMetrics
        } else {
            val calculated = calculateShotSplitsUseCase.calculate(splits)
            cachedSplits = splits
            cachedMetrics = calculated
            calculated
        }

        ShotTimerUiState.Ready(
            timerState = service.timerState,
            activeProfile = profiles.activeProfile,
            displayRifleName = displayRifleName,
            displayCaliberName = displayCaliberName,
            isCustomRifle = isCustomRifle,
            availableProfiles = profiles.availableProfiles,
            sensitivityThreshold = config.sensitivityThreshold,
            echoLockoutMs = config.echoLockoutMs,
            delayMode = config.delayMode,
            parTimeMillis = config.parTimeMillis,
            rangeEnvironment = config.rangeEnvironment,
            operatingMode = config.operatingMode,
            drillPreset = config.drillPreset,
            liveRms = 0.0f,
            highVisHud = settings.highVisRangeHudEnabled,
            splits = splits.toImmutableList(),
            metrics = metrics
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShotTimerUiState.Ready(
            timerState = TimerState.Idle,
            activeProfile = null,
            displayRifleName = null,
            displayCaliberName = null,
            isCustomRifle = false,
            availableProfiles = persistentListOf(),
            sensitivityThreshold = 0.80f,
            echoLockoutMs = 100,
            delayMode = StartDelayMode.RANDOM_1_3S,
            parTimeMillis = null,
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
            operatingMode = TimerOperatingMode.LIVE_FIRE,
            drillPreset = DrillPreset.FREE_PRACTICE,
            liveRms = 0.0f,
            highVisHud = false,
            splits = persistentListOf(),
            metrics = CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L)
        )
    )

    fun onAction(action: ShotTimerUiAction) {
        when (action) {
            ShotTimerUiAction.StartTimer -> {
                val currentConfig = configManager.config
                val delayMs = when (currentConfig.delayMode) {
                    StartDelayMode.RANDOM_1_3S -> Random.nextLong(1000, 3000)
                    StartDelayMode.FIXED_2S -> 2000L
                    StartDelayMode.FIXED_3S -> 3000L
                    StartDelayMode.INSTANT_0S -> 0L
                }
                serviceCoordinator.timerService?.startTimerStage(
                    delayMs = delayMs,
                    sensitivity = currentConfig.sensitivityThreshold,
                    lockoutMs = currentConfig.echoLockoutMs,
                    parTimeMs = currentConfig.parTimeMillis,
                    rangeEnvironment = currentConfig.rangeEnvironment,
                    operatingMode = currentConfig.operatingMode
                )
            }
            ShotTimerUiAction.StopTimer -> serviceCoordinator.timerService?.stopTimerStage()
            ShotTimerUiAction.ResetTimer -> {
                serviceCoordinator.resetTimerState()
            }
            is ShotTimerUiAction.SelectDelayMode -> configManager.setDelayMode(action.mode)
            is ShotTimerUiAction.SelectSensitivity -> {
                configManager.setSensitivity(action.threshold)
                serviceCoordinator.timerService?.startSensitivityMonitoring(action.threshold)
            }
            is ShotTimerUiAction.SelectLockout -> configManager.setLockout(action.lockoutMs)
            is ShotTimerUiAction.SelectParTime -> configManager.setParTime(action.parTimeMs)
            is ShotTimerUiAction.SelectRangeEnvironment -> configManager.setRangeEnvironment(action.env)
            is ShotTimerUiAction.SelectOperatingMode -> configManager.setOperatingMode(action.mode)
            is ShotTimerUiAction.SelectDrillPreset -> configManager.setDrillPreset(action.preset)
            ShotTimerUiAction.StartSensitivityTest -> serviceCoordinator.timerService?.startSensitivityMonitoring(configManager.config.sensitivityThreshold)
            ShotTimerUiAction.StopSensitivityTest -> serviceCoordinator.timerService?.stopSensitivityMonitoring()
            is ShotTimerUiAction.SelectGunTypePreset -> configManager.setGunTypePreset(action.preset)
            is ShotTimerUiAction.SetCustomRifle -> configManager.setCustomRifle(action.rifleName, action.caliberName)
            ShotTimerUiAction.ClearRifleSelection -> configManager.clearRifleSelection()
            is ShotTimerUiAction.SelectProfile -> {
                configManager.clearRifleSelection()
                viewModelScope.launch {
                    selectActiveProfileUseCase(action.profile)
                }
            }
            is ShotTimerUiAction.SaveSession -> {
                val currentState = uiState.value as? ShotTimerUiState.Ready ?: return
                val session = ShotTimerSession(
                    id = UUID.randomUUID().toString(),
                    title = action.title.ifBlank { "${currentState.drillPreset.displayName} ${SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()).format(Date())}" },
                    timestampEpochMillis = System.currentTimeMillis(),
                    totalTimeMillis = currentState.metrics.totalTimeMs,
                    shotCount = currentState.splits.size,
                    firstShotMillis = currentState.metrics.firstShotMs,
                    averageSplitMillis = currentState.metrics.avgSplitMs,
                    bestSplitMillis = currentState.metrics.bestSplitMs,
                    worstSplitMillis = currentState.metrics.worstSplitMs,
                    parTimeMillis = currentState.parTimeMillis,
                    sensitivityThreshold = currentState.sensitivityThreshold,
                    echoLockoutMs = currentState.echoLockoutMs,
                    rangeEnvironment = currentState.rangeEnvironment,
                    operatingMode = currentState.operatingMode,
                    fkProfileId = if (currentState.isCustomRifle) null else currentState.activeProfile?.id,
                    profileName = currentState.displayRifleName,
                    fkTargetAnalysisId = action.linkTargetAnalysisId,
                    notes = action.notes,
                    shots = currentState.splits
                )
                viewModelScope.launch {
                    when (saveSessionUseCase(session)) {
                        is Result.Success -> {
                            appSnackbarManager.showMessage(UiSnackbar.Success("Drill session saved successfully"))
                            onAction(ShotTimerUiAction.ResetTimer)
                        }
                        is Result.Error -> {
                            appSnackbarManager.showMessage(UiSnackbar.Error("Failed to save drill session"))
                        }
                    }
                }
            }
        }
    }

    fun generateFormattedShareText(state: ShotTimerUiState.Ready): String {
        val sb = StringBuilder()
        sb.appendLine("🎯 BallisticSpec Shot Timer Report")
        sb.appendLine("Drill: ${state.drillPreset.displayName}")
        if (state.displayRifleName != null) {
            val caliber = state.displayCaliberName?.let { " ($it)" } ?: ""
            sb.appendLine("Firearm: ${state.displayRifleName}$caliber")
        }
        val totalSec = String.format(Locale.US, "%.2fs", state.metrics.totalTimeMs / 1000.0)
        sb.appendLine("Total Time: $totalSec | Shots: ${state.splits.size}")
        if (state.metrics.firstShotMs > 0) {
            val drawSec = String.format(Locale.US, "%.2fs", state.metrics.firstShotMs / 1000.0)
            sb.appendLine("Draw (1st Shot): $drawSec")
        }
        if (state.metrics.bestSplitMs > 0) {
            val bestSec = String.format(Locale.US, "%.2fs", state.metrics.bestSplitMs / 1000.0)
            val avgSec = String.format(Locale.US, "%.2fs", state.metrics.avgSplitMs / 1000.0)
            sb.appendLine("Best Split: $bestSec | Avg Split: $avgSec")
        }
        if (state.parTimeMillis != null) {
            val parSec = String.format(Locale.US, "%.2fs", state.parTimeMillis / 1000.0)
            sb.appendLine("Par Time: $parSec")
        }
        sb.appendLine("\nSplits Breakdown:")
        state.splits.forEach { shot ->
            val splitSec = if (shot.shotNumber == 1) {
                String.format(Locale.US, "%.2fs (1st)", shot.splitTimeMillis / 1000.0)
            } else {
                String.format(Locale.US, "+%.2fs", shot.splitTimeMillis / 1000.0)
            }
            val totalTime = String.format(Locale.US, "%.2fs", shot.absoluteTimeMillis / 1000.0)
            val lateTag = if (shot.isLate) " [LATE]" else ""
            sb.appendLine("Shot #${shot.shotNumber}: $splitSec -> Total: $totalTime$lateTag")
        }
        return sb.toString()
    }
}
