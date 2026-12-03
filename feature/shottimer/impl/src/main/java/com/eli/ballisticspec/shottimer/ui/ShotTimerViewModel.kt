package com.eli.ballisticspec.shottimer.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import com.eli.ballisticspec.shottimer.ui.state.DrillTimingMode
import com.eli.ballisticspec.shottimer.ui.state.ShotTimerConfigManager
import com.eli.ballisticspec.shottimer.ui.state.ShotTimerServiceCoordinator
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineStart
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
        val highVisHud: Boolean,
        val splits: ImmutableList<ShotRecord>,
        val metrics: CalculateShotSplitsUseCase.SplitMetrics,
        val bulletWeightUnit: BulletWeightUnit = BulletWeightUnit.GRAINS,
        val stageTimeLimitMillis: Long? = null,
        val timingMode: DrillTimingMode = DrillTimingMode.PRESET_DEFAULT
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
    data class SelectStageTimeLimit(val limitMs: Long?) : ShotTimerUiAction
    data class SelectDrillTiming(
        val mode: DrillTimingMode,
        val parTimeMs: Long?,
        val stageTimeLimitMs: Long?
    ) : ShotTimerUiAction
    data class SelectRangeEnvironment(val env: RangeEnvironment) : ShotTimerUiAction
    data class SelectOperatingMode(val mode: TimerOperatingMode) : ShotTimerUiAction
    data class SelectDrillPreset(val preset: DrillPreset) : ShotTimerUiAction
    data class SelectProfile(val profile: ShootingProfile) : ShotTimerUiAction
    data class SelectGunTypePreset(val preset: GunTypePreset) : ShotTimerUiAction
    data class SetCustomRifle(val rifleName: String, val caliberName: String) : ShotTimerUiAction
    data object ClearRifleSelection : ShotTimerUiAction
    data object StartSensitivityTest : ShotTimerUiAction
    data object StopSensitivityTest : ShotTimerUiAction
    data class SaveSession(
        val title: String,
        val notes: String,
        val linkTargetAnalysisId: String?,
        val defaultTitle: String? = null
    ) : ShotTimerUiAction
}

/**
 * Presentation Orchestrator ViewModel for the Shot Timer acoustic analysis screen.
 * Follows 2-Tier StateHolders architecture, combining Tier 1 coordinators ([ShotTimerConfigManager],
 * [ShotTimerServiceCoordinator], splits-metrics pipeline) with [ShotTimerUseCases].
 */
@AssistedInject
class ShotTimerViewModel(
    private val useCases: ShotTimerUseCases,
    private val appSnackbarManager: AppSnackbarManager,
    @Assisted savedStateHandle: SavedStateHandle
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(ShotTimerViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): ShotTimerViewModel =
            create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): ShotTimerViewModel
    }

    val configManager = ShotTimerConfigManager(savedStateHandle)
    val serviceCoordinator = ShotTimerServiceCoordinator()
    private val draftOwnership = useCases.observeLatestDraft.ownership

    private val profilesFlow = combine(
        useCases.observeActiveProfile().distinctUntilChanged(),
        useCases.getShootingProfiles().map { it.toImmutableList() }.distinctUntilChanged()
    ) { active, available ->
        ShotTimerProfileState(
            activeProfile = active,
            availableProfiles = available
        )
    }.distinctUntilChanged()

    /**
     * Pure 2-Tier reactive stream isolating shot split calculations from 25Hz live timer ticks.
     */
    private val splitsMetricsFlow = serviceCoordinator.splitsFlow
        .distinctUntilChanged()
        .map { splits ->
            splits.toImmutableList() to useCases.calculateShotSplits.calculate(splits)
        }

    fun bindController(controller: ShotTimerController) {
        serviceCoordinator.bindController(controller, viewModelScope)
    }

    fun unbindController() {
        serviceCoordinator.unbindController()
    }

    val liveRmsFlow: StateFlow<Float> = serviceCoordinator.liveRmsFlow

    val elapsedMillisFlow: StateFlow<Long> = serviceCoordinator.serviceState
        .map { service ->
            when (val state = service.timerState) {
                is TimerState.Recording -> state.elapsedMillis
                is TimerState.Stopped -> state.totalTimeMillis
                else -> 0L
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    /**
     * Normalizes 25Hz [TimerState.Recording.elapsedMillis] so full-screen [uiState] only recomposes
     * on structural state, shot-count, or split changes while [ShotTimerLiveDisplay] collects [elapsedMillisFlow].
     */
    private val structuralServiceStateFlow = serviceCoordinator.serviceState
        .map { bridge ->
            val normalized = when (val state = bridge.timerState) {
                is TimerState.Recording -> state.copy(elapsedMillis = 0L)
                else -> state
            }
            bridge.copy(timerState = normalized)
        }
        .distinctUntilChanged()

    private val settingsProfilesFlow = combine(
        profilesFlow,
        useCases.observeUserSettings().distinctUntilChanged()
    ) { profiles, settings ->
        profiles to settings
    }.distinctUntilChanged()

    val uiState: StateFlow<ShotTimerUiState> = combine(
        structuralServiceStateFlow,
        splitsMetricsFlow,
        configManager.configFlow,
        settingsProfilesFlow
    ) { service, splitsMetrics, config, settingsProfiles ->
        val splits = splitsMetrics.first
        val metrics = splitsMetrics.second
        val profiles = settingsProfiles.first
        val settings = settingsProfiles.second

        val isCustomRifle = config.customRifleName != null
        val displayRifleName = config.customRifleName ?: profiles.activeProfile?.title
        val displayCaliberName = config.customCaliberName ?: profiles.activeProfile?.caliberName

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
            highVisHud = settings.highVisRangeHudEnabled,
            bulletWeightUnit = settings.bulletWeightUnit,
            splits = splits,
            metrics = metrics,
            stageTimeLimitMillis = config.stageTimeLimitMillis,
            timingMode = config.timingMode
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
            highVisHud = false,
            splits = persistentListOf(),
            metrics = CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L),
            stageTimeLimitMillis = null,
            timingMode = DrillTimingMode.PRESET_DEFAULT
        )
    )

    init {
        viewModelScope.launch {
            useCases.observeLatestDraft().collect { draft ->
                if (draft != null && draft.shots.isNotEmpty()) {
                    draftOwnership.restoreIfAllowed(draft) {
                        if (serviceCoordinator.serviceState.value.timerState is TimerState.Idle) {
                            val restoredPar = draft.parTimeMillis?.takeIf { it > 0L }
                            val restoredLimit = draft.stageTimeLimitMillis?.takeIf { it > 0L }
                            val resolvedTimingMode = if (restoredPar == draft.drillPreset.defaultParMs &&
                                restoredLimit == draft.drillPreset.defaultStageTimeLimitMs
                            ) {
                                DrillTimingMode.PRESET_DEFAULT
                            } else {
                                DrillTimingMode.CUSTOM
                            }
                            configManager.setDrillPreset(draft.drillPreset)
                            configManager.setSensitivity(draft.sensitivityThreshold)
                            configManager.setLockout(draft.echoLockoutMs)
                            configManager.setDrillTiming(resolvedTimingMode, restoredPar, restoredLimit)
                            configManager.setRangeEnvironment(draft.rangeEnvironment)
                            configManager.setOperatingMode(draft.operatingMode)

                            val par = configManager.config.parTimeMillis
                            val isParExceeded = par != null && draft.totalTimeMillis > par
                            val restoredState = TimerState.Stopped(
                                totalTimeMillis = draft.totalTimeMillis,
                                shotCount = draft.shots.size,
                                splits = draft.shots,
                                isParExceeded = isParExceeded,
                                parTimeMillis = par,
                                stageTimeLimitMillis = configManager.config.stageTimeLimitMillis,
                                drillPreset = draft.drillPreset,
                                operatingMode = draft.operatingMode,
                                rangeEnvironment = draft.rangeEnvironment,
                                sensitivityThreshold = draft.sensitivityThreshold,
                                echoLockoutMs = draft.echoLockoutMs
                            )
                            serviceCoordinator.restoreTimerState(restoredState)
                        }
                    }
                }
            }
        }
    }

    fun onAction(action: ShotTimerUiAction) {
        when (action) {
            ShotTimerUiAction.StartTimer -> {
                val currentConfig = configManager.config
                val delayMs = when (currentConfig.delayMode) {
                    StartDelayMode.RANDOM_1_3S -> Random.nextLong(1000, 3001)
                    StartDelayMode.RANDOM_1_4S -> Random.nextLong(1000, 4001)
                    StartDelayMode.FIXED_2S -> 2000L
                    StartDelayMode.FIXED_3S -> 3000L
                    StartDelayMode.INSTANT_0S -> 0L
                }
                serviceCoordinator.startTimerStage(
                    delayMs = delayMs,
                    sensitivity = currentConfig.sensitivityThreshold,
                    lockoutMs = currentConfig.echoLockoutMs,
                    parTimeMs = currentConfig.parTimeMillis,
                    rangeEnvironment = currentConfig.rangeEnvironment,
                    operatingMode = currentConfig.operatingMode,
                    targetShots = currentConfig.drillPreset.targetShots,
                    drillPreset = currentConfig.drillPreset,
                    stageTimeLimitMs = currentConfig.stageTimeLimitMillis
                )
            }
            ShotTimerUiAction.StopTimer -> serviceCoordinator.stopTimerStage()
            ShotTimerUiAction.ResetTimer -> {
                draftOwnership.invalidate()
                serviceCoordinator.resetTimerState()
                viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    useCases.clearDraft()
                }
            }
            is ShotTimerUiAction.SelectDelayMode -> configManager.setDelayMode(action.mode)
            is ShotTimerUiAction.SelectSensitivity -> {
                if (action.threshold.isFinite()) {
                    configManager.setSensitivity(action.threshold)
                    serviceCoordinator.updateSensitivityThreshold(configManager.config.sensitivityThreshold)
                }
            }
            is ShotTimerUiAction.SelectLockout -> configManager.setLockout(action.lockoutMs)
            is ShotTimerUiAction.SelectParTime -> configManager.setParTime(action.parTimeMs)
            is ShotTimerUiAction.SelectStageTimeLimit -> configManager.setStageTimeLimit(action.limitMs)
            is ShotTimerUiAction.SelectDrillTiming -> configManager.setDrillTiming(
                mode = action.mode,
                parTimeMs = action.parTimeMs,
                stageTimeLimitMs = action.stageTimeLimitMs
            )
            is ShotTimerUiAction.SelectRangeEnvironment -> configManager.setRangeEnvironment(action.env)
            is ShotTimerUiAction.SelectOperatingMode -> configManager.setOperatingMode(action.mode)
            is ShotTimerUiAction.SelectDrillPreset -> configManager.setDrillPreset(action.preset)
            ShotTimerUiAction.StartSensitivityTest -> serviceCoordinator.startSensitivityMonitoring(configManager.config.sensitivityThreshold)
            ShotTimerUiAction.StopSensitivityTest -> serviceCoordinator.stopSensitivityMonitoring()
            is ShotTimerUiAction.SelectGunTypePreset -> configManager.setGunTypePreset(action.preset)
            is ShotTimerUiAction.SetCustomRifle -> configManager.setCustomRifle(action.rifleName, action.caliberName)
            ShotTimerUiAction.ClearRifleSelection -> configManager.clearRifleSelection()
            is ShotTimerUiAction.SelectProfile -> {
                viewModelScope.launch {
                    try {
                        when (useCases.selectActiveProfile(action.profile)) {
                            is Result.Success -> configManager.clearRifleSelection()
                            is Result.Error -> appSnackbarManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
                        }
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        appSnackbarManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
                    }
                }
            }
            is ShotTimerUiAction.SaveSession -> {
                val currentState = uiState.value as? ShotTimerUiState.Ready ?: return
                val owner = draftOwnership.currentOwner()
                val controllerState = serviceCoordinator.timerController?.timerState?.value
                val timerState = controllerState?.takeIf {
                    it is TimerState.Recording || it is TimerState.Stopped
                } ?: serviceCoordinator.serviceState.value.timerState
                val stateShots = when (timerState) {
                    is TimerState.Recording -> timerState.currentSplits
                    is TimerState.Stopped -> timerState.splits
                    else -> emptyList()
                }.toList()
                val shots = stateShots.ifEmpty { currentState.splits.toList() }
                if (shots.isEmpty() && timerState !is TimerState.Stopped && timerState !is TimerState.Recording) {
                    if (currentState.splits.isNotEmpty()) return
                }
                val stoppedSnapshot = timerState as? TimerState.Stopped
                val resolvedDrillPreset = stoppedSnapshot?.drillPreset ?: currentState.drillPreset
                val resolvedPar = if (stoppedSnapshot != null) stoppedSnapshot.parTimeMillis else currentState.parTimeMillis
                val resolvedLimit = if (stoppedSnapshot != null) stoppedSnapshot.stageTimeLimitMillis else currentState.stageTimeLimitMillis
                val resolvedSensitivity = stoppedSnapshot?.sensitivityThreshold ?: currentState.sensitivityThreshold
                val resolvedLockout = stoppedSnapshot?.echoLockoutMs ?: currentState.echoLockoutMs
                val resolvedEnv = stoppedSnapshot?.rangeEnvironment ?: currentState.rangeEnvironment
                val resolvedMode = stoppedSnapshot?.operatingMode ?: currentState.operatingMode

                val metrics = useCases.calculateShotSplits.calculate(shots)
                val session = ShotTimerSession(
                    id = shots.firstOrNull()?.sessionId ?: UUID.randomUUID().toString(),
                    title = action.title.ifBlank {
                        action.defaultTitle
                            ?: "${resolvedDrillPreset.displayName} ${SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()).format(Date())}"
                    },
                    timestampEpochMillis = System.currentTimeMillis(),
                    totalTimeMillis = metrics.totalTimeMs,
                    shotCount = shots.size,
                    firstShotMillis = metrics.firstShotMs,
                    averageSplitMillis = metrics.avgSplitMs,
                    bestSplitMillis = metrics.bestSplitMs,
                    worstSplitMillis = metrics.worstSplitMs,
                    parTimeMillis = resolvedPar,
                    sensitivityThreshold = resolvedSensitivity,
                    echoLockoutMs = resolvedLockout,
                    rangeEnvironment = resolvedEnv,
                    operatingMode = resolvedMode,
                    drillPreset = resolvedDrillPreset,
                    fkProfileId = if (currentState.isCustomRifle) null else currentState.activeProfile?.id,
                    profileName = currentState.displayRifleName,
                    fkTargetAnalysisId = action.linkTargetAnalysisId,
                    notes = action.notes,
                    shots = shots,
                    stageTimeLimitMillis = resolvedLimit
                )
                viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    when (useCases.saveSession(session)) {
                        is Result.Success -> {
                            appSnackbarManager.showMessage(AppSnackbar.ShotTimer.SessionSaved)
                            if (useCases.clearDraft.clearIfOwned(owner) is Result.Success) {
                                draftOwnership.ifCurrent(owner) { serviceCoordinator.resetTimerState() }
                            }
                        }
                        is Result.Error -> {
                            appSnackbarManager.showMessage(AppSnackbar.ShotTimer.SessionSaveFailed)
                        }
                    }
                }
            }
        }
    }

    fun generateFormattedShareText(
        state: ShotTimerUiState.Ready,
        localizedDrillName: String = state.drillPreset.displayName
    ): String {
        return useCases.formatShotTimerReport(
            drillName = localizedDrillName,
            displayRifleName = state.displayRifleName,
            displayCaliberName = state.displayCaliberName,
            totalTimeMs = state.metrics.totalTimeMs,
            shotCount = state.splits.size,
            firstShotMs = state.metrics.firstShotMs,
            bestSplitMs = state.metrics.bestSplitMs,
            avgSplitMs = state.metrics.avgSplitMs,
            parTimeMillis = state.parTimeMillis,
            splits = state.splits,
            stageTimeLimitMillis = state.stageTimeLimitMillis
        )
    }
}
