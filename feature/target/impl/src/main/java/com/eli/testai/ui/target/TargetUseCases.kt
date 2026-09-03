package com.eli.testai.ui.target

import com.eli.testai.domain.usecase.AddTargetGroupUseCase
import com.eli.testai.domain.usecase.AddTargetImpactUseCase
import com.eli.testai.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetGunTypeUseCase
import com.eli.testai.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.testai.domain.usecase.ClearTargetImpactsUseCase
import com.eli.testai.domain.usecase.CropTargetDocumentUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ImportTargetImageUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.domain.usecase.SetTargetAimPointUseCase
import com.eli.testai.domain.usecase.UndoTargetImpactUseCase
import com.eli.testai.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.testai.domain.usecase.UpdateTargetImpactUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase
import com.eli.testai.domain.usecase.ValidateAnalysisModeTransitionUseCase

/**
 * Aggregates all Use Cases required by [TargetAnalysisViewModel].
 */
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
    val placeCalibrationPoint: com.eli.testai.domain.usecase.PlaceCalibrationPointUseCase = com.eli.testai.domain.usecase.PlaceCalibrationPointUseCase()
)
