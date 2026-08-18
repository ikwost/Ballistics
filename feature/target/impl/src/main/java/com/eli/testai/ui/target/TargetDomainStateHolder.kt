package com.eli.testai.ui.target

import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.getOrNull
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

internal class TargetDomainStateHolder(
    initialTargetImageUri: String?,
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val rotateTargetImageUseCase: RotateTargetImageUseCase
) {
    private val _domainState = MutableStateFlow(TargetDomainState(targetImageUri = initialTargetImageUri))
    val domainState: StateFlow<TargetDomainState> = _domainState.asStateFlow()

    val calculatedGroupsFlow: Flow<List<ShotGroup>> = _domainState
        .map { domain ->
            domain.groups.map { group ->
                val res = calculateShotGroupUseCase(
                    impacts = group.impacts,
                    calibration = domain.calibration,
                    aimPoint = group.aimPoint
                )
                group.copy(result = res.getOrNull())
            }
        }
        .distinctUntilChanged()

    fun applyProfile(profile: ShootingProfile) {
        val matchedCaliber = CaliberPreset.entries.find { it.displayName == profile.caliberName }
            ?: CaliberPreset.default()
        val matchedTurret = TurretIncrement.entries.find { it.name == profile.turretIncrementName }
            ?: TurretIncrement.MOA_QUARTER
        val matchedUnit = MeasurementUnit.entries.find { it.name == profile.unitSymbol }
            ?: MeasurementUnit.INCHES

        _domainState.update { current ->
            val updatedCalibration = current.calibration.copy(
                distanceValue = profile.distanceYards,
                caliber = matchedCaliber,
                turretIncrement = matchedTurret,
                unit = matchedUnit,
                metadata = current.calibration.metadata.copy(
                    rifleName = profile.title,
                    bulletGrain = profile.bulletGrain,
                    velocityFps = profile.velocityFps,
                    ballisticCoefficient = profile.ballisticCoefficient
                )
            )
            current.copy(calibration = updatedCalibration)
        }
    }

    fun setTargetImageUri(uriString: String?) {
        _domainState.update { current ->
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
        _domainState.update { current ->
            createResetDomainState(current.calibration).copy(
                targetImageUri = null,
                imageRotationDegrees = 0f
            )
        }
    }

    fun rotateTargetImage(canvasWidth: Float, canvasHeight: Float) {
        _domainState.update { current ->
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
        _domainState.update { current ->
            current.copy(calibration = updater(current.calibration))
        }
    }

    fun updateActiveGroup(activeIdx: Int, updater: (ShotGroup) -> ShotGroup) {
        _domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx) updater(group) else group
            }
            current.copy(groups = updatedGroups)
        }
    }

    fun updateAllGroups(updater: (Int, ShotGroup) -> ShotGroup) {
        _domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed(updater)
            current.copy(groups = updatedGroups)
        }
    }

    fun addGroup(activeGroupIndex: Int): Int {
        var newIdx = activeGroupIndex
        _domainState.update { current ->
            if (current.groups.size < 5) {
                val newIndex = current.groups.size
                newIdx = newIndex
                val newGroup = ShotGroup(
                    id = UUID.randomUUID().toString(),
                    name = generateGroupLabel(newIndex),
                    colorHex = GROUP_COLORS[newIndex % GROUP_COLORS.size],
                    aimPoint = null,
                    impacts = emptyList()
                )
                current.copy(groups = current.groups + newGroup)
            } else current
        }
        return newIdx
    }

    fun resetCalibration() {
        _domainState.update { current ->
            createResetDomainState(current.calibration).copy(
                targetImageUri = current.targetImageUri,
                imageRotationDegrees = current.imageRotationDegrees
            )
        }
    }

    private fun generateGroupLabel(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            val rem = n % 26
            sb.append(('A' + rem))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun createResetDomainState(existingCalibration: TargetCalibration): TargetDomainState {
        val resetCal = existingCalibration.copy(
            referenceP1 = null,
            referenceP2 = null,
            aimPoint = null
        )
        val initialGroup = ShotGroup(
            id = UUID.randomUUID().toString(),
            name = "A",
            colorHex = GROUP_COLORS[0],
            aimPoint = null,
            impacts = emptyList()
        )
        return TargetDomainState(
            calibration = resetCal,
            groups = listOf(initialGroup)
        )
    }
}
