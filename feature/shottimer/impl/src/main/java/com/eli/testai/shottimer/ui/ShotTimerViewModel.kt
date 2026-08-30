package com.eli.testai.shottimer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotRecord
import com.eli.testai.core.model.ShotTimerSession
import com.eli.testai.core.model.StartDelayMode
import com.eli.testai.core.model.TimerOperatingMode
import com.eli.testai.core.model.TimerState
import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.shottimer.service.ShotTimerService
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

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
    data class SelectProfile(val profile: ShootingProfile) : ShotTimerUiAction
    data class SelectGunTypePreset(val preset: GunTypePreset) : ShotTimerUiAction
    data class SetCustomRifle(val rifleName: String, val caliberName: String) : ShotTimerUiAction
    data object ClearRifleSelection : ShotTimerUiAction
    data class SaveSession(val title: String, val notes: String, val linkTargetAnalysisId: String?) : ShotTimerUiAction
}

class ShotTimerViewModel(
    private val saveSessionUseCase: SaveShotTimerSessionUseCase,
    private val calculateShotSplitsUseCase: CalculateShotSplitsUseCase,
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase,
    getShootingProfilesUseCase: GetShootingProfilesUseCase,
    observeActiveProfileUseCase: ObserveActiveProfileUseCase,
    observeUserSettingsUseCase: ObserveUserSettingsUseCase
) : ViewModel() {

    private var timerService: ShotTimerService? = null
    private val serviceTimerState = MutableStateFlow<TimerState>(TimerState.Idle)

    private val delayModeFlow = MutableStateFlow(StartDelayMode.RANDOM_1_3S)
    private val sensitivityFlow = MutableStateFlow(0.80f)
    private val lockoutFlow = MutableStateFlow(100)
    private val parTimeFlow = MutableStateFlow<Long?>(null)
    private val rangeEnvFlow = MutableStateFlow(RangeEnvironment.OUTDOOR_FAST)
    private val opModeFlow = MutableStateFlow(TimerOperatingMode.LIVE_FIRE)
    private val customRifleNameFlow = MutableStateFlow<String?>(null)
    private val customCaliberNameFlow = MutableStateFlow<String?>(null)

    fun bindService(service: ShotTimerService) {
        timerService = service
        viewModelScope.launch {
            service.timerState.collect { state ->
                serviceTimerState.value = state
            }
        }
    }

    fun unbindService() {
        timerService = null
    }

    val uiState: StateFlow<ShotTimerUiState> = combine(
        serviceTimerState,
        observeActiveProfileUseCase(),
        getShootingProfilesUseCase(),
        observeUserSettingsUseCase(),
        delayModeFlow,
        sensitivityFlow,
        lockoutFlow,
        parTimeFlow,
        rangeEnvFlow,
        opModeFlow,
        customRifleNameFlow,
        customCaliberNameFlow
    ) { params ->
        val timerState = params[0] as TimerState
        val activeProfile = params[1] as? ShootingProfile
        @Suppress("UNCHECKED_CAST")
        val availableProfiles = (params[2] as? List<ShootingProfile>)?.toImmutableList() ?: persistentListOf()
        val settings = params[3] as com.eli.testai.core.model.UserSettings
        val delayMode = params[4] as StartDelayMode
        val sensitivity = params[5] as Float
        val lockoutMs = params[6] as Int
        val parTime = params[7] as? Long
        val rangeEnv = params[8] as RangeEnvironment
        val opMode = params[9] as TimerOperatingMode
        val customRifleName = params[10] as? String
        val customCaliberName = params[11] as? String

        val isCustomRifle = customRifleName != null
        val displayRifleName = customRifleName ?: activeProfile?.title
        val displayCaliberName = customCaliberName ?: activeProfile?.caliberName

        val splits = when (timerState) {
            is TimerState.Recording -> timerState.currentSplits
            is TimerState.Stopped -> timerState.splits
            else -> emptyList()
        }
        val metrics = calculateShotSplitsUseCase.calculate(splits)

        ShotTimerUiState.Ready(
            timerState = timerState,
            activeProfile = activeProfile,
            displayRifleName = displayRifleName,
            displayCaliberName = displayCaliberName,
            isCustomRifle = isCustomRifle,
            availableProfiles = availableProfiles,
            sensitivityThreshold = sensitivity,
            echoLockoutMs = lockoutMs,
            delayMode = delayMode,
            parTimeMillis = parTime,
            rangeEnvironment = rangeEnv,
            operatingMode = opMode,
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
            highVisHud = false,
            splits = emptyList<ShotRecord>().toImmutableList(),
            metrics = CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L)
        )
    )

    fun onAction(action: ShotTimerUiAction) {
        when (action) {
            ShotTimerUiAction.StartTimer -> {
                val delayMs = when (delayModeFlow.value) {
                    StartDelayMode.RANDOM_1_3S -> Random.nextLong(1000, 3000)
                    StartDelayMode.FIXED_2S -> 2000L
                    StartDelayMode.FIXED_3S -> 3000L
                    StartDelayMode.INSTANT_0S -> 0L
                }
                timerService?.startTimerStage(
                    delayMs = delayMs,
                    sensitivity = sensitivityFlow.value,
                    lockoutMs = lockoutFlow.value,
                    parTimeMs = parTimeFlow.value,
                    rangeEnvironment = rangeEnvFlow.value,
                    operatingMode = opModeFlow.value
                )
            }
            ShotTimerUiAction.StopTimer -> timerService?.stopTimerStage()
            ShotTimerUiAction.ResetTimer -> {
                timerService?.stopTimerStage()
                serviceTimerState.value = TimerState.Idle
            }
            is ShotTimerUiAction.SelectDelayMode -> delayModeFlow.value = action.mode
            is ShotTimerUiAction.SelectSensitivity -> sensitivityFlow.value = action.threshold
            is ShotTimerUiAction.SelectLockout -> lockoutFlow.value = action.lockoutMs
            is ShotTimerUiAction.SelectParTime -> parTimeFlow.value = action.parTimeMs
            is ShotTimerUiAction.SelectRangeEnvironment -> rangeEnvFlow.value = action.env
            is ShotTimerUiAction.SelectOperatingMode -> opModeFlow.value = action.mode
            is ShotTimerUiAction.SelectGunTypePreset -> {
                val presetName = when (action.preset) {
                    GunTypePreset.AR15 -> "AR-15 / M4"
                    GunTypePreset.AR10 -> "AR-10 / SR-25"
                    GunTypePreset.BOLT_ACTION -> "Bolt-Action Precision"
                    GunTypePreset.AK47 -> "AK-47 / AKM"
                    GunTypePreset.HANDGUN -> "Handgun / Pistol"
                    GunTypePreset.HANDGUN_RMR -> "Handgun + RDS"
                    GunTypePreset.PCC -> "Pistol Caliber Carbine"
                    GunTypePreset.RIMFIRE -> "Rimfire .22 LR"
                    GunTypePreset.SHOTGUN_SLUG -> "Shotgun"
                }
                customRifleNameFlow.value = presetName
                customCaliberNameFlow.value = action.preset.defaultCaliber.name.replace("CAL_", "").replace("_", " ")
            }
            is ShotTimerUiAction.SetCustomRifle -> {
                customRifleNameFlow.value = action.rifleName.trim().ifBlank { "Custom Firearm" }
                customCaliberNameFlow.value = action.caliberName.trim().ifBlank { null }
            }
            ShotTimerUiAction.ClearRifleSelection -> {
                customRifleNameFlow.value = null
                customCaliberNameFlow.value = null
            }
            is ShotTimerUiAction.SelectProfile -> {
                customRifleNameFlow.value = null
                customCaliberNameFlow.value = null
                viewModelScope.launch {
                    selectActiveProfileUseCase(action.profile)
                }
            }
            is ShotTimerUiAction.SaveSession -> {
                val currentState = uiState.value as? ShotTimerUiState.Ready ?: return
                val session = ShotTimerSession(
                    title = action.title.ifBlank { "Shot Drill ${java.text.SimpleDateFormat("MMM dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}" },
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
                    saveSessionUseCase(session)
                    onAction(ShotTimerUiAction.ResetTimer)
                }
            }
        }
    }
}

