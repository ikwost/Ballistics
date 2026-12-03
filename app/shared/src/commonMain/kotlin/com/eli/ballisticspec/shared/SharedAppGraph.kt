package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase
import com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
import com.eli.ballisticspec.domain.usecase.CalculateWezDistanceCurveUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetGunTypeUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetVelocityUnitUseCase
import com.eli.ballisticspec.domain.usecase.CleanUpTempImageUseCase
import com.eli.ballisticspec.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ClearTargetImpactsUseCase
import com.eli.ballisticspec.domain.usecase.CropTargetDocumentUseCase
import com.eli.ballisticspec.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.FormatShotTimerReportUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.GetProfileByIdUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.GetShotTimerSessionByIdUseCase
import com.eli.ballisticspec.domain.usecase.ImportTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.PlaceCalibrationPointUseCase
import com.eli.ballisticspec.domain.usecase.PrepareProfileDraftUseCase
import com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.SaveTargetSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUnitPreferencesUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ValidateAnalysisModeTransitionUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.domain.usecase.calibration.CalculateSightScaleFactorUseCase
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import com.eli.ballisticspec.shottimer.service.ShotTimerController

/**
 * Platform-neutral KMP entry point exposing shared repositories, hardware ports, and domain use cases.
 */
interface SharedAppGraph {
    val targetRepository: TargetRepository
    val shotTimerRepository: ShotTimerRepository
    val sectorRepository: SectorRepository
    val userSettingsRepository: UserSettingsRepository
    val appearancePreferencesRepository: AppearancePreferencesRepository
    val weatherRepository: WeatherRepository
    val activeSessionRepository: ActiveSessionRepository

    val blePeripheralRepository: BlePeripheralRepository
    val deviceSensorRepository: DeviceSensorRepository
    val documentScannerEngine: DocumentScannerEngine
    val imageAcquisitionRepository: ImageAcquisitionRepository
    val imageFileRepository: ImageFileRepository
    val shotTimerController: ShotTimerController

    val setAppearancePreferenceUseCase: SetAppearancePreferenceUseCase

    val addTargetGroupUseCase: AddTargetGroupUseCase
    val addTargetImpactUseCase: AddTargetImpactUseCase
    val applyUnitSystemPresetUseCase: ApplyUnitSystemPresetUseCase
    val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase
    val calculateHitFactorUseCase: CalculateHitFactorUseCase
    val calculateRiserSightHeightUseCase: CalculateRiserSightHeightUseCase
    val calculateShotGroupUseCase: CalculateShotGroupUseCase
    val calculateShotSplitsUseCase: CalculateShotSplitsUseCase
    val calculateSightScaleFactorUseCase: CalculateSightScaleFactorUseCase
    val calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase
    val calculateTacticalBreakEvenUseCase: CalculateTacticalBreakEvenUseCase
    val calculateWezDistanceCurveUseCase: CalculateWezDistanceCurveUseCase
    val changeTargetDistanceUnitUseCase: ChangeTargetDistanceUnitUseCase
    val changeTargetGunTypeUseCase: ChangeTargetGunTypeUseCase
    val changeTargetMeasurementUnitUseCase: ChangeTargetMeasurementUnitUseCase
    val changeTargetTurretIncrementUseCase: ChangeTargetTurretIncrementUseCase
    val changeTargetVelocityUnitUseCase: ChangeTargetVelocityUnitUseCase
    val cleanUpTempImageUseCase: CleanUpTempImageUseCase
    val clearShotTimerDraftUseCase: ClearShotTimerDraftUseCase
    val clearTargetImpactsUseCase: ClearTargetImpactsUseCase
    val cropTargetDocumentUseCase: CropTargetDocumentUseCase
    val deleteFavoriteProfileUseCase: DeleteFavoriteProfileUseCase
    val deleteShotTimerSessionUseCase: DeleteShotTimerSessionUseCase
    val fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase
    val formatShotTimerReportUseCase: FormatShotTimerReportUseCase
    val getFavoritesUseCase: GetFavoritesUseCase
    val getProfileByIdUseCase: GetProfileByIdUseCase
    val getReticleDefinitionsUseCase: GetReticleDefinitionsUseCase
    val getShootingProfilesUseCase: GetShootingProfilesUseCase
    val getShotTimerSessionByIdUseCase: GetShotTimerSessionByIdUseCase
    val importTargetImageUseCase: ImportTargetImageUseCase
    val observeActiveCalibrationUseCase: ObserveActiveCalibrationUseCase
    val observeActiveProfileUseCase: ObserveActiveProfileUseCase
    val observeLatestShotTimerDraftUseCase: ObserveLatestShotTimerDraftUseCase
    val observeShotTimerSessionsUseCase: ObserveShotTimerSessionsUseCase
    val observeUserSettingsUseCase: ObserveUserSettingsUseCase
    val placeCalibrationPointUseCase: PlaceCalibrationPointUseCase
    val prepareProfileDraftUseCase: PrepareProfileDraftUseCase
    val resetActiveCalibrationUseCase: ResetActiveCalibrationUseCase
    val resetUserSettingsUseCase: ResetUserSettingsUseCase
    val resolveBallisticTrajectoryParamsUseCase: ResolveBallisticTrajectoryParamsUseCase
    val rotateTargetImageUseCase: RotateTargetImageUseCase
    val saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase
    val saveShotTimerDraftUseCase: SaveShotTimerDraftUseCase
    val saveShotTimerSessionUseCase: SaveShotTimerSessionUseCase
    val saveTargetSessionUseCase: SaveTargetSessionUseCase
    val selectActiveProfileUseCase: SelectActiveProfileUseCase
    val setTargetAimPointUseCase: SetTargetAimPointUseCase
    val simulateWezHitProbabilityUseCase: SimulateWezHitProbabilityUseCase
    val undoTargetImpactUseCase: UndoTargetImpactUseCase
    val updateActiveCalibrationUseCase: UpdateActiveCalibrationUseCase
    val updateTargetImpactUseCase: UpdateTargetImpactUseCase
    val updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    val updateUserSettingsUseCase: UpdateUserSettingsUseCase
    val validateAnalysisModeTransitionUseCase: ValidateAnalysisModeTransitionUseCase
    val validateProfileInputUseCase: ValidateProfileInputUseCase
    val validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase
}
