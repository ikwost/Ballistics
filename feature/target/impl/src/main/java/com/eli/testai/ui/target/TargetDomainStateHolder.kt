package com.eli.testai.ui.target

import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.model.getOrNull
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

internal data class TargetDomainCalculationResult(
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

    val calculatedGroupsFlow: Flow<List<ShotGroup>> = domainState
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

    val domainCalculationsFlow: Flow<TargetDomainCalculationResult> = combine(
        domainState,
        calculatedGroupsFlow
    ) { domain, calculatedGroups ->
        TargetDomainCalculationResult(
            calibration = domain.calibration,
            groups = calculatedGroups,
            imageRotationDegrees = domain.imageRotationDegrees
        )
    }.distinctUntilChanged()

    fun applyProfile(profile: ShootingProfile) {
        val matchedGunType = GunTypePreset.fromValue(profile.gunTypeName)
        val matchedCaliber = CaliberPreset.fromValue(profile.caliberName)
        val matchedTurret = TurretIncrement.fromString(profile.turretIncrementName)
        val matchedUnit = MeasurementUnit.fromValue(profile.unitSymbol)
        val matchedDistanceUnit = DistanceUnit.fromValue(profile.distanceUnitName)

        domainState.update { current ->
            val updatedCalibration = current.calibration.copy(
                gunType = matchedGunType,
                caliber = matchedCaliber,
                turretIncrement = matchedTurret,
                unit = matchedUnit,
                distanceUnit = matchedDistanceUnit,
                distanceValue = profile.distanceYards,
                zeroDistanceValue = profile.zeroDistanceYards,
                riserHeightInches = profile.riserHeightInches,
                metadata = current.calibration.metadata.copy(
                    rifleName = profile.title,
                    bulletGrain = profile.bulletGrain,
                    velocityFps = profile.velocityFps,
                    ballisticCoefficient = profile.ballisticCoefficient,
                    weatherNotes = profile.notes
                )
            )
            current.copy(calibration = updatedCalibration)
        }
    }

    fun applyUserSettings(settings: com.eli.testai.core.model.UserSettings) {
        domainState.update { current ->
            val updated = current.calibration.copy(
                unit = settings.scaleUnit,
                distanceUnit = settings.distanceUnit,
                turretIncrement = settings.turretIncrement
            )
            current.copy(calibration = updated)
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
            if (current.groups.size < 5) {
                val newIndex = current.groups.size
                newIdx = newIndex
                val newGroup = ShotGroup(
                    id = UUID.randomUUID().toString(),
                    name = generateGroupLabel(newIndex),
                    colorHex = GROUP_COLORS[newIndex % GROUP_COLORS.size],
                    aimPoint = null,
                    impacts = kotlinx.collections.immutable.persistentListOf()
                )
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
            impacts = kotlinx.collections.immutable.persistentListOf()
        )
        return TargetDomainState(
            calibration = resetCal,
            groups = listOf(initialGroup)
        )
    }
}
