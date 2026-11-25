package com.eli.ballisticspec.feature.sniper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.zeroParameters
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * MVI ViewModel governing Sniper Mode tactical HUD, reticle rendering, and ballistic calculations.
 */
class SniperViewModel(
    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase,
    private val calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase,
    private val getReticleDefinitionsUseCase: GetReticleDefinitionsUseCase,
    private val deviceSensorRepository: DeviceSensorRepository,
    internal val fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase,
    internal val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    internal val simulateWezHitProbabilityUseCase: SimulateWezHitProbabilityUseCase = SimulateWezHitProbabilityUseCase(defaultDispatcher),
    val validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase = ValidateTrajectoryTruingUseCase(defaultDispatcher),
    userSettingsRepository: UserSettingsRepository? = null,
    private val targetRepository: com.eli.ballisticspec.domain.repository.TargetRepository? = null,
    blePeripheralRepository: BlePeripheralRepository? = null,
    private val stageCountdownClock: StageCountdownClock = AndroidStageCountdownClock,
    private val appSnackbarManager: AppSnackbarManager = AppSnackbarManager()
) : ViewModel() {

    internal val _uiState = MutableStateFlow(SniperUiState())
    val uiState: StateFlow<SniperUiState> = _uiState.asStateFlow()
    internal val _stopwatchElapsedSeconds = MutableStateFlow(0f)
    val stopwatchElapsedSeconds: StateFlow<Float> = _stopwatchElapsedSeconds.asStateFlow()
    internal val densityAltitudeCoordinator = DensityAltitudeCoordinator(_uiState)
    internal val truingProfileSave = TruingProfileSaveCoordinator(
        viewModelScope, targetRepository, appSnackbarManager
    ) { _uiState.value.activeProfile }

    private var calculationJob: Job? = null
    private val motionCalculationChannel = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    internal var shotSimulationJob: Job? = null
    internal val shotSimulationGeneration = java.util.concurrent.atomic.AtomicLong(0L)
    @Volatile internal var calculationGeneration = 0L
    internal var wezJob: Job? = null
    @Volatile internal var wezGeneration = 0L
    @Volatile internal var globalWindBracket = com.eli.ballisticspec.core.model.WindBracket()
    internal val stageCountdown = StageCountdownController(viewModelScope, stageCountdownClock) { seconds, running ->
        _uiState.update { it.copy(stageTimerSecondsRemaining = seconds, isStageTimerRunning = running) }
    }
    internal val stopwatchLock = Any()
    @Volatile internal var stopwatchGeneration = 0L
    @Volatile internal var stopwatchElapsedMillis = 0L
    internal var stopwatchPausedMillis = 0L
    internal var stopwatchAnchorMillis = 0L
    internal var stopwatchJob: Job? = null
    internal var stopwatchClock: MovingTargetClock = AndroidMovingTargetClock

    init {
        // Load vector reticles
        val reticles = getReticleDefinitionsUseCase().toImmutableList()
        _uiState.update {
            it.copy(
                reticleDefinitions = reticles,
                selectedReticle = reticles.firstOrNull()
            )
        }

        // Observe independent display preferences without changing canonical inputs
        if (userSettingsRepository != null) {
            viewModelScope.launch {
                var isInitialSettingsEmission = true
                userSettingsRepository.userSettings.distinctUntilChanged().collect { settings ->
                    var shouldRecalculate = false
                    _uiState.update { current ->
                        shouldRecalculate = false
                        val isMetric = settings.unitPreferences.isMetricDistance
                        val baseUpdated = current.copy(
                            isMetric = isMetric,
                            energyUnit = settings.unitPreferences.energyUnit,
                            windSpeedUnit = settings.unitPreferences.windSpeedUnit,
                            temperatureUnit = settings.unitPreferences.temperatureUnit,
                            pressureUnit = settings.unitPreferences.pressureUnit,
                            altitudeUnit = settings.unitPreferences.altitudeUnit,
                            themeMode = settings.themeMode,
                            nightVisionColor = settings.nightVisionColor
                        )
                        if (isInitialSettingsEmission && isMetric) {
                            val updatedZero = if (current.activeProfile == null &&
                                abs(current.zeroConditions.zeroDistanceMeters - 91.44f) < 0.05f
                            ) {
                                shouldRecalculate = true
                                current.zeroConditions.copy(zeroDistanceMeters = 100f)
                            } else {
                                current.zeroConditions
                            }
                            val updatedTarget = if (abs(current.targetInput.distanceMeters - 457.2f) < 0.05f) {
                                shouldRecalculate = true
                                current.targetInput.copy(distanceMeters = 500f)
                            } else {
                                current.targetInput
                            }
                            baseUpdated.copy(
                                zeroConditions = updatedZero,
                                targetInput = updatedTarget
                            )
                        } else {
                            baseUpdated
                        }
                    }
                    isInitialSettingsEmission = false
                    if (shouldRecalculate) {
                        recalculateSolution()
                    }
                }
            }
        }

        // Observe active rifle/ammo profile
        viewModelScope.launch {
            observeActiveProfileUseCase().distinctUntilChanged().collect { profile ->
                truingProfileSave.invalidate()
                updateStopwatchInputs { current ->
                    val zeroDistMeters = if (profile != null) {
                        profile.zeroParameters.zeroDistanceMeters
                    } else if (current.isMetric) {
                        100f
                    } else {
                        91.44f
                    }

                    val zeroConditions = ZeroConditions(
                        zeroDistanceMeters = zeroDistMeters,
                        temperatureCelsius = profile?.zeroTemperatureCelsius ?: 15.0f,
                        stationPressureHpa = profile?.zeroPressureHpa ?: 1013.25f,
                        zeroPowderTempCelsius = profile?.zeroPowderTempCelsius ?: (profile?.zeroTemperatureCelsius ?: 15.0f)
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
                    if (!newPitch.isFinite() || !newRoll.isFinite() || !newAzimuth.isFinite()) return@collect
                    val newPressure = sensorSnapshot.stationPressureHpa ?: lastPressure

                    val hasSignificantDelta = abs(newPitch - lastPitch) > 0.4f ||
                            angularDeltaDegrees(newRoll, lastRoll) > 0.4f ||
                            angularDeltaDegrees(newAzimuth, lastAzimuth) > 1.5f ||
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
                            updateRelativeWindAndAerodynamicJump(isMotionUpdate = true)
                        } else {
                            recalculateSolution(isMotionUpdate = true)
                        }
                    }
                } else {
                    _uiState.update { current ->
                        if (current.isBarometerAvailable != sensorSnapshot.isBarometerAvailable ||
                            current.isOrientationAvailable != sensorSnapshot.isOrientationAvailable
                        ) {
                            current.copy(
                                isBarometerAvailable = sensorSnapshot.isBarometerAvailable,
                                isOrientationAvailable = sensorSnapshot.isOrientationAvailable
                            )
                        } else {
                            current
                        }
                    }
                }
            }
        }

        // Observe BLE peripherals (Laser Rangefinders & Kestrel weather meters)
        if (blePeripheralRepository != null) {
            viewModelScope.launch {
                blePeripheralRepository.liveData.collect { bleData ->
                    if (bleData == null) return@collect
                    val press = bleData.stationPressureHpa
                    val temp = bleData.temperatureCelsius
                    val hum = bleData.humidityPercent
                    val wind = bleData.windSpeedMps
                    val hasPress = press != null && press.isFinite() && press > 0f
                    val hasTemp = temp != null && temp.isFinite()
                    val hasHum = hum != null && hum.isFinite() && hum in 0f..100f
                    val hasWind = wind != null && wind.isFinite() && wind >= 0f
                    val hasEnvOrWind = hasPress || hasTemp || hasHum || hasWind
                    if (hasEnvOrWind) {
                        _uiState.update { current ->
                            val newPress = if (press != null && hasPress) press else current.atmosphere.stationPressureHpa
                            val newTemp = if (temp != null && hasTemp) temp else current.atmosphere.temperatureCelsius
                            val newHum = if (hum != null && hasHum) hum else current.atmosphere.relativeHumidityPercent
                            val updatedAtmo = if (hasPress || hasTemp || hasHum) {
                                SniperBallisticsSolver.computeAtmosphere(
                                    stationPressureHpa = newPress,
                                    temperatureCelsius = newTemp,
                                    relativeHumidityPercent = newHum
                                )
                            } else current.atmosphere
                            val updatedWind = if (wind != null && hasWind) {
                                val avg = wind.coerceIn(0f, 35f)
                                current.windBracket.copy(
                                    speedAverageMps = avg,
                                    speedGustMps = maxOf(current.windBracket.speedGustMps, (avg * 1.4f).coerceIn(0f, 50f))
                                )
                            } else current.windBracket
                            if (hasWind && current.activeTargetId == null) {
                                globalWindBracket = updatedWind
                            }
                            current.copy(
                                atmosphere = updatedAtmo,
                                pressureProvenance = if (hasPress) DataProvenance.BLE_PERIPHERAL else current.pressureProvenance,
                                temperatureProvenance = if (hasTemp) DataProvenance.BLE_PERIPHERAL else current.temperatureProvenance,
                                humidityProvenance = if (hasHum) DataProvenance.BLE_PERIPHERAL else current.humidityProvenance,
                                windBracket = updatedWind,
                                windProvenance = if (hasWind) DataProvenance.BLE_PERIPHERAL else current.windProvenance
                            )
                        }
                    }

                    val rangeMeters = bleData.targetRangeMeters
                    if (rangeMeters == null) {
                        if (hasEnvOrWind) recalculateSolution()
                        return@collect
                    }
                    if (!validRange(rangeMeters)) {
                        if (hasEnvOrWind) recalculateSolution()
                        return@collect
                    }
                    val state = _uiState.value
                    val targets = state.rangeCardTargets
                    if (targets.isNotEmpty()) {
                        val activeId = state.activeTargetId
                        val currentIdx = if (activeId != null) targets.indexOfFirst { it.id == activeId } else 0
                        val validIdx = if (currentIdx >= 0) currentIdx else 0

                        // 1. Populate distanceMeters of the active row
                        val updatedTargets = targets.mapIndexed { idx, t ->
                            if (idx == validIdx) t.copy(distanceMeters = rangeMeters) else t
                        }.toImmutableList()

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

    fun onAction(action: SniperUiAction) {
        if (handleEnvironmentAction(action)) return
        if (handleStageTruingAction(action)) return
        when (action) {
            is SniperUiAction.UpdateDistance -> {
                if (!validRange(action.distanceMeters)) return
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    updateStopwatchInputs { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(distanceMeters = action.distanceMeters) else it
                        }.toImmutableList()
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
                        }.toImmutableList()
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
            is SniperUiAction.ToggleStageTimer -> stageCountdown.toggle()
            is SniperUiAction.ResetStageTimer -> stageCountdown.reset()
            else -> { /* Handled above or unhandled */ }
        }
    }

    internal fun recalculateSolution(isMotionUpdate: Boolean = false) {
        val baselineWind = globalWindBracket
        ++wezGeneration
        wezJob?.cancel()
        shotSimulationGeneration.incrementAndGet()
        shotSimulationJob?.cancel()

        if (isMotionUpdate) {
            val fallbackSolution = _uiState.value.solution ?: _uiState.value.staleSolution
            _uiState.update { current ->
                current.copy(
                    solution = null,
                    staleSolution = current.solution ?: current.staleSolution ?: fallbackSolution,
                    isCalculatingSolution = false,
                    isSimulatingShotTof = false,
                    aerodynamicJumpMil = current.aerodynamicJumpMil,
                    wezSimulationResult = null,
                    rangeCardTargets = current.rangeCardTargets
                )
            }
            if (calculationJob?.isActive == true) {
                motionCalculationChannel.trySend(Unit)
                return
            }
        } else {
            calculationJob?.cancel()
            while (motionCalculationChannel.tryReceive().isSuccess) { /* drain */ }
            _uiState.update { current ->
                current.copy(
                    solution = null,
                    staleSolution = null,
                    isCalculatingSolution = true,
                    isSimulatingShotTof = false,
                    aerodynamicJumpMil = 0f,
                    wezSimulationResult = null,
                    rangeCardTargets = current.rangeCardTargets.map { it.copy(solution = null) }.toImmutableList()
                )
            }
        }

        calculationJob = viewModelScope.launch(defaultDispatcher) {
            if (!isMotionUpdate) {
                delay(30)
            }
            do {
                val generation = ++calculationGeneration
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
                    }.toImmutableList()

                    _uiState.update { current ->
                        if (generation == calculationGeneration && hasSameCalculationInputs(current, state)) {
                            current.copy(
                                solution = solution,
                                staleSolution = null,
                                isCalculatingSolution = false,
                                aerodynamicJumpMil = solution.aerodynamicJumpMil,
                                rangeCardTargets = updatedRangeCards
                            )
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
                                staleSolution = if (isMotionUpdate) current.staleSolution else null,
                                isCalculatingSolution = false,
                                aerodynamicJumpMil = 0f,
                                wezSimulationResult = null,
                                rangeCardTargets = current.rangeCardTargets.map { it.copy(solution = null) }.toImmutableList()
                            )
                        } else {
                            current
                        }
                    }
                }
            } while (motionCalculationChannel.tryReceive().isSuccess)
        }
    }

    private fun angularDeltaDegrees(a: Float, b: Float): Float =
        abs(((a - b + 540f) % 360f + 360f) % 360f - 180f)
}
