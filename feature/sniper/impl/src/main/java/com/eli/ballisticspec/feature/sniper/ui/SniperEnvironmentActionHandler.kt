package com.eli.ballisticspec.feature.sniper.ui

import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun SniperViewModel.handleEnvironmentAction(action: SniperUiAction): Boolean {
    when (action) {
        is SniperUiAction.UpdateWindDirection -> {
            val clockHour = WindClockMath.normalizeClockHour(action.clockHour) ?: return true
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
            return true
        }
        is SniperUiAction.AdjustWindSpeedStep -> {
            val currentAvg = _uiState.value.windBracket.speedAverageMps
            if (!currentAvg.isFinite() || !action.deltaMps.isFinite()) return true
            val newAvg = (currentAvg + action.deltaMps).coerceIn(0.0f, 35.0f)
            val newGust = (newAvg * 1.4f).coerceIn(0.0f, 50.0f)
            return handleEnvironmentAction(SniperUiAction.UpdateWindSpeed(averageMps = newAvg, gustMps = newGust))
        }
        is SniperUiAction.InvertWindDirection -> {
            val currentClock = _uiState.value.windBracket.directionClockHour
            val invertedClock = if (currentClock != null) {
                var h = currentClock + 6.0f
                while (h > 12.0f) h -= 12.0f
                if (h <= 0.0f) h = 12.0f
                h
            } else 6.0f
            return handleEnvironmentAction(SniperUiAction.UpdateWindDirection(invertedClock))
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
            return true
        }
        is SniperUiAction.ToggleSensorLock -> { _uiState.update { it.copy(isSensorLocked = action.locked) }; return true }
        is SniperUiAction.StartSensorStreaming -> { startSensorStreaming(); return true }
        is SniperUiAction.StopSensorStreaming -> { stopSensorStreaming(); return true }
        is SniperUiAction.FetchOnlineWeather -> { fetchOnlineWeather(); return true }
        is SniperUiAction.DismissWeatherError -> { _uiState.update { it.copy(weatherErrorMessage = null) }; return true }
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
            return true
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
            return true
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
            return true
        }
        is SniperUiAction.SelectReticle -> {
            val reticle = _uiState.value.reticleDefinitions.find { it.id == action.reticleId }
            if (reticle != null) updateStopwatchInputs { it.copy(selectedReticle = reticle) }
            return true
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
            return true
        }
        is SniperUiAction.SetDisplayMode -> { _uiState.update { it.copy(displayMode = action.mode) }; return true }
        is SniperUiAction.UpdateAzimuthHeading -> {
            if (!action.degrees.isFinite()) return true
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
            return true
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
            return true
        }
        is SniperUiAction.UpdateScopeMagnification -> {
            _uiState.update {
                val mag = action.magnification.coerceIn(1.0f, 60.0f)
                val updatedReticle = it.selectedReticle?.copy(currentMagnification = mag)
                it.copy(scopeMagnification = mag, selectedReticle = updatedReticle)
            }
            return true
        }
        is SniperUiAction.CycleReticleIllumination -> { _uiState.update { it.copy(reticleIlluminationMode = action.mode) }; return true }
        is SniperUiAction.SetMillingDialogVisible -> { _uiState.update { it.copy(showMillingDialog = action.visible) }; return true }
        is SniperUiAction.SetTruingDialogVisible -> { _uiState.update { it.copy(showTruingDialog = action.visible) }; return true }
        is SniperUiAction.SetMirageDialogVisible -> { _uiState.update { it.copy(showMirageDialog = action.visible) }; return true }
        is SniperUiAction.ToggleImpactMarker -> { _uiState.update { it.copy(showImpactMarker = !it.showImpactMarker) }; return true }
        is SniperUiAction.ToggleTargetSilhouette -> { _uiState.update { it.copy(showTargetSilhouette = !it.showTargetSilhouette) }; return true }
        is SniperUiAction.ToggleViewerExpanded -> { _uiState.update { it.copy(isViewerExpanded = !it.isViewerExpanded) }; return true }
        is SniperUiAction.SetViewerExpanded -> { _uiState.update { it.copy(isViewerExpanded = action.expanded) }; return true }
        is SniperUiAction.EditDensityAltitudeDraft -> { _uiState.update { it.copy(densityAltitudeRejection = null) }; return true }
        is SniperUiAction.ApplyDensityAltitude -> {
            if (densityAltitudeCoordinator.apply(action.daMeters, action.temperatureCelsius)) recalculateSolution()
            return true
        }
        is SniperUiAction.SetDensityAltitudeDialogVisible -> {
            _uiState.update { it.copy(showDensityAltitudeDialog = action.visible, densityAltitudeRejection = null) }
            return true
        }
        is SniperUiAction.SetWindReferenceMode -> {
            _uiState.update { it.copy(windReferenceMode = action.mode) }
            updateRelativeWindAndAerodynamicJump()
            return true
        }
        is SniperUiAction.SetWindDirectionLocked -> {
            _uiState.update { it.copy(isWindDirectionLocked = action.locked) }
            updateRelativeWindAndAerodynamicJump()
            return true
        }
        is SniperUiAction.UpdateGeographicWindDirection -> {
            _uiState.update { it.copy(geographicWindDirectionDegrees = action.degrees) }
            updateRelativeWindAndAerodynamicJump()
            return true
        }
        is SniperUiAction.SetMovingTargetDialogVisible -> { _uiState.update { it.copy(showMovingTargetDialog = action.visible) }; return true }
        is SniperUiAction.ToggleSubtensionRangeMode -> { _uiState.update { it.copy(isSubtensionRangeMode = !it.isSubtensionRangeMode) }; return true }
        is SniperUiAction.UpdateDialedTurret -> {
            _uiState.update {
                it.copy(dialedElevationMil = action.elevationMil, dialedWindageMil = action.windageMil)
            }
            return true
        }
        else -> return false
    }
}

internal fun SniperViewModel.updateRelativeWindAndAerodynamicJump(isMotionUpdate: Boolean = false) {
    val state = _uiState.value
    val effectiveClock = windClockForHeading(state, state.targetInput.azimuthHeadingDegrees)

    _uiState.update { current ->
        current.copy(
            windBracket = current.windBracket.copy(directionClockHour = effectiveClock)
        )
    }
    recalculateSolution(isMotionUpdate)
}

internal fun SniperViewModel.windClockForHeading(state: SniperUiState, azimuthDegrees: Float): Float {
    if (!state.isWindDirectionLocked && state.windReferenceMode != WindReferenceMode.COMPASS_NORTH) {
        return state.windBracket.directionClockHour
    }
    val relativeDegrees = ((state.geographicWindDirectionDegrees - azimuthDegrees) % 360f + 360f) % 360f
    return if (relativeDegrees == 0f) 12f else relativeDegrees / 30f
}

internal fun SniperViewModel.windForCard(
    state: SniperUiState,
    target: RangeCardTarget,
    baselineWind: WindBracket
) = state.windBracket.copy(
    speedAverageMps = target.windSpeedMps ?: baselineWind.speedAverageMps,
    speedGustMps = baselineWind.speedGustMps,
    directionClockHour = windClockForHeading(state, target.azimuthDegrees)
)

internal fun SniperViewModel.globalWindForHeading(state: SniperUiState) = globalWindBracket.copy(
    directionClockHour = if (state.isWindDirectionLocked || state.windReferenceMode == WindReferenceMode.COMPASS_NORTH) {
        windClockForHeading(state, state.targetInput.azimuthHeadingDegrees)
    } else state.windBracket.directionClockHour
)

internal fun SniperViewModel.fetchOnlineWeather() {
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
internal fun SniperViewModel.hasSameCalculationInputs(current: SniperUiState, requested: SniperUiState): Boolean {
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

internal fun SniperViewModel.startSensorStreaming() {
    if (sensorCollectionJob?.isActive == true) return
    var lastPressure = 0f
    var lastPitch = 0f
    var lastRoll = 0f
    var lastAzimuth = 0f

    sensorCollectionJob = viewModelScope.launch {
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
}

internal fun SniperViewModel.stopSensorStreaming() {
    sensorCollectionJob?.cancel()
    sensorCollectionJob = null
}

private fun angularDeltaDegrees(a: Float, b: Float): Float =
    abs(((a - b + 540f) % 360f + 360f) % 360f - 180f)
