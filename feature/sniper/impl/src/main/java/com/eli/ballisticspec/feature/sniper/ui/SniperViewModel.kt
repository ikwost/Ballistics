package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.dragModel
import com.eli.ballisticspec.core.model.zeroParameters
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.velocityUnit
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

internal interface MovingTargetClock {
    fun wallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}

private object AndroidMovingTargetClock : MovingTargetClock {
    override fun wallTimeMillis() = System.currentTimeMillis()
    override fun elapsedRealtimeMillis() = android.os.SystemClock.elapsedRealtime()
}

/**
 * MVI ViewModel governing Sniper Mode tactical HUD, reticle rendering, and ballistic calculations.
 */
class SniperViewModel(
    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase,
    private val calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase,
    private val getReticleDefinitionsUseCase: GetReticleDefinitionsUseCase,
    private val deviceSensorRepository: DeviceSensorRepository,
    private val fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val simulateWezHitProbabilityUseCase: com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase = com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase(defaultDispatcher),
    val validateTrajectoryTruingUseCase: com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase = com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase(defaultDispatcher),
    private val userSettingsRepository: UserSettingsRepository? = null,
    private val targetRepository: com.eli.ballisticspec.domain.repository.TargetRepository? = null,
    private val blePeripheralRepository: BlePeripheralRepository? = null,
    private val stageCountdownClock: StageCountdownClock = AndroidStageCountdownClock,
    private val appSnackbarManager: AppSnackbarManager = AppSnackbarManager()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SniperUiState())
    val uiState: StateFlow<SniperUiState> = _uiState.asStateFlow()
    private val densityAltitudeCoordinator = DensityAltitudeCoordinator(_uiState)
    private val truingProfileSave = TruingProfileSaveCoordinator(
        viewModelScope, targetRepository, appSnackbarManager
    ) { _uiState.value.activeProfile }

    private var calculationJob: Job? = null
    @Volatile private var calculationGeneration = 0L
    private var wezJob: Job? = null
    @Volatile private var wezGeneration = 0L
    @Volatile private var globalWindBracket = com.eli.ballisticspec.core.model.WindBracket()
    private val stageCountdown = StageCountdownController(viewModelScope, stageCountdownClock) { seconds, running ->
        _uiState.update { it.copy(stageTimerSecondsRemaining = seconds, isStageTimerRunning = running) }
    }
    private val stopwatchLock = Any()
    @Volatile private var stopwatchGeneration = 0L
    @Volatile private var stopwatchElapsedMillis = 0L
    private var stopwatchPausedMillis = 0L
    private var stopwatchAnchorMillis = 0L

    init {
        // Load vector reticles
        val reticles = getReticleDefinitionsUseCase()
        _uiState.update {
            it.copy(
                reticleDefinitions = reticles,
                selectedReticle = reticles.firstOrNull()
            )
        }

        // Observe independent display preferences without changing canonical inputs
        if (userSettingsRepository != null) {
            viewModelScope.launch {
                userSettingsRepository.userSettings.collect { settings ->
                    _uiState.update {
                        it.copy(
                            isMetric = settings.unitPreferences.isMetricDistance,
                            energyUnit = settings.unitPreferences.energyUnit,
                            windSpeedUnit = settings.unitPreferences.windSpeedUnit,
                            temperatureUnit = settings.unitPreferences.temperatureUnit,
                            pressureUnit = settings.unitPreferences.pressureUnit,
                            altitudeUnit = settings.unitPreferences.altitudeUnit
                        )
                    }
                }
            }
        }

        // Observe active rifle/ammo profile
        viewModelScope.launch {
            observeActiveProfileUseCase().collect { profile ->
                truingProfileSave.invalidate()
                updateStopwatchInputs { current ->
                    val zeroDistMeters = if (profile != null) {
                        profile.zeroParameters.zeroDistanceMeters
                    } else 91.44f

                    val zeroConditions = ZeroConditions(
                        zeroDistanceMeters = zeroDistMeters,
                        temperatureCelsius = profile?.zeroTemperatureCelsius ?: 15.0f,
                        stationPressureHpa = profile?.zeroPressureHpa ?: 1013.25f
                    )

                    val activeReticle = reticles.find { it.id == profile?.defaultReticleId }
                        ?: current.selectedReticle ?: reticles.firstOrNull()

                    current.copy(
                        activeProfile = profile,
                        zeroConditions = zeroConditions,
                        selectedReticle = activeReticle
                    )
                }
                recalculateSolution()
            }
        }

        // Observe hardware sensors with dead-band hysteresis filtering
        var lastPressure = 0f
        var lastPitch = 0f
        var lastRoll = 0f
        var lastAzimuth = 0f

        viewModelScope.launch {
            deviceSensorRepository.observeSensors().collect { sensorSnapshot ->
                if (!_uiState.value.isSensorLocked) {
                    val newPitch = sensorSnapshot.pitchInclineDegrees
                    val newRoll = sensorSnapshot.rollCantDegrees
                    val newAzimuth = sensorSnapshot.azimuthHeadingDegrees
                    if (!newPitch.isFinite() || !newAzimuth.isFinite()) return@collect
                    val newPressure = sensorSnapshot.stationPressureHpa ?: lastPressure

                    val hasSignificantDelta = abs(newPitch - lastPitch) > 0.4f ||
                            abs(newRoll - lastRoll) > 0.4f ||
                            abs(newAzimuth - lastAzimuth) > 1.5f ||
                            abs(newPressure - lastPressure) > 0.4f

                    if (hasSignificantDelta) {
                        lastPitch = newPitch
                        lastRoll = newRoll
                        lastAzimuth = newAzimuth
                        lastPressure = newPressure

                        _uiState.update { current ->
                            val press = sensorSnapshot.stationPressureHpa
                            val updatedAtmosphere = if (press != null) {
                                SniperBallisticsSolver.computeAtmosphere(
                                    stationPressureHpa = press,
                                    temperatureCelsius = current.atmosphere.temperatureCelsius,
                                    relativeHumidityPercent = current.atmosphere.relativeHumidityPercent
                                )
                            } else current.atmosphere

                            val updatedTarget = current.targetInput.copy(
                                lookAngleDegrees = newPitch,
                                cantAngleDegrees = newRoll,
                                azimuthHeadingDegrees = newAzimuth
                            )

                            current.copy(
                                atmosphere = updatedAtmosphere,
                                pressureProvenance = if (press != null) DataProvenance.PHONE_SENSOR else current.pressureProvenance,
                                targetInput = updatedTarget,
                                isBarometerAvailable = sensorSnapshot.isBarometerAvailable,
                                isOrientationAvailable = sensorSnapshot.isOrientationAvailable
                            )
                        }
                        if (_uiState.value.isWindDirectionLocked || _uiState.value.windReferenceMode == WindReferenceMode.COMPASS_NORTH) {
                            updateRelativeWindAndAerodynamicJump()
                        } else {
                            recalculateSolution()
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isBarometerAvailable = sensorSnapshot.isBarometerAvailable,
                            isOrientationAvailable = sensorSnapshot.isOrientationAvailable
                        )
                    }
                }
            }
        }

        // Observe BLE peripherals (Laser Rangefinders & Kestrel weather meters)
        if (blePeripheralRepository != null) {
            viewModelScope.launch {
                blePeripheralRepository.liveData.collect { bleData ->
                    val rangeMeters = bleData?.targetRangeMeters ?: return@collect
                    if (!validRange(rangeMeters)) return@collect
                    val state = _uiState.value
                    val targets = state.rangeCardTargets
                    if (targets.isNotEmpty()) {
                        val activeId = state.activeTargetId
                        val currentIdx = if (activeId != null) targets.indexOfFirst { it.id == activeId } else 0
                        val validIdx = if (currentIdx >= 0) currentIdx else 0

                        // 1. Populate distanceMeters of the active row
                        val updatedTargets = targets.mapIndexed { idx, t ->
                            if (idx == validIdx) t.copy(distanceMeters = rangeMeters) else t
                        }

                        // 2. Auto-advance active selection to next target:
                        // activeIndex = min(activeIndex + 1, totalTargets - 1)
                        val nextIdx = (validIdx + 1).coerceAtMost(targets.size - 1)
                        val nextTarget = updatedTargets[nextIdx]
                        if (!validTarget(nextTarget.distanceMeters, nextTarget.lookAngleDegrees, nextTarget.azimuthDegrees)) return@collect

                        updateStopwatchInputs { current ->
                            current.copy(
                                rangeCardTargets = updatedTargets,
                                activeTargetId = nextTarget.id,
                                targetInput = current.targetInput.copy(
                                    distanceMeters = nextTarget.distanceMeters,
                                    lookAngleDegrees = nextTarget.lookAngleDegrees,
                                    azimuthHeadingDegrees = nextTarget.azimuthDegrees
                                ),
                                windBracket = windForCard(current, nextTarget, globalWindBracket)
                            )
                        }
                        recalculateSolution()
                    } else {
                        updateStopwatchInputs { it.copy(targetInput = it.targetInput.copy(distanceMeters = rangeMeters)) }
                        recalculateSolution()
                    }
                }
            }
        }
    }

    private fun validRange(distanceMeters: Float): Boolean = distanceMeters.isFinite() && distanceMeters > 0f

    private fun validTarget(distanceMeters: Float, incline: Float, azimuth: Float): Boolean =
        validRange(distanceMeters) && incline.isFinite() && azimuth.isFinite()

    private var stopwatchJob: Job? = null
    internal var stopwatchClock: MovingTargetClock = AndroidMovingTargetClock

    private fun elapsedStopwatchMillis(now: Long): Long {
        val delta = now - stopwatchAnchorMillis
        return if (delta < 0L || stopwatchPausedMillis < 0L || delta > Long.MAX_VALUE - stopwatchPausedMillis) -1L
        else stopwatchPausedMillis + delta
    }

    private fun representedStopwatchSeconds(elapsedMillis: Long): Float =
        if (elapsedMillis < 0L) Float.NaN else (elapsedMillis / 1000.0).toFloat()

    private fun movingTargetSpeed(state: SniperUiState, elapsedMillis: Long): Float {
        val range = state.targetInput.distanceMeters
        val angle = state.stopwatchSubtensionValue
        if (!range.isFinite() || range <= 0f || !angle.isFinite() || angle <= 0f || elapsedMillis <= 50L) return Float.NaN
        val divisor = when (state.selectedReticle?.unit) {
            com.eli.ballisticspec.core.model.AngularCorrectionUnit.MIL -> 1000.0
            com.eli.ballisticspec.core.model.AngularCorrectionUnit.MOA -> 3437.75
            else -> return Float.NaN
        }
        val speed = (range.toDouble() * angle.toDouble() / divisor / (elapsedMillis / 1000.0)).toFloat()
        return if (speed.isFinite() && speed > 0f) speed else Float.NaN
    }

    private inline fun updateStopwatchInputs(transform: (SniperUiState) -> SniperUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val elapsed = stopwatchElapsedMillis
            if (elapsed == 0L) updated else updated.copy(estimatedTargetSpeedMps = movingTargetSpeed(updated, elapsed))
        }
    }

    fun onAction(action: SniperUiAction) {
        when (action) {
            is SniperUiAction.UpdateDistance -> {
                if (!validRange(action.distanceMeters)) return
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    updateStopwatchInputs { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(distanceMeters = action.distanceMeters) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            targetInput = state.targetInput.copy(distanceMeters = action.distanceMeters)
                        )
                    }
                } else {
                    updateStopwatchInputs { it.copy(targetInput = it.targetInput.copy(distanceMeters = action.distanceMeters)) }
                }
                recalculateSolution()
            }
            is SniperUiAction.UpdateLookAngle -> {
                if (!action.degrees.isFinite()) return
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    _uiState.update { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(lookAngleDegrees = action.degrees) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            targetInput = state.targetInput.copy(lookAngleDegrees = action.degrees)
                        )
                    }
                } else {
                    _uiState.update { it.copy(targetInput = it.targetInput.copy(lookAngleDegrees = action.degrees)) }
                }
                recalculateSolution()
            }
            is SniperUiAction.UpdateCantAngle -> {
                _uiState.update { it.copy(targetInput = it.targetInput.copy(cantAngleDegrees = action.degrees)) }
                recalculateSolution()
            }
            is SniperUiAction.UpdateWindDirection -> {
                val clockHour = WindClockMath.normalizeClockHour(action.clockHour) ?: return
                val deg = WindClockMath.clockToDegrees(clockHour)
                _uiState.update {
                    it.copy(
                        windBracket = it.windBracket.copy(
                            directionClockHour = clockHour,
                            directionDegrees = deg
                        ),
                        windProvenance = DataProvenance.MANUAL_INPUT
                    )
                }
                updateRelativeWindAndAerodynamicJump()
            }
            is SniperUiAction.UpdateWindSpeed -> {
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    // Range cards store average wind only; gust is shared across cards.
                    globalWindBracket = globalWindBracket.copy(speedGustMps = action.gustMps)
                    _uiState.update { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(windSpeedMps = action.averageMps) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            windBracket = state.windBracket.copy(
                                speedAverageMps = action.averageMps,
                                speedGustMps = action.gustMps
                            ),
                            windProvenance = DataProvenance.MANUAL_INPUT
                        )
                    }
                } else {
                    globalWindBracket = _uiState.value.windBracket.copy(
                        speedAverageMps = action.averageMps,
                        speedGustMps = action.gustMps
                    )
                    _uiState.update {
                        it.copy(
                            windBracket = it.windBracket.copy(
                                speedAverageMps = action.averageMps,
                                speedGustMps = action.gustMps
                            ),
                            windProvenance = DataProvenance.MANUAL_INPUT
                        )
                    }
                }
                updateRelativeWindAndAerodynamicJump()
            }
            is SniperUiAction.ToggleSensorLock -> {
                _uiState.update { it.copy(isSensorLocked = action.locked) }
            }
            is SniperUiAction.FetchOnlineWeather -> {
                fetchOnlineWeather()
            }
            is SniperUiAction.DismissWeatherError -> {
                _uiState.update { it.copy(weatherErrorMessage = null) }
            }
            is SniperUiAction.UpdateManualPressure -> {
                _uiState.update {
                    val updated = SniperBallisticsSolver.computeAtmosphere(
                        stationPressureHpa = action.hpa,
                        temperatureCelsius = it.atmosphere.temperatureCelsius,
                        relativeHumidityPercent = it.atmosphere.relativeHumidityPercent
                    )
                    it.copy(atmosphere = updated, pressureProvenance = DataProvenance.MANUAL_INPUT)
                }
                recalculateSolution()
            }
            is SniperUiAction.UpdateManualTemperature -> {
                _uiState.update {
                    val updated = SniperBallisticsSolver.computeAtmosphere(
                        stationPressureHpa = it.atmosphere.stationPressureHpa,
                        temperatureCelsius = action.celsius,
                        relativeHumidityPercent = it.atmosphere.relativeHumidityPercent
                    )
                    it.copy(atmosphere = updated, temperatureProvenance = DataProvenance.MANUAL_INPUT)
                }
                recalculateSolution()
            }
            is SniperUiAction.UpdateManualHumidity -> {
                _uiState.update {
                    val updated = SniperBallisticsSolver.computeAtmosphere(
                        stationPressureHpa = it.atmosphere.stationPressureHpa,
                        temperatureCelsius = it.atmosphere.temperatureCelsius,
                        relativeHumidityPercent = action.percent
                    )
                    it.copy(atmosphere = updated, humidityProvenance = DataProvenance.MANUAL_INPUT)
                }
                recalculateSolution()
            }
            is SniperUiAction.SelectReticle -> {
                val reticle = _uiState.value.reticleDefinitions.find { it.id == action.reticleId }
                if (reticle != null) {
                    updateStopwatchInputs { it.copy(selectedReticle = reticle) }
                }
            }
            is SniperUiAction.ToggleDisplayMode -> {
                _uiState.update {
                    val newMode = when (it.displayMode) {
                        ReticleDisplayMode.RETICLE_VIEW -> ReticleDisplayMode.LARGE_DIAL_VIEW
                        ReticleDisplayMode.LARGE_DIAL_VIEW -> ReticleDisplayMode.RANGE_CARD_VIEW
                        ReticleDisplayMode.RANGE_CARD_VIEW -> ReticleDisplayMode.RETICLE_VIEW
                    }
                    it.copy(displayMode = newMode)
                }
            }
            is SniperUiAction.SetDisplayMode -> {
                _uiState.update { it.copy(displayMode = action.mode) }
            }
            is SniperUiAction.UpdateAzimuthHeading -> {
                if (!action.degrees.isFinite()) return
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    _uiState.update { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(azimuthDegrees = action.degrees) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            targetInput = state.targetInput.copy(azimuthHeadingDegrees = action.degrees)
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(targetInput = it.targetInput.copy(azimuthHeadingDegrees = action.degrees))
                    }
                }
                if (_uiState.value.isWindDirectionLocked || _uiState.value.windReferenceMode == WindReferenceMode.COMPASS_NORTH) {
                    updateRelativeWindAndAerodynamicJump()
                } else {
                    recalculateSolution()
                }
            }
            is SniperUiAction.UpdateMovingTarget -> {
                _uiState.update {
                    it.copy(
                        targetInput = it.targetInput.copy(
                            targetSpeedMps = action.speedMps,
                            targetHeadingDegrees = action.headingDegrees
                        )
                    )
                }
                recalculateSolution()
            }
            is SniperUiAction.UpdateScopeMagnification -> {
                _uiState.update {
                    val mag = action.magnification.coerceIn(1.0f, 60.0f)
                    val updatedReticle = it.selectedReticle?.copy(currentMagnification = mag)
                    it.copy(scopeMagnification = mag, selectedReticle = updatedReticle)
                }
            }
            is SniperUiAction.AddRangeCardTarget -> {
                if (!validRange(action.distanceMeters) || !action.lookAngleDegrees.isFinite()) return
                val newTarget = RangeCardTarget(
                    id = java.util.UUID.randomUUID().toString(),
                    name = action.name,
                    distanceMeters = action.distanceMeters,
                    lookAngleDegrees = action.lookAngleDegrees
                )
                _uiState.update { it.copy(rangeCardTargets = it.rangeCardTargets + newTarget) }
                recalculateSolution()
            }
            is SniperUiAction.SelectRangeCardTarget -> {
                val candidate = _uiState.value.rangeCardTargets.find { it.id == action.targetId }
                if (candidate != null && !validTarget(candidate.distanceMeters, candidate.lookAngleDegrees, candidate.azimuthDegrees)) return
                if (action.targetId == _uiState.value.activeTargetId) {
                    // Deselect active blue row, restoring global defaults
                    updateStopwatchInputs {
                        it.copy(activeTargetId = null, windBracket = globalWindForHeading(it))
                    }
                    recalculateSolution()
                } else {
                    val target = _uiState.value.rangeCardTargets.find { it.id == action.targetId }
                    if (target != null) {
                        updateStopwatchInputs {
                            it.copy(
                                activeTargetId = target.id,
                                targetInput = it.targetInput.copy(
                                    distanceMeters = target.distanceMeters,
                                    lookAngleDegrees = target.lookAngleDegrees,
                                    azimuthHeadingDegrees = target.azimuthDegrees
                                ),
                                windBracket = windForCard(it, target, globalWindBracket)
                            )
                        }
                        recalculateSolution()
                    }
                }
            }
            is SniperUiAction.DeleteRangeCardTarget -> {
                _uiState.update {
                    val updated = it.rangeCardTargets.filterNot { t -> t.id == action.targetId }
                    val deletedActive = it.activeTargetId == action.targetId
                    it.copy(
                        rangeCardTargets = updated,
                        activeTargetId = if (deletedActive) null else it.activeTargetId,
                        windBracket = if (deletedActive) globalWindForHeading(it) else it.windBracket
                    )
                }
                recalculateSolution()
            }
            is SniperUiAction.LoadMatchStageTargets -> {
                if (action.targets.any { !validTarget(it.distanceMeters, it.inclinationDegrees, it.azimuthDegrees) }) return
                if (_uiState.value.activeTargetId == null) globalWindBracket = _uiState.value.windBracket
                val rangeTargets = action.targets.map { entry ->
                    RangeCardTarget(
                        id = entry.id,
                        name = entry.label,
                        distanceMeters = entry.distanceMeters,
                        lookAngleDegrees = entry.inclinationDegrees,
                        azimuthDegrees = entry.azimuthDegrees,
                        windSpeedMps = entry.windSpeedMps
                    )
                }
                updateStopwatchInputs { current ->
                    val first = rangeTargets.firstOrNull()
                    current.copy(
                        rangeCardTargets = rangeTargets,
                        activeTargetId = first?.id,
                        targetInput = first?.let { target -> current.targetInput.copy(
                            distanceMeters = target.distanceMeters,
                            lookAngleDegrees = target.lookAngleDegrees,
                            azimuthHeadingDegrees = target.azimuthDegrees
                        ) } ?: current.targetInput,
                        windBracket = first?.let { windForCard(current, it, globalWindBracket) }
                            ?: globalWindForHeading(current)
                    )
                }
                recalculateSolution()
            }
            is SniperUiAction.AdjustDistanceStep -> {
                val current = _uiState.value.targetInput.distanceMeters
                if (!current.isFinite() || !action.deltaMeters.isFinite()) return
                val newDist = (current + action.deltaMeters).coerceIn(10.0f, 3000.0f)
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    updateStopwatchInputs { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(distanceMeters = newDist) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            targetInput = state.targetInput.copy(distanceMeters = newDist)
                        )
                    }
                } else {
                    updateStopwatchInputs { it.copy(targetInput = it.targetInput.copy(distanceMeters = newDist)) }
                }
                recalculateSolution()
            }
            is SniperUiAction.ToggleNightVision -> {
                _uiState.update { it.copy(isNightVisionMode = !it.isNightVisionMode) }
            }
            is SniperUiAction.CycleReticleIllumination -> {
                _uiState.update { it.copy(reticleIlluminationMode = action.mode) }
            }
            is SniperUiAction.ToggleStageTimer -> stageCountdown.toggle()
            is SniperUiAction.ResetStageTimer -> stageCountdown.reset()
            is SniperUiAction.RunWezSimulation -> {
                val snapshot = _uiState.value
                val currentSolution = snapshot.solution ?: return
                val targetDistance = snapshot.targetInput.distanceMeters
                val solutionGeneration = calculationGeneration
                val requestGeneration = ++wezGeneration
                wezJob?.cancel()
                _uiState.update { current ->
                    if (current.solution === currentSolution && hasSameCalculationInputs(current, snapshot)) {
                        current.copy(wezSimulationResult = null)
                    } else current
                }
                wezJob = viewModelScope.launch(defaultDispatcher) {
                    val result = try { simulateWezHitProbabilityUseCase(
                        nominalSolution = currentSolution,
                        targetDistanceMeters = targetDistance,
                        targetDimensions = action.targetDimensions,
                        uncertainties = action.uncertainties
                    ) } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // The current request was already marked unavailable at launch.
                        // Failure must not clear a newer success or the valid trajectory.
                        return@launch
                    }
                    currentCoroutineContext().ensureActive()
                    _uiState.update { current ->
                        if (requestGeneration == wezGeneration && solutionGeneration == calculationGeneration &&
                            current.solution === currentSolution && hasSameCalculationInputs(current, snapshot)
                        ) current.copy(wezSimulationResult = result) else current
                    }
                }
            }
            is SniperUiAction.SetMillingDialogVisible -> {
                _uiState.update { it.copy(showMillingDialog = action.visible) }
            }
            is SniperUiAction.SetTruingDialogVisible -> {
                _uiState.update { it.copy(showTruingDialog = action.visible) }
            }
            is SniperUiAction.SetMirageDialogVisible -> {
                _uiState.update { it.copy(showMirageDialog = action.visible) }
            }
            is SniperUiAction.ToggleImpactMarker -> {
                _uiState.update { it.copy(showImpactMarker = !it.showImpactMarker) }
            }
            is SniperUiAction.ToggleTargetSilhouette -> {
                _uiState.update { it.copy(showTargetSilhouette = !it.showTargetSilhouette) }
            }
            is SniperUiAction.SelectStageTarget -> {
                val target = _uiState.value.stageTargets.find { it.id == action.targetId }
                if (target != null && !validTarget(target.distanceMeters, target.lookAngleDegrees, target.azimuthHeadingDegrees)) return
                if (target != null) {
                    updateStopwatchInputs {
                        it.copy(
                            activeStageTargetId = target.id,
                            targetInput = it.targetInput.copy(
                                distanceMeters = target.distanceMeters,
                                lookAngleDegrees = target.lookAngleDegrees,
                                azimuthHeadingDegrees = target.azimuthHeadingDegrees
                            )
                        )
                    }
                    recalculateSolution()
                }
            }
            is SniperUiAction.AddStageTarget -> {
                if (!validTarget(action.target.distanceMeters, action.target.lookAngleDegrees, action.target.azimuthHeadingDegrees)) return
                _uiState.update { it.copy(stageTargets = it.stageTargets + action.target) }
            }
            is SniperUiAction.ApplyTruedVelocity -> {
                if (!action.truedVelocityFps.isFinite() || action.truedVelocityFps <= 0f) return
                val activeProf = _uiState.value.activeProfile
                if (activeProf != null) {
                    val rawVelocity = if (activeProf.velocityUnit == VelocityUnit.METERS_PER_SECOND) {
                        (action.truedVelocityFps * 0.3048f).toString()
                    } else {
                        kotlin.math.round(action.truedVelocityFps).toInt().toString()
                    }
                    val updatedProfile = activeProf.copy(velocityFps = rawVelocity)
                    _uiState.update { it.copy(activeProfile = updatedProfile) }
                    truingProfileSave.apply(updatedProfile, action.saveToProfile)
                }
                recalculateSolution()
            }
            is SniperUiAction.ApplyTruedBc -> {
                if (!action.truedBc.isFinite() || action.truedBc <= 0f) return
                val activeProf = _uiState.value.activeProfile
                if (activeProf != null) {
                    val updatedProfile = activeProf.copy(ballisticCoefficient = action.truedBc)
                    _uiState.update { it.copy(activeProfile = updatedProfile) }
                    truingProfileSave.apply(updatedProfile, action.saveToProfile)
                }
                recalculateSolution()
            }
            is SniperUiAction.TriggerShotSimulation -> {
                val sol = _uiState.value.solution ?: return
                val flightTimeSec = sol.flightTimeSeconds
                viewModelScope.launch {
                    _uiState.update { it.copy(isSimulatingShotTof = true) }
                    val flightMs = (flightTimeSec * 1000f).toLong().coerceAtLeast(100L)
                    delay(flightMs)
                    _uiState.update { it.copy(isSimulatingShotTof = false) }
                }
            }

            // Master Plan 2 Actions
            is SniperUiAction.ToggleViewerExpanded -> {
                _uiState.update { it.copy(isViewerExpanded = !it.isViewerExpanded) }
            }
            is SniperUiAction.SetViewerExpanded -> {
                _uiState.update { it.copy(isViewerExpanded = action.expanded) }
            }
            SniperUiAction.EditDensityAltitudeDraft -> {
                _uiState.update { it.copy(densityAltitudeRejection = null) }
            }
            is SniperUiAction.ApplyDensityAltitude -> {
                if (densityAltitudeCoordinator.apply(action.daMeters, action.temperatureCelsius)) {
                    recalculateSolution()
                }
            }
            is SniperUiAction.SetDensityAltitudeDialogVisible -> {
                _uiState.update { it.copy(showDensityAltitudeDialog = action.visible, densityAltitudeRejection = null) }
            }
            is SniperUiAction.SetWindReferenceMode -> {
                _uiState.update { it.copy(windReferenceMode = action.mode) }
                updateRelativeWindAndAerodynamicJump()
            }
            is SniperUiAction.SetWindDirectionLocked -> {
                _uiState.update { it.copy(isWindDirectionLocked = action.locked) }
                updateRelativeWindAndAerodynamicJump()
            }
            is SniperUiAction.UpdateGeographicWindDirection -> {
                _uiState.update { it.copy(geographicWindDirectionDegrees = action.degrees) }
                updateRelativeWindAndAerodynamicJump()
            }
            is SniperUiAction.ToggleStopwatch -> {
                synchronized(stopwatchLock) {
                    val now = stopwatchClock.elapsedRealtimeMillis()
                    stopwatchGeneration++
                    stopwatchJob?.cancel()
                    if (_uiState.value.isStopwatchRunning) {
                        val elapsed = elapsedStopwatchMillis(now)
                        stopwatchPausedMillis = elapsed
                        stopwatchElapsedMillis = elapsed
                        _uiState.update { current ->
                            current.copy(
                                isStopwatchRunning = false,
                                stopwatchElapsedSeconds = representedStopwatchSeconds(elapsed),
                                estimatedTargetSpeedMps = movingTargetSpeed(current, elapsed)
                            )
                        }
                    } else {
                        stopwatchAnchorMillis = now
                        val generation = stopwatchGeneration
                        _uiState.update { it.copy(isStopwatchRunning = true) }
                        stopwatchJob = viewModelScope.launch(defaultDispatcher) {
                            while (true) {
                                delay(50)
                                synchronized(stopwatchLock) {
                                    val tickTime = stopwatchClock.elapsedRealtimeMillis()
                                    if (generation == stopwatchGeneration && _uiState.value.isStopwatchRunning) {
                                        val elapsed = elapsedStopwatchMillis(tickTime)
                                        stopwatchElapsedMillis = elapsed
                                        _uiState.update { current ->
                                            if (generation == stopwatchGeneration && current.isStopwatchRunning) {
                                                current.copy(
                                                    stopwatchElapsedSeconds = representedStopwatchSeconds(elapsed),
                                                    estimatedTargetSpeedMps = movingTargetSpeed(current, elapsed)
                                                )
                                            } else current
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is SniperUiAction.ResetStopwatch -> {
                synchronized(stopwatchLock) {
                    stopwatchGeneration++
                    stopwatchJob?.cancel()
                    stopwatchPausedMillis = 0L
                    stopwatchElapsedMillis = 0L
                    _uiState.update {
                        it.copy(isStopwatchRunning = false, stopwatchElapsedSeconds = 0f, estimatedTargetSpeedMps = 0f)
                    }
                }
            }
            is SniperUiAction.UpdateStopwatchSubtension -> {
                updateStopwatchInputs { it.copy(stopwatchSubtensionValue = action.value) }
            }
            is SniperUiAction.ApplyEstimatedSpeedToTarget -> {
                var applied = false
                synchronized(stopwatchLock) {
                    _uiState.update { current ->
                        val speed = movingTargetSpeed(current, stopwatchElapsedMillis)
                        applied = !current.isStopwatchRunning && speed.isFinite() && speed > 0.1f
                        if (applied) current.copy(
                            estimatedTargetSpeedMps = speed,
                            targetInput = current.targetInput.copy(targetSpeedMps = speed, targetHeadingDegrees = 90f),
                            showMovingTargetDialog = false
                        ) else current
                    }
                }
                if (applied) recalculateSolution()
            }
            is SniperUiAction.SetMovingTargetDialogVisible -> {
                _uiState.update { it.copy(showMovingTargetDialog = action.visible) }
            }
            is SniperUiAction.ToggleSubtensionRangeMode -> {
                _uiState.update { it.copy(isSubtensionRangeMode = !it.isSubtensionRangeMode) }
            }
            is SniperUiAction.UpdateDialedTurret -> {
                _uiState.update {
                    it.copy(
                        dialedElevationMil = action.elevationMil,
                        dialedWindageMil = action.windageMil
                    )
                }
            }
        }
    }

    private fun updateRelativeWindAndAerodynamicJump() {
        val state = _uiState.value
        val effectiveClock = windClockForHeading(state, state.targetInput.azimuthHeadingDegrees)

        _uiState.update { current ->
            current.copy(
                windBracket = current.windBracket.copy(directionClockHour = effectiveClock)
            )
        }
        recalculateSolution()
    }

    private fun windClockForHeading(state: SniperUiState, azimuthDegrees: Float): Float {
        if (!state.isWindDirectionLocked && state.windReferenceMode != WindReferenceMode.COMPASS_NORTH) {
            return state.windBracket.directionClockHour
        }
        val relativeDegrees = ((state.geographicWindDirectionDegrees - azimuthDegrees) % 360f + 360f) % 360f
        return if (relativeDegrees == 0f) 12f else relativeDegrees / 30f
    }

    private fun windForCard(
        state: SniperUiState,
        target: RangeCardTarget,
        baselineWind: com.eli.ballisticspec.core.model.WindBracket
    ) = state.windBracket.copy(
        speedAverageMps = target.windSpeedMps ?: baselineWind.speedAverageMps,
        speedGustMps = baselineWind.speedGustMps,
        directionClockHour = windClockForHeading(state, target.azimuthDegrees)
    )

    private fun globalWindForHeading(state: SniperUiState) = globalWindBracket.copy(
        directionClockHour = if (state.isWindDirectionLocked || state.windReferenceMode == WindReferenceMode.COMPASS_NORTH) {
            windClockForHeading(state, state.targetInput.azimuthHeadingDegrees)
        } else state.windBracket.directionClockHour
    )

    private fun fetchOnlineWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingOnlineWeather = true, weatherErrorMessage = null) }
            val defaultLat = 31.7683 // Levant / Jerusalem
            val defaultLon = 35.2137

            when (val result = fetchOnlineAtmosphericDataUseCase(defaultLat, defaultLon)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(
                            atmosphere = result.data,
                            temperatureProvenance = DataProvenance.INTERNET_WEATHER,
                            pressureProvenance = DataProvenance.INTERNET_WEATHER,
                            humidityProvenance = DataProvenance.INTERNET_WEATHER,
                            isFetchingOnlineWeather = false
                        )
                    }
                    recalculateSolution()
                }
                is Result.Error -> {
                    val msg = when (result.error) {
                        DataError.Network.NO_INTERNET -> UiText.StringResource(R.string.sniper_weather_error_no_connection)
                        DataError.Network.TIMEOUT -> UiText.StringResource(R.string.sniper_weather_error_timeout)
                        else -> UiText.StringResource(R.string.sniper_weather_error_generic)
                    }
                    _uiState.update {
                        it.copy(
                            isFetchingOnlineWeather = false,
                            weatherErrorMessage = msg
                        )
                    }
                }
            }
        }
    }

    /** Compare the immutable physical request, ignoring previously computed card answers. */
    private fun hasSameCalculationInputs(current: SniperUiState, requested: SniperUiState): Boolean {
        if (current.activeProfile != requested.activeProfile ||
            current.zeroConditions != requested.zeroConditions ||
            current.atmosphere != requested.atmosphere ||
            current.targetInput != requested.targetInput ||
            current.windBracket != requested.windBracket ||
            current.windReferenceMode != requested.windReferenceMode ||
            current.isWindDirectionLocked != requested.isWindDirectionLocked ||
            current.geographicWindDirectionDegrees != requested.geographicWindDirectionDegrees ||
            current.activeTargetId != requested.activeTargetId ||
            current.rangeCardTargets.size != requested.rangeCardTargets.size
        ) return false
        return current.rangeCardTargets.indices.all { index ->
            val now = current.rangeCardTargets[index]
            val then = requested.rangeCardTargets[index]
            now.id == then.id && now.name == then.name &&
                now.distanceMeters == then.distanceMeters &&
                now.lookAngleDegrees == then.lookAngleDegrees &&
                now.azimuthDegrees == then.azimuthDegrees &&
                now.windSpeedMps == then.windSpeedMps
        }
    }

    private fun recalculateSolution() {
        val generation = ++calculationGeneration
        val baselineWind = globalWindBracket
        calculationJob?.cancel()
        ++wezGeneration
        wezJob?.cancel()
        _uiState.update { current ->
            current.copy(
                solution = null,
                aerodynamicJumpMil = 0f,
                wezSimulationResult = null,
                rangeCardTargets = current.rangeCardTargets.map { it.copy(solution = null) }
            )
        }
        calculationJob = viewModelScope.launch(defaultDispatcher) {
            delay(30)
            val state = _uiState.value
            val profile = state.activeProfile
            try {
                val solution = calculateSniperSolutionUseCase(
                    profile = profile,
                    zeroConditions = state.zeroConditions,
                    currentAtmosphere = state.atmosphere,
                    targetInput = state.targetInput,
                    windBracket = state.windBracket
                )
                currentCoroutineContext().ensureActive()

                // An unsupported card does not invalidate the primary target's solution.
                val updatedRangeCards = state.rangeCardTargets.map { target ->
                    currentCoroutineContext().ensureActive()
                    val cardSolution = try {
                        calculateSniperSolutionUseCase(
                            profile = profile,
                            zeroConditions = state.zeroConditions,
                            currentAtmosphere = state.atmosphere,
                            targetInput = state.targetInput.copy(
                                distanceMeters = target.distanceMeters,
                                lookAngleDegrees = target.lookAngleDegrees,
                                azimuthHeadingDegrees = target.azimuthDegrees
                            ),
                            windBracket = windForCard(state, target, baselineWind)
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                    target.copy(solution = cardSolution)
                }

                _uiState.update { current ->
                    if (generation == calculationGeneration && hasSameCalculationInputs(current, state)) {
                        current.copy(solution = solution, aerodynamicJumpMil = solution.aerodynamicJumpMil, rangeCardTargets = updatedRangeCards)
                    } else {
                        current
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { current ->
                    if (generation == calculationGeneration && hasSameCalculationInputs(current, state)) {
                        current.copy(
                            solution = null,
                            aerodynamicJumpMil = 0f,
                            wezSimulationResult = null,
                            rangeCardTargets = current.rangeCardTargets.map { it.copy(solution = null) }
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }
}
