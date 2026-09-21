package com.eli.ballisticspec.feature.sniper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.dragModel
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val simulateWezHitProbabilityUseCase: com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase = com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase(defaultDispatcher),
    val validateTrajectoryTruingUseCase: com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase = com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase(defaultDispatcher),
    private val userSettingsRepository: UserSettingsRepository? = null,
    private val targetRepository: com.eli.ballisticspec.domain.repository.TargetRepository? = null,
    private val blePeripheralRepository: BlePeripheralRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SniperUiState())
    val uiState: StateFlow<SniperUiState> = _uiState.asStateFlow()

    private var calculationJob: Job? = null
    private var stageTimerJob: Job? = null

    init {
        // Load vector reticles
        val reticles = getReticleDefinitionsUseCase()
        _uiState.update {
            it.copy(
                reticleDefinitions = reticles,
                selectedReticle = reticles.firstOrNull()
            )
        }

        // Observe global user settings for metric unit preferences
        if (userSettingsRepository != null) {
            viewModelScope.launch {
                userSettingsRepository.userSettings.collect { settings ->
                    _uiState.update { it.copy(isMetric = settings.unitPreferences.isMetricDistance) }
                }
            }
        }

        // Observe active rifle/ammo profile
        viewModelScope.launch {
            observeActiveProfileUseCase().collect { profile ->
                _uiState.update { current ->
                    val zeroDistMeters = if (profile != null) {
                        UnitConverterUtil.convertYardsToMeters(profile.zeroDistanceYards)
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

                        _uiState.update { current ->
                            current.copy(
                                rangeCardTargets = updatedTargets,
                                activeTargetId = nextTarget.id,
                                targetInput = current.targetInput.copy(
                                    distanceMeters = nextTarget.distanceMeters,
                                    lookAngleDegrees = nextTarget.lookAngleDegrees,
                                    azimuthHeadingDegrees = if (nextTarget.azimuthDegrees != 0f) nextTarget.azimuthDegrees else current.targetInput.azimuthHeadingDegrees
                                )
                            )
                        }
                        recalculateSolution()
                    } else {
                        _uiState.update { it.copy(targetInput = it.targetInput.copy(distanceMeters = rangeMeters)) }
                        recalculateSolution()
                    }
                }
            }
        }
    }

    private var stopwatchJob: Job? = null

    fun onAction(action: SniperUiAction) {
        when (action) {
            is SniperUiAction.UpdateDistance -> {
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    _uiState.update { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(distanceMeters = action.distanceMeters) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            targetInput = state.targetInput.copy(distanceMeters = action.distanceMeters)
                        )
                    }
                } else {
                    _uiState.update { it.copy(targetInput = it.targetInput.copy(distanceMeters = action.distanceMeters)) }
                }
                recalculateSolution()
            }
            is SniperUiAction.UpdateLookAngle -> {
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
                val deg = (action.clockHour * 30.0f) % 360f
                _uiState.update {
                    it.copy(
                        windBracket = it.windBracket.copy(
                            directionClockHour = action.clockHour,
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
                    _uiState.update { it.copy(selectedReticle = reticle) }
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
                if (action.targetId == _uiState.value.activeTargetId) {
                    // Deselect active blue row, restoring global defaults
                    _uiState.update { it.copy(activeTargetId = null) }
                    recalculateSolution()
                } else {
                    val target = _uiState.value.rangeCardTargets.find { it.id == action.targetId }
                    if (target != null) {
                        val targetWind = target.windSpeedMps
                        _uiState.update {
                            it.copy(
                                activeTargetId = target.id,
                                targetInput = it.targetInput.copy(
                                    distanceMeters = target.distanceMeters,
                                    lookAngleDegrees = target.lookAngleDegrees,
                                    azimuthHeadingDegrees = if (target.azimuthDegrees != 0f) target.azimuthDegrees else it.targetInput.azimuthHeadingDegrees
                                ),
                                windBracket = if (targetWind != null) {
                                    it.windBracket.copy(speedAverageMps = targetWind)
                                } else it.windBracket
                            )
                        }
                        recalculateSolution()
                    }
                }
            }
            is SniperUiAction.DeleteRangeCardTarget -> {
                _uiState.update {
                    val updated = it.rangeCardTargets.filterNot { t -> t.id == action.targetId }
                    it.copy(
                        rangeCardTargets = updated,
                        activeTargetId = if (it.activeTargetId == action.targetId) null else it.activeTargetId
                    )
                }
            }
            is SniperUiAction.LoadMatchStageTargets -> {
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
                _uiState.update { it.copy(rangeCardTargets = rangeTargets, activeTargetId = rangeTargets.firstOrNull()?.id) }
                recalculateSolution()
            }
            is SniperUiAction.AdjustDistanceStep -> {
                val current = _uiState.value.targetInput.distanceMeters
                val newDist = (current + action.deltaMeters).coerceIn(10.0f, 3000.0f)
                val activeId = _uiState.value.activeTargetId
                if (activeId != null) {
                    _uiState.update { state ->
                        val updated = state.rangeCardTargets.map {
                            if (it.id == activeId) it.copy(distanceMeters = newDist) else it
                        }
                        state.copy(
                            rangeCardTargets = updated,
                            targetInput = state.targetInput.copy(distanceMeters = newDist)
                        )
                    }
                } else {
                    _uiState.update { it.copy(targetInput = it.targetInput.copy(distanceMeters = newDist)) }
                }
                recalculateSolution()
            }
            is SniperUiAction.ToggleNightVision -> {
                _uiState.update { it.copy(isNightVisionMode = !it.isNightVisionMode) }
            }
            is SniperUiAction.CycleReticleIllumination -> {
                _uiState.update { it.copy(reticleIlluminationMode = action.mode) }
            }
            is SniperUiAction.ToggleStageTimer -> {
                if (_uiState.value.isStageTimerRunning) {
                    stageTimerJob?.cancel()
                    _uiState.update { it.copy(isStageTimerRunning = false) }
                } else {
                    val startSec = _uiState.value.stageTimerSecondsRemaining ?: 90
                    _uiState.update { it.copy(isStageTimerRunning = true, stageTimerSecondsRemaining = startSec) }
                    stageTimerJob?.cancel()
                    stageTimerJob = viewModelScope.launch {
                        var remaining = startSec
                        while (remaining > 0) {
                            delay(1000)
                            remaining--
                            _uiState.update { it.copy(stageTimerSecondsRemaining = remaining) }
                        }
                        _uiState.update { it.copy(isStageTimerRunning = false) }
                    }
                }
            }
            is SniperUiAction.ResetStageTimer -> {
                stageTimerJob?.cancel()
                _uiState.update { it.copy(isStageTimerRunning = false, stageTimerSecondsRemaining = 90) }
            }
            is SniperUiAction.RunWezSimulation -> {
                val currentSolution = _uiState.value.solution ?: return
                viewModelScope.launch(defaultDispatcher) {
                    val result = simulateWezHitProbabilityUseCase(
                        nominalSolution = currentSolution,
                        targetDistanceMeters = _uiState.value.targetInput.distanceMeters,
                        targetDimensions = action.targetDimensions,
                        uncertainties = action.uncertainties
                    )
                    _uiState.update { it.copy(wezSimulationResult = result) }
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
                if (target != null) {
                    _uiState.update {
                        it.copy(
                            activeStageTargetId = target.id,
                            targetInput = it.targetInput.copy(
                                distanceMeters = target.distanceMeters,
                                lookAngleDegrees = target.lookAngleDegrees,
                                azimuthHeadingDegrees = if (target.azimuthHeadingDegrees > 0f) target.azimuthHeadingDegrees else it.targetInput.azimuthHeadingDegrees
                            )
                        )
                    }
                    recalculateSolution()
                }
            }
            is SniperUiAction.AddStageTarget -> {
                _uiState.update { it.copy(stageTargets = it.stageTargets + action.target) }
            }
            is SniperUiAction.ApplyTruedVelocity -> {
                val activeProf = _uiState.value.activeProfile
                if (activeProf != null) {
                    val updatedProfile = activeProf.copy(velocityFps = kotlin.math.round(action.truedVelocityFps).toInt().toString())
                    _uiState.update { it.copy(activeProfile = updatedProfile) }
                    if (action.saveToProfile && targetRepository != null) {
                        viewModelScope.launch {
                            targetRepository.saveShootingProfile(updatedProfile)
                            targetRepository.setActiveShootingProfile(updatedProfile)
                        }
                    }
                }
                recalculateSolution()
            }
            is SniperUiAction.ApplyTruedBc -> {
                val activeProf = _uiState.value.activeProfile
                if (activeProf != null) {
                    val updatedProfile = activeProf.copy(ballisticCoefficient = action.truedBc)
                    _uiState.update { it.copy(activeProfile = updatedProfile) }
                    if (action.saveToProfile && targetRepository != null) {
                        viewModelScope.launch {
                            targetRepository.saveShootingProfile(updatedProfile)
                            targetRepository.setActiveShootingProfile(updatedProfile)
                        }
                    }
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
            is SniperUiAction.ApplyDensityAltitude -> {
                val base = (1.0 - (0.0065 * action.daMeters) / 288.15).coerceAtLeast(0.01)
                val calculatedPressureHpa = (1013.25 * Math.pow(base, 5.25588)).toFloat()

                _uiState.update { current ->
                    val updated = SniperBallisticsSolver.computeAtmosphere(
                        stationPressureHpa = calculatedPressureHpa,
                        temperatureCelsius = action.temperatureCelsius,
                        relativeHumidityPercent = current.atmosphere.relativeHumidityPercent
                    )
                    current.copy(
                        atmosphere = updated,
                        pressureProvenance = DataProvenance.CALCULATED_TOOL,
                        temperatureProvenance = DataProvenance.CALCULATED_TOOL,
                        showDensityAltitudeDialog = false
                    )
                }
                recalculateSolution()
            }
            is SniperUiAction.SetDensityAltitudeDialogVisible -> {
                _uiState.update { it.copy(showDensityAltitudeDialog = action.visible) }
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
                val isCurrentlyRunning = _uiState.value.isStopwatchRunning
                if (isCurrentlyRunning) {
                    stopwatchJob?.cancel()
                    _uiState.update { it.copy(isStopwatchRunning = false) }
                } else {
                    _uiState.update { it.copy(isStopwatchRunning = true) }
                    stopwatchJob?.cancel()
                    stopwatchJob = viewModelScope.launch(defaultDispatcher) {
                        val startTime = System.currentTimeMillis() - (_uiState.value.stopwatchElapsedSeconds * 1000f).toLong()
                        while (true) {
                            delay(50)
                            val elapsedSec = (System.currentTimeMillis() - startTime) / 1000f
                            val state = _uiState.value
                            val rangeM = state.targetInput.distanceMeters
                            val subtension = state.stopwatchSubtensionValue
                            val isMoa = state.selectedReticle?.unit == com.eli.ballisticspec.core.model.AngularCorrectionUnit.MOA
                            val subtensionRad = if (isMoa) (subtension / 3437.75f) else (subtension / 1000f)
                            val estimatedSpeed = if (elapsedSec > 0.05f) {
                                (rangeM * subtensionRad) / elapsedSec
                            } else 0.0f

                            _uiState.update {
                                it.copy(
                                    stopwatchElapsedSeconds = elapsedSec,
                                    estimatedTargetSpeedMps = estimatedSpeed
                                )
                            }
                        }
                    }
                }
            }
            is SniperUiAction.ResetStopwatch -> {
                stopwatchJob?.cancel()
                _uiState.update {
                    it.copy(
                        isStopwatchRunning = false,
                        stopwatchElapsedSeconds = 0f,
                        estimatedTargetSpeedMps = 0f
                    )
                }
            }
            is SniperUiAction.UpdateStopwatchSubtension -> {
                _uiState.update { it.copy(stopwatchSubtensionValue = action.value) }
            }
            is SniperUiAction.ApplyEstimatedSpeedToTarget -> {
                val speed = _uiState.value.estimatedTargetSpeedMps
                _uiState.update {
                    it.copy(
                        targetInput = it.targetInput.copy(
                            targetSpeedMps = speed,
                            targetHeadingDegrees = 90.0f
                        ),
                        showMovingTargetDialog = false
                    )
                }
                recalculateSolution()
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
        val geoWind = state.geographicWindDirectionDegrees
        val targetAzimuth = state.targetInput.azimuthHeadingDegrees
        val isLocked = state.isWindDirectionLocked || state.windReferenceMode == WindReferenceMode.COMPASS_NORTH

        val effectiveClock: Float
        if (isLocked) {
            val relDeg = ((geoWind - targetAzimuth) % 360f + 360f) % 360f
            val calculatedClock = (relDeg / 30f).let { if (it <= 0f) 12f else it }
            effectiveClock = calculatedClock
        } else {
            effectiveClock = state.windBracket.directionClockHour
        }

        val relAngleRad = Math.toRadians((effectiveClock * 30.0) % 360.0)
        val crosswindMps = (state.windBracket.speedAverageMps * kotlin.math.sin(relAngleRad)).toFloat()

        // Aerodynamic Jump: AJ (MIL) = 0.010 * W_cross * (1.5 / Sg) * TwistDir
        val sg = 1.5f // Nominal gyroscopic stability
        val twistDir = 1.0f // Right-hand twist
        val ajMil = 0.010f * crosswindMps * (1.5f / sg) * twistDir

        _uiState.update { current ->
            current.copy(
                windBracket = current.windBracket.copy(directionClockHour = effectiveClock),
                aerodynamicJumpMil = ajMil
            )
        }
        recalculateSolution()
    }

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
                        DataError.Network.NO_INTERNET -> "No internet connection"
                        DataError.Network.TIMEOUT -> "Weather fetch timed out"
                        else -> "Failed to sync weather"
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

    private fun recalculateSolution() {
        calculationJob?.cancel()
        calculationJob = viewModelScope.launch(defaultDispatcher) {
            delay(30)
            val state = _uiState.value
            val profile = state.activeProfile

            val solution = calculateSniperSolutionUseCase(
                profile = profile,
                zeroConditions = state.zeroConditions,
                currentAtmosphere = state.atmosphere,
                targetInput = state.targetInput,
                windBracket = state.windBracket
            )

            // Calculate solutions for all Range Card targets
            val updatedRangeCards = state.rangeCardTargets.map { target ->
                val cardSolution = calculateSniperSolutionUseCase(
                    profile = profile,
                    zeroConditions = state.zeroConditions,
                    currentAtmosphere = state.atmosphere,
                    targetInput = state.targetInput.copy(
                        distanceMeters = target.distanceMeters,
                        lookAngleDegrees = target.lookAngleDegrees
                    ),
                    windBracket = state.windBracket
                )
                target.copy(solution = cardSolution)
            }

            _uiState.update {
                it.copy(
                    solution = solution,
                    rangeCardTargets = updatedRangeCards
                )
            }
        }
    }
}
