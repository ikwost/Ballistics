package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions

enum class ReticleDisplayMode {
    RETICLE_VIEW,
    LARGE_DIAL_VIEW,
    RANGE_CARD_VIEW
}

data class SniperUiState(
    val activeProfile: ShootingProfile? = null,
    val targetInput: SniperTargetInput = SniperTargetInput(),
    val windBracket: WindBracket = WindBracket(),
    val atmosphere: AtmosphericConditions = AtmosphericConditions.standardSeaLevel(),
    val zeroConditions: ZeroConditions = ZeroConditions(),
    val solution: SniperFiringSolution? = null,
    val reticleDefinitions: List<ReticleDefinition> = emptyList(),
    val selectedReticle: ReticleDefinition? = null,
    val displayMode: ReticleDisplayMode = ReticleDisplayMode.RETICLE_VIEW,
    val isSensorLocked: Boolean = false,
    val isBarometerAvailable: Boolean = false,
    val isOrientationAvailable: Boolean = false,
    val isFetchingOnlineWeather: Boolean = false,
    val weatherErrorMessage: String? = null,

    // Phase 2: Multi-Target Cards & SFP Magnification
    val rangeCardTargets: List<RangeCardTarget> = emptyList(),
    val activeTargetId: String? = null,
    val scopeMagnification: Float = 10.0f,

    // Phase 3: Monte Carlo WEZ Simulation
    val wezSimulationResult: com.eli.ballisticspec.core.model.WezSimulationResult? = null,

    // Phase 4: Tactical UI, Night Vision & Units
    val isMetric: Boolean = false,
    val isNightVisionMode: Boolean = false,
    val reticleIlluminationMode: com.eli.ballisticspec.core.model.ReticleIlluminationMode = com.eli.ballisticspec.core.model.ReticleIlluminationMode.OFF,
    val stageTimerSecondsRemaining: Int? = null,
    val isStageTimerRunning: Boolean = false,

    // Phase 5: PRS Stage Targets, Truing, Milling & Telemetry
    val stageTargets: List<com.eli.ballisticspec.core.model.StageTarget> = listOf(
        com.eli.ballisticspec.core.model.StageTarget(id = "T1", name = "T1: 350m", distanceMeters = 350f),
        com.eli.ballisticspec.core.model.StageTarget(id = "T2", name = "T2: 500m", distanceMeters = 500f),
        com.eli.ballisticspec.core.model.StageTarget(id = "T3", name = "T3: 650m", distanceMeters = 650f)
    ),
    val activeStageTargetId: String? = "T2",
    val showMillingDialog: Boolean = false,
    val showTruingDialog: Boolean = false,
    val showMirageDialog: Boolean = false,
    val showImpactMarker: Boolean = true,
    val showTargetSilhouette: Boolean = true,
    val magneticDeclinationDegrees: Float = 0.0f,
    val isSimulatingShotTof: Boolean = false
)

sealed interface SniperUiAction {
    data class UpdateDistance(val distanceMeters: Float) : SniperUiAction
    data class AdjustDistanceStep(val deltaMeters: Float) : SniperUiAction
    data class UpdateLookAngle(val degrees: Float) : SniperUiAction
    data class UpdateCantAngle(val degrees: Float) : SniperUiAction
    data class UpdateAzimuthHeading(val degrees: Float) : SniperUiAction
    data class UpdateWindDirection(val clockHour: Float) : SniperUiAction
    data class UpdateWindSpeed(val averageMps: Float, val gustMps: Float) : SniperUiAction
    data class UpdateMovingTarget(val speedMps: Float, val headingDegrees: Float) : SniperUiAction
    data class UpdateScopeMagnification(val magnification: Float) : SniperUiAction
    data class ToggleSensorLock(val locked: Boolean) : SniperUiAction
    data object FetchOnlineWeather : SniperUiAction
    data object DismissWeatherError : SniperUiAction
    data class UpdateManualPressure(val hpa: Float) : SniperUiAction
    data class UpdateManualTemperature(val celsius: Float) : SniperUiAction
    data class UpdateManualHumidity(val percent: Float) : SniperUiAction
    data class SelectReticle(val reticleId: String) : SniperUiAction
    data object ToggleDisplayMode : SniperUiAction
    data class SetDisplayMode(val mode: ReticleDisplayMode) : SniperUiAction
    data class AddRangeCardTarget(val name: String, val distanceMeters: Float, val lookAngleDegrees: Float = 0f) : SniperUiAction
    data class SelectRangeCardTarget(val targetId: String) : SniperUiAction
    data class DeleteRangeCardTarget(val targetId: String) : SniperUiAction
    data class RunWezSimulation(
        val targetDimensions: com.eli.ballisticspec.core.model.TargetDimensions,
        val uncertainties: com.eli.ballisticspec.core.model.WezUncertainties
    ) : SniperUiAction
    data object ToggleNightVision : SniperUiAction
    data class CycleReticleIllumination(val mode: com.eli.ballisticspec.core.model.ReticleIlluminationMode) : SniperUiAction
    data object ToggleStageTimer : SniperUiAction
    data object ResetStageTimer : SniperUiAction

    // Phase 5 Actions
    data class SetMillingDialogVisible(val visible: Boolean) : SniperUiAction
    data class SetTruingDialogVisible(val visible: Boolean) : SniperUiAction
    data class SetMirageDialogVisible(val visible: Boolean) : SniperUiAction
    data object ToggleImpactMarker : SniperUiAction
    data object ToggleTargetSilhouette : SniperUiAction
    data class SelectStageTarget(val targetId: String) : SniperUiAction
    data class AddStageTarget(val target: com.eli.ballisticspec.core.model.StageTarget) : SniperUiAction
    data class ApplyTruedVelocity(val truedVelocityFps: Float, val saveToProfile: Boolean) : SniperUiAction
    data class ApplyTruedBc(val truedBc: Float, val saveToProfile: Boolean) : SniperUiAction
    data object TriggerShotSimulation : SniperUiAction
}
