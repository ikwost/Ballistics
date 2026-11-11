package com.eli.ballisticspec.ui.target

import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.getOrNull
import com.eli.ballisticspec.domain.mapper.applyToCalibration
import com.eli.ballisticspec.domain.mapper.withDisplayUnits
import com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase
import com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.ClearTargetImpactsUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase
import com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase
import com.eli.ballisticspec.domain.util.ShotGroupDomainFactory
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

private data class TargetUnitPreferencesSnapshot(
    val scaleUnit: MeasurementUnit,
    val distanceUnit: DistanceUnit,
    val velocityUnit: VelocityUnit,
    val turretIncrement: TurretIncrement
)

internal data class TargetDomainCalculationResult(
    val targetImageUri: String?,
    val calibration: TargetCalibration,
    val groups: ImmutableList<ShotGroup>,
    val imageRotationDegrees: Float,
    val aspectRatio: Float = 1.0f,
    val activeProfile: ShootingProfile? = null
)

internal class TargetDomainStateHolder(
    initialTargetImageUri: String?,
    activeProfileFlow: Flow<ShootingProfile?>,
    userSettingsFlow: Flow<UserSettings>,
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val rotateTargetImageUseCase: RotateTargetImageUseCase,
    private val addTargetImpactUseCase: AddTargetImpactUseCase = AddTargetImpactUseCase(),
    private val updateTargetImpactUseCase: UpdateTargetImpactUseCase = UpdateTargetImpactUseCase(),
    private val undoTargetImpactUseCase: UndoTargetImpactUseCase = UndoTargetImpactUseCase(),
    private val clearTargetImpactsUseCase: ClearTargetImpactsUseCase = ClearTargetImpactsUseCase(),
    private val setTargetAimPointUseCase: SetTargetAimPointUseCase = SetTargetAimPointUseCase(),
    private val addTargetGroupUseCase: AddTargetGroupUseCase = AddTargetGroupUseCase(),
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    @Volatile
    private var lastAppliedProfile: ShootingProfile? = null

    @Volatile
    private var lastUnitSettings: TargetUnitPreferencesSnapshot? = null

    @Volatile
    var sessionEpoch: Long = 0L
        private set

    fun nextSessionEpoch(): Long = ++sessionEpoch

    val domainState: StateFlow<TargetDomainState>
        field = MutableStateFlow(TargetDomainState(targetImageUri = initialTargetImageUri))

    private val unitSettingsFlow: Flow<TargetUnitPreferencesSnapshot> = userSettingsFlow
        .map { settings ->
            TargetUnitPreferencesSnapshot(
                scaleUnit = settings.scaleUnit,
                distanceUnit = settings.distanceUnit,
                velocityUnit = settings.velocityUnit,
                turretIncrement = settings.turretIncrement
            )
        }
        .distinctUntilChanged()

    private val syncedActiveProfileFlow: Flow<ShootingProfile?> = activeProfileFlow.onEach { activeProfile ->
        if (activeProfile != null) {
            if (activeProfile != lastAppliedProfile) {
                domainState.update { current ->
                    current.copy(calibration = activeProfile.applyToCalibration(current.calibration))
                }
                lastAppliedProfile = activeProfile
            }
        } else {
            lastAppliedProfile = null
        }
    }

    val domainCalculationsFlow: Flow<TargetDomainCalculationResult> = combine(
        domainState,
        syncedActiveProfileFlow,
        unitSettingsFlow
    ) { domain, activeProfile, unitSettings ->
        lastUnitSettings = unitSettings
        val baseCalibration = if (activeProfile != null) {
            if (activeProfile != lastAppliedProfile) {
                activeProfile.applyToCalibration(domain.calibration)
            } else {
                domain.calibration.withDisplayUnits(
                    unitSettings.scaleUnit,
                    unitSettings.distanceUnit,
                    unitSettings.velocityUnit,
                    unitSettings.turretIncrement
                )
            }
        } else {
            domain.calibration.withDisplayUnits(
                unitSettings.scaleUnit,
                unitSettings.distanceUnit,
                unitSettings.velocityUnit,
                unitSettings.turretIncrement
            )
        }

        val calculatedGroups = domain.groups.map { group ->
            val res = calculateShotGroupUseCase(
                impacts = group.impacts,
                calibration = baseCalibration,
                aimPoint = group.aimPoint,
                aspectRatio = domain.aspectRatio
            )
            group.copy(result = res.getOrNull())
        }
        TargetDomainCalculationResult(
            targetImageUri = domain.targetImageUri,
            calibration = baseCalibration,
            groups = calculatedGroups.toImmutableList(),
            imageRotationDegrees = domain.imageRotationDegrees,
            aspectRatio = domain.aspectRatio,
            activeProfile = activeProfile
        )
    }
    .distinctUntilChanged()
    .flowOn(defaultDispatcher)

    fun setImageAspectRatio(aspectRatio: Float) {
        if (aspectRatio >= 0.005f && !aspectRatio.isNaN() && !aspectRatio.isInfinite()) {
            domainState.update { current ->
                if (current.aspectRatio != aspectRatio) {
                    current.copy(aspectRatio = aspectRatio)
                } else current
            }
        }
    }

    /** Accepted byte-for-byte persistence changes location without reinitializing the image. */
    internal fun promoteTargetImageCopy(uriString: String) {
        domainState.update { it.copy(targetImageUri = uriString) }
    }

    fun setTargetImageUri(uriString: String?) {
        ++sessionEpoch
        domainState.update { current ->
            val isNewImage = current.targetImageUri != uriString
            if (isNewImage) {
                createResetDomainState(current.calibration).copy(
                    targetImageUri = uriString,
                    imageRotationDegrees = 0f,
                    aspectRatio = 1.0f
                )
            } else {
                current.copy(
                    targetImageUri = uriString,
                    imageRotationDegrees = 0f
                )
            }
        }
    }

    fun setTargetImageUriIfCurrent(expectedEpoch: Long, uriString: String?): Boolean {
        if (sessionEpoch != expectedEpoch) return false
        setTargetImageUri(uriString)
        return true
    }

    fun clearTargetImageUri() {
        ++sessionEpoch
        domainState.update { current ->
            createResetDomainState(current.calibration).copy(
                targetImageUri = null,
                imageRotationDegrees = 0f,
                aspectRatio = 1.0f
            )
        }
    }

    fun rotateTargetImage(canvasWidth: Float, canvasHeight: Float): TargetCalibration {
        var updatedCalibration: TargetCalibration = domainState.value.calibration
        domainState.update { current ->
            val rotatedResult = rotateTargetImageUseCase(
                currentRotationDegrees = current.imageRotationDegrees,
                calibration = current.calibration,
                groups = current.groups,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight
            )
            updatedCalibration = rotatedResult.calibration
            val safeAspect = if (current.aspectRatio >= 0.005f) current.aspectRatio else 1.0f
            current.copy(
                imageRotationDegrees = rotatedResult.newRotationDegrees,
                aspectRatio = 1.0f / safeAspect,
                calibration = rotatedResult.calibration,
                groups = rotatedResult.groups.toImmutableList()
            )
        }
        return updatedCalibration
    }

    fun updateCalibration(updater: (TargetCalibration) -> TargetCalibration) {
        domainState.update { current ->
            val normalized = lastUnitSettings?.let { units ->
                current.calibration.withDisplayUnits(
                    units.scaleUnit, units.distanceUnit, units.velocityUnit, units.turretIncrement
                )
            } ?: current.calibration
            current.copy(calibration = updater(normalized))
        }
    }

    fun addImpact(activeIdx: Int, offset: PointF) {
        domainState.update { current ->
            val updated = addTargetImpactUseCase(current.groups, activeIdx, offset)
            current.copy(groups = updated)
        }
    }

    fun updateImpactOffset(activeIdx: Int, impactIdx: Int, offset: PointF) {
        domainState.update { current ->
            val updated = updateTargetImpactUseCase(current.groups, activeIdx, impactIdx, offset)
            current.copy(groups = updated)
        }
    }

    fun undoLastImpact(activeIdx: Int, mode: AnalysisMode = AnalysisMode.MARK_IMPACTS) {
        domainState.update { current ->
            val (newCal, newGroups) = undoTargetImpactUseCase(mode, current.calibration, current.groups, activeIdx)
            current.copy(calibration = newCal, groups = newGroups)
        }
    }

    fun clearAllImpacts(activeIdx: Int) {
        domainState.update { current ->
            val updated = clearTargetImpactsUseCase(current.groups, activeIdx)
            current.copy(groups = updated)
        }
    }

    fun setAimPoint(activeIdx: Int, point: PointF?) {
        domainState.update { current ->
            val updated = setTargetAimPointUseCase(current.groups, activeIdx, point)
            current.copy(groups = updated)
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
            val (idx, updatedGroups) = addTargetGroupUseCase(current.groups, activeGroupIndex)
            newIdx = idx
            current.copy(groups = updatedGroups)
        }
        return newIdx
    }

    fun resetCalibration() {
        domainState.update { current ->
            createResetDomainState(current.calibration).copy(
                targetImageUri = current.targetImageUri,
                imageRotationDegrees = current.imageRotationDegrees,
                aspectRatio = current.aspectRatio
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
