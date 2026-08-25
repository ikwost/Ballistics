package com.eli.testai.ui.target

import com.eli.testai.core.model.BulletImpact
import com.eli.testai.core.model.PointF
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.UserSettings
import com.eli.testai.core.model.getOrNull
import com.eli.testai.domain.mapper.applyToCalibration
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.util.ShotGroupDomainFactory
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import java.util.UUID

internal data class TargetDomainCalculationResult(
    val targetImageUri: String?,
    val calibration: TargetCalibration,
    val groups: ImmutableList<ShotGroup>,
    val imageRotationDegrees: Float,
    val activeProfile: ShootingProfile? = null
)

internal class TargetDomainStateHolder(
    initialTargetImageUri: String?,
    activeProfileFlow: Flow<ShootingProfile?>,
    userSettingsFlow: Flow<UserSettings>,
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val rotateTargetImageUseCase: RotateTargetImageUseCase,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    val domainState: StateFlow<TargetDomainState>
        field = MutableStateFlow(TargetDomainState(targetImageUri = initialTargetImageUri))

    val domainCalculationsFlow: Flow<TargetDomainCalculationResult> = combine(
        domainState,
        activeProfileFlow,
        userSettingsFlow
    ) { domain, activeProfile, userSettings ->
        val resolvedCalibration = activeProfile?.applyToCalibration(domain.calibration)
            ?: userSettings.applyToCalibration(domain.calibration, hasActiveProfile = false)
        val calculatedGroups = domain.groups.map { group ->
            val res = calculateShotGroupUseCase(
                impacts = group.impacts,
                calibration = resolvedCalibration,
                aimPoint = group.aimPoint
            )
            group.copy(result = res.getOrNull())
        }
        TargetDomainCalculationResult(
            targetImageUri = domain.targetImageUri,
            calibration = resolvedCalibration,
            groups = calculatedGroups.toImmutableList(),
            imageRotationDegrees = domain.imageRotationDegrees,
            activeProfile = activeProfile
        )
    }
    .distinctUntilChanged()
    .flowOn(defaultDispatcher)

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
                groups = rotatedResult.groups.toImmutableList()
            )
        }
    }

    fun updateCalibration(updater: (TargetCalibration) -> TargetCalibration) {
        domainState.update { current ->
            current.copy(calibration = updater(current.calibration))
        }
    }

    fun addImpact(activeIdx: Int, offset: PointF) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx) {
                    val newImpact = BulletImpact(
                        id = UUID.randomUUID().toString(),
                        offset = offset
                    )
                    group.copy(impacts = (group.impacts + newImpact).toImmutableList())
                } else group
            }
            current.copy(groups = updatedGroups.toImmutableList())
        }
    }

    fun updateImpactOffset(activeIdx: Int, impactIdx: Int, offset: PointF) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx && impactIdx in group.impacts.indices) {
                    val updatedImpacts = group.impacts.toMutableList().apply {
                        this[impactIdx] = this[impactIdx].copy(offset = offset)
                    }
                    group.copy(impacts = updatedImpacts.toImmutableList())
                } else group
            }
            current.copy(groups = updatedGroups.toImmutableList())
        }
    }

    fun undoLastImpact(activeIdx: Int) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx && group.impacts.isNotEmpty()) {
                    group.copy(impacts = group.impacts.dropLast(1).toImmutableList())
                } else group
            }
            current.copy(groups = updatedGroups.toImmutableList())
        }
    }

    fun clearAllImpacts(activeIdx: Int) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx) {
                    group.copy(impacts = persistentListOf())
                } else group
            }
            current.copy(groups = updatedGroups.toImmutableList())
        }
    }

    fun setAimPoint(activeIdx: Int, point: PointF?) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx) group.copy(aimPoint = point) else group
            }
            current.copy(groups = updatedGroups.toImmutableList())
        }
    }

    fun clearAimPoint(activeIdx: Int) {
        setAimPoint(activeIdx, null)
    }

    fun updateActiveGroup(activeIdx: Int, updater: (ShotGroup) -> ShotGroup) {
        domainState.update { current ->
            val updatedGroups = current.groups.mapIndexed { idx, group ->
                if (idx == activeIdx) updater(group) else group
            }
            current.copy(groups = updatedGroups.toImmutableList())
        }
    }

    fun addGroup(activeGroupIndex: Int): Int {
        var newIdx = activeGroupIndex
        domainState.update { current ->
            val newGroup = ShotGroupDomainFactory.createNextGroup(current.groups.size)
            if (newGroup != null) {
                newIdx = current.groups.size
                current.copy(groups = (current.groups + newGroup).toImmutableList())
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
            groups = persistentListOf(ShotGroupDomainFactory.createInitialGroup())
        )
    }
}
