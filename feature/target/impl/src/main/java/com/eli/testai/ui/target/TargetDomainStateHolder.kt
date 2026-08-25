package com.eli.testai.ui.target

import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.UserSettings
import com.eli.testai.core.model.getOrNull
import com.eli.testai.domain.mapper.applyToCalibration
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.util.ShotGroupDomainFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal data class TargetDomainCalculationResult(
    val targetImageUri: String?,
    val calibration: TargetCalibration,
    val groups: List<ShotGroup>,
    val imageRotationDegrees: Float
)

internal class TargetDomainStateHolder(
    initialTargetImageUri: String?,
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val rotateTargetImageUseCase: RotateTargetImageUseCase
) {
    val domainState: StateFlow<TargetDomainState>
        field = MutableStateFlow(TargetDomainState(targetImageUri = initialTargetImageUri))

    val domainCalculationsFlow: Flow<TargetDomainCalculationResult> = domainState
        .map { domain ->
            val calculatedGroups = domain.groups.map { group ->
                val res = calculateShotGroupUseCase(
                    impacts = group.impacts,
                    calibration = domain.calibration,
                    aimPoint = group.aimPoint
                )
                group.copy(result = res.getOrNull())
            }
            TargetDomainCalculationResult(
                targetImageUri = domain.targetImageUri,
                calibration = domain.calibration,
                groups = calculatedGroups,
                imageRotationDegrees = domain.imageRotationDegrees
            )
        }
        .distinctUntilChanged()

    fun applyProfile(profile: ShootingProfile) {
        domainState.update { current ->
            current.copy(calibration = profile.applyToCalibration(current.calibration))
        }
    }

    fun applyUserSettings(settings: UserSettings, hasActiveProfile: Boolean = false) {
        domainState.update { current ->
            current.copy(calibration = settings.applyToCalibration(current.calibration, hasActiveProfile))
        }
    }

    fun setTargetImageUri(uriString: String?) {
        domainState.update { current ->
            val isNewImage = current.targetImageUri != uriString
            if (isNewImage) {
                createResetDomainState(current.calibration).copy(
                    targetImageUri = uriString,
                    imageRotationDegrees = 0f
                )
            } else {
                current.copy(
                    targetImageUri = uriString,
                    imageRotationDegrees = 0f
                )
            }
        }
    }

    fun clearTargetImageUri() {
        domainState.update { current ->
            createResetDomainState(current.calibration).copy(
                targetImageUri = null,
                imageRotationDegrees = 0f
            )
        }
    }

    fun rotateTargetImage(canvasWidth: Float, canvasHeight: Float) {
        domainState.update { current ->
            val rotatedResult = rotateTargetImageUseCase(
                currentRotationDegrees = current.imageRotationDegrees,
                calibration = current.calibration,
                groups = current.groups,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight
            )
            current.copy(
                imageRotationDegrees = rotatedResult.newRotationDegrees,
                calibration = rotatedResult.calibration,
                groups = rotatedResult.groups
            )
        }
    }

    fun updateCalibration(updater: (TargetCalibration) -> TargetCalibration) {
        domainState.update { current ->
            current.copy(calibration = updater(current.calibration))
        }
    }

    fun updateActiveGroup(activeIdx: Int, updater: (ShotGroup) -> ShotGroup) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx) updater(group) else group
            }
            current.copy(groups = updatedGroups)
        }
    }

    fun updateAllGroups(updater: (Int, ShotGroup) -> ShotGroup) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed(updater)
            current.copy(groups = updatedGroups)
        }
    }

    fun addGroup(activeGroupIndex: Int): Int {
        var newIdx = activeGroupIndex
        domainState.update { current ->
            val newGroup = ShotGroupDomainFactory.createNextGroup(current.groups.size)
            if (newGroup != null) {
                newIdx = current.groups.size
                current.copy(groups = current.groups + newGroup)
            } else current
        }
        return newIdx
    }

    fun resetCalibration() {
        domainState.update { current ->
            createResetDomainState(current.calibration).copy(
                targetImageUri = current.targetImageUri,
                imageRotationDegrees = current.imageRotationDegrees
            )
        }
    }

    private fun createResetDomainState(existingCalibration: TargetCalibration): TargetDomainState {
        val resetCal = existingCalibration.copy(
            referenceP1 = null,
            referenceP2 = null,
            aimPoint = null
        )
        return TargetDomainState(
            calibration = resetCal,
            groups = listOf(ShotGroupDomainFactory.createInitialGroup())
        )
    }
}
