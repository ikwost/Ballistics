package com.eli.ballisticspec.ui.target

import com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase
import com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetGunTypeUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.ClearTargetImpactsUseCase
import com.eli.ballisticspec.domain.usecase.CropTargetDocumentUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.ImportTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SaveTargetSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase
import com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ValidateAnalysisModeTransitionUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Aggregates all Use Cases required by [TargetAnalysisViewModel].
 */
@SingleIn(AppScope::class)
@Inject
data class TargetUseCases(
    val calculateShotGroup: CalculateShotGroupUseCase,
    val rotateTargetImage: RotateTargetImageUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val getShootingProfiles: GetShootingProfilesUseCase,
    val selectActiveProfile: SelectActiveProfileUseCase,
    val saveTargetSession: SaveTargetSessionUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val updateUserSettings: UpdateUserSettingsUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase,
    val updateActiveCalibration: UpdateActiveCalibrationUseCase,
    val resetActiveCalibration: ResetActiveCalibrationUseCase,
    val changeTargetMeasurementUnit: ChangeTargetMeasurementUnitUseCase,
    val changeTargetDistanceUnit: ChangeTargetDistanceUnitUseCase,
    val validateAnalysisModeTransition: ValidateAnalysisModeTransitionUseCase,
    val changeTargetTurretIncrement: ChangeTargetTurretIncrementUseCase,
    val cropTargetDocument: CropTargetDocumentUseCase,
    val calculateRiserSightHeight: CalculateRiserSightHeightUseCase,
    val changeTargetGunType: ChangeTargetGunTypeUseCase,
    val addTargetImpact: AddTargetImpactUseCase,
    val updateTargetImpact: UpdateTargetImpactUseCase,
    val undoTargetImpact: UndoTargetImpactUseCase,
    val clearTargetImpacts: ClearTargetImpactsUseCase,
    val setTargetAimPoint: SetTargetAimPointUseCase,
    val addTargetGroup: AddTargetGroupUseCase,
    val importTargetImage: ImportTargetImageUseCase,
    val placeCalibrationPoint: com.eli.ballisticspec.domain.usecase.PlaceCalibrationPointUseCase = com.eli.ballisticspec.domain.usecase.PlaceCalibrationPointUseCase()
)
