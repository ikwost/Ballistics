package com.eli.ballisticspec.di

import com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase
import com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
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
import com.eli.ballisticspec.domain.usecase.FormatShotTimerReportUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.GetProfileByIdUseCase
import com.eli.ballisticspec.domain.usecase.PlaceCalibrationPointUseCase
import com.eli.ballisticspec.domain.usecase.PrepareProfileDraftUseCase
import com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.GetShotTimerSessionByIdUseCase
import com.eli.ballisticspec.domain.usecase.ImportTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.SaveTargetSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase
import com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUnitPreferencesUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ValidateAnalysisModeTransitionUseCase
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val domainModule = module {
    single { CalculateBallisticTrajectoryUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    single { CalculateShotGroupUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    singleOf(::DeleteFavoriteProfileUseCase)
    singleOf(::GetFavoritesUseCase)
    singleOf(::RotateTargetImageUseCase)
    singleOf(::SaveFavoriteProfileUseCase)
    singleOf(::SelectActiveProfileUseCase)
    singleOf(::ValidateProfileInputUseCase)
    singleOf(::ObserveActiveProfileUseCase)
    singleOf(::GetProfileByIdUseCase)
    singleOf(::CleanUpTempImageUseCase)
    singleOf(::ObserveUserSettingsUseCase)
    singleOf(::UpdateUserSettingsUseCase)
    singleOf(::ResetUserSettingsUseCase)
    singleOf(::GetShootingProfilesUseCase)
    singleOf(::SaveTargetSessionUseCase)
    singleOf(::ObserveActiveCalibrationUseCase)
    singleOf(::UpdateActiveCalibrationUseCase)
    singleOf(::ResetActiveCalibrationUseCase)
    singleOf(::UpdateUnitPreferencesUseCase)
    singleOf(::ApplyUnitSystemPresetUseCase)
    singleOf(::ChangeTargetVelocityUnitUseCase)
    singleOf(::ChangeTargetMeasurementUnitUseCase)
    singleOf(::ChangeTargetDistanceUnitUseCase)
    singleOf(::ValidateAnalysisModeTransitionUseCase)
    singleOf(::ChangeTargetTurretIncrementUseCase)
    single { CropTargetDocumentUseCase(scannerEngine = get(), ioDispatcher = get(named("IoDispatcher"))) }
    singleOf(::CalculateRiserSightHeightUseCase)
    singleOf(::ChangeTargetGunTypeUseCase)
    singleOf(::AddTargetImpactUseCase)
    singleOf(::UpdateTargetImpactUseCase)
    singleOf(::UndoTargetImpactUseCase)
    singleOf(::ClearTargetImpactsUseCase)
    singleOf(::SetTargetAimPointUseCase)
    singleOf(::AddTargetGroupUseCase)
    single { ImportTargetImageUseCase(imageFileRepository = get(), ioDispatcher = get(named("IoDispatcher"))) }
    singleOf(::ObserveShotTimerSessionsUseCase)
    singleOf(::GetShotTimerSessionByIdUseCase)
    singleOf(::SaveShotTimerSessionUseCase)
    singleOf(::DeleteShotTimerSessionUseCase)
    singleOf(::SaveShotTimerDraftUseCase)
    singleOf(::ObserveLatestShotTimerDraftUseCase)
    singleOf(::ClearShotTimerDraftUseCase)
    singleOf(::CalculateShotSplitsUseCase)
    singleOf(::CalculateHitFactorUseCase)
    singleOf(::CalculateTacticalBreakEvenUseCase)
    singleOf(::PlaceCalibrationPointUseCase)
    singleOf(::ResolveBallisticTrajectoryParamsUseCase)
    singleOf(::PrepareProfileDraftUseCase)
    singleOf(::FormatShotTimerReportUseCase)
}
