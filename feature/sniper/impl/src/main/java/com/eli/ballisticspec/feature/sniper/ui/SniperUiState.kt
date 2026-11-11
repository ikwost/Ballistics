package com.eli.ballisticspec.feature.sniper.ui

import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.model.ZeroConditions
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

enum class ReticleDisplayMode {
    RETICLE_VIEW,
    LARGE_DIAL_VIEW,
    RANGE_CARD_VIEW
}

enum class DataProvenance {
    MANUAL_INPUT,
    INTERNET_WEATHER,
    DEVICE_BLE,
    PHONE_SENSOR,
    CALCULATED_TOOL;

    companion object {
        val BLE_PERIPHERAL: DataProvenance get() = DEVICE_BLE
    }
}

typealias WindReferenceMode = com.eli.ballisticspec.core.model.WindReferenceMode

enum class DensityAltitudeRejection { InvalidInput, InvalidHumidity, UnsupportedCombination }

@Immutable
data class SniperUiState(
    val activeProfile: ShootingProfile? = null,
    val targetInput: SniperTargetInput = SniperTargetInput(),
    val windBracket: WindBracket = WindBracket(),
    val atmosphere: AtmosphericConditions = AtmosphericConditions.standardSeaLevel(),
    val zeroConditions: ZeroConditions = ZeroConditions(),
    val solution: SniperFiringSolution? = null,
    val staleSolution: SniperFiringSolution? = null,
    val isCalculatingSolution: Boolean = false,
    val reticleDefinitions: List<ReticleDefinition> = persistentListOf(),
    val selectedReticle: ReticleDefinition? = null,
    val displayMode: ReticleDisplayMode = ReticleDisplayMode.RETICLE_VIEW,
    val isSensorLocked: Boolean = false,
    val isBarometerAvailable: Boolean = false,
    val isOrientationAvailable: Boolean = false,
    val isFetchingOnlineWeather: Boolean = false,
    val weatherErrorMessage: UiText? = null,

    // Phase 2: Multi-Target Cards & SFP Magnification
    val rangeCardTargets: List<RangeCardTarget> = persistentListOf(),
    val activeTargetId: String? = null,
    val scopeMagnification: Float = 10.0f,

    // Phase 3: Monte Carlo WEZ Simulation
    val wezSimulationResult: com.eli.ballisticspec.core.model.WezSimulationResult? = null,

    // Phase 4: Tactical UI, Night Vision & Units
    val isMetric: Boolean = false,
    val energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS,
    val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    val pressureUnit: PressureUnit = PressureUnit.INCHES_OF_MERCURY,
    val altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    val isNightVisionMode: Boolean = false,
    val reticleIlluminationMode: com.eli.ballisticspec.core.model.ReticleIlluminationMode = com.eli.ballisticspec.core.model.ReticleIlluminationMode.OFF,
    val stageTimerSecondsRemaining: Int? = null,
    val isStageTimerRunning: Boolean = false,

    // Phase 5: PRS Stage Targets, Truing, Milling & Telemetry
    val stageTargets: List<com.eli.ballisticspec.core.model.StageTarget> = persistentListOf(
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
    val isSimulatingShotTof: Boolean = false,

    // Master Plan 2: Tactical HUD & Reticle System
    val isViewerExpanded: Boolean = false,
    val temperatureProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    val pressureProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    val humidityProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    val windProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    val windReferenceMode: WindReferenceMode = WindReferenceMode.DIRECTION_OF_FIRE,
    val isWindDirectionLocked: Boolean = false,
    val geographicWindDirectionDegrees: Float = 0.0f,
    val aerodynamicJumpMil: Float = 0.0f,
    val isStopwatchRunning: Boolean = false,
    val stopwatchElapsedSeconds: Float = 0.0f,
    val stopwatchSubtensionValue: Float = 1.0f,
    val estimatedTargetSpeedMps: Float = 0.0f,
    val isSubtensionRangeMode: Boolean = false,
    val dialedElevationMil: Float = 0.0f,
    val dialedWindageMil: Float = 0.0f,
    val showDensityAltitudeDialog: Boolean = false,
    val densityAltitudeRejection: DensityAltitudeRejection? = null,
    val showMovingTargetDialog: Boolean = false
) {
    val displaySolution: SniperFiringSolution?
        get() = solution ?: staleSolution

    val immutableReticleDefinitions: ImmutableList<ReticleDefinition>
        get() = reticleDefinitions as? ImmutableList<ReticleDefinition> ?: reticleDefinitions.toImmutableList()

    val immutableRangeCardTargets: ImmutableList<RangeCardTarget>
        get() = rangeCardTargets as? ImmutableList<RangeCardTarget> ?: rangeCardTargets.toImmutableList()

    val immutableStageTargets: ImmutableList<com.eli.ballisticspec.core.model.StageTarget>
        get() = stageTargets as? ImmutableList<com.eli.ballisticspec.core.model.StageTarget> ?: stageTargets.toImmutableList()
}

sealed interface SniperUiAction {
    data class UpdateDistance(val distanceMeters: Float) : SniperUiAction
    data class AdjustDistanceStep(val deltaMeters: Float) : SniperUiAction
    data class AdjustWindSpeedStep(val deltaMps: Float) : SniperUiAction
    object InvertWindDirection : SniperUiAction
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
    data class LoadMatchStageTargets(val targets: List<com.eli.ballisticspec.core.model.TargetEntry>) : SniperUiAction
    data class ApplyTruedVelocity(val truedVelocityFps: Float, val saveToProfile: Boolean) : SniperUiAction
    data class ApplyTruedBc(val truedBc: Float, val saveToProfile: Boolean) : SniperUiAction
    data object TriggerShotSimulation : SniperUiAction

    // Master Plan 2 Actions
    data object ToggleViewerExpanded : SniperUiAction
    data class SetViewerExpanded(val expanded: Boolean) : SniperUiAction
    data object EditDensityAltitudeDraft : SniperUiAction
    data class ApplyDensityAltitude(val daMeters: Float, val temperatureCelsius: Float) : SniperUiAction
    data class SetDensityAltitudeDialogVisible(val visible: Boolean) : SniperUiAction
    data class SetWindReferenceMode(val mode: WindReferenceMode) : SniperUiAction
    data class SetWindDirectionLocked(val locked: Boolean) : SniperUiAction
    data class UpdateGeographicWindDirection(val degrees: Float) : SniperUiAction
    data object ToggleStopwatch : SniperUiAction
    data object ResetStopwatch : SniperUiAction
    data class UpdateStopwatchSubtension(val value: Float) : SniperUiAction
    data object ApplyEstimatedSpeedToTarget : SniperUiAction
    data class SetMovingTargetDialogVisible(val visible: Boolean) : SniperUiAction
    data object ToggleSubtensionRangeMode : SniperUiAction
    data class UpdateDialedTurret(val elevationMil: Float, val windageMil: Float) : SniperUiAction
}
