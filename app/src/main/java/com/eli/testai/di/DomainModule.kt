package com.eli.testai.di

import com.eli.testai.domain.usecase.AddTargetGroupUseCase
import com.eli.testai.domain.usecase.AddTargetImpactUseCase
import com.eli.testai.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.CalculateHitFactorUseCase
import com.eli.testai.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import com.eli.testai.domain.usecase.CalculateTacticalBreakEvenUseCase
import com.eli.testai.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetGunTypeUseCase
import com.eli.testai.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.testai.domain.usecase.ChangeTargetVelocityUnitUseCase
import com.eli.testai.domain.usecase.CleanUpTempImageUseCase
import com.eli.testai.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.testai.domain.usecase.ClearTargetImpactsUseCase
import com.eli.testai.domain.usecase.CropTargetDocumentUseCase
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.testai.domain.usecase.FormatShotTimerReportUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.GetProfileByIdUseCase
import com.eli.testai.domain.usecase.PlaceCalibrationPointUseCase
import com.eli.testai.domain.usecase.PrepareProfileDraftUseCase
import com.eli.testai.domain.usecase.ResolveBallisticTrajectoryParamsUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.GetShotTimerSessionByIdUseCase
import com.eli.testai.domain.usecase.ImportTargetImageUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.testai.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ResetUserSettingsUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.testai.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.domain.usecase.SetTargetAimPointUseCase
import com.eli.testai.domain.usecase.UndoTargetImpactUseCase
import com.eli.testai.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.testai.domain.usecase.UpdateTargetImpactUseCase
import com.eli.testai.domain.usecase.UpdateUnitPreferencesUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase
import com.eli.testai.domain.usecase.ValidateAnalysisModeTransitionUseCase
import com.eli.testai.domain.usecase.validation.ValidateProfileInputUseCase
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
