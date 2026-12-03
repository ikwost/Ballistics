package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.util.ShotGroupDomainFactory
import com.eli.ballisticspec.core.model.portableRandomUuid
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to add a new BulletImpact to the active shot group.
 */
@Inject
class AddTargetImpactUseCase {
    operator fun invoke(
        groups: List<ShotGroup>,
        activeGroupIndex: Int,
        point: PointF
    ): ImmutableList<ShotGroup> {
        val updated = groups.mapIndexed { idx, group ->
            if (idx == activeGroupIndex) {
                val newImpact = BulletImpact(
                    id = portableRandomUuid(),
                    offset = point
                )
                group.copy(impacts = (group.impacts + newImpact).toImmutableList())
            } else group
        }
        return updated.toImmutableList()
    }
}

/**
 * Domain Use Case to update an existing BulletImpact's coordinate offset.
 */
@Inject
class UpdateTargetImpactUseCase {
    operator fun invoke(
        groups: List<ShotGroup>,
        activeGroupIndex: Int,
        impactIndex: Int,
        point: PointF
    ): ImmutableList<ShotGroup> {
        val updated = groups.mapIndexed { idx, group ->
            if (idx == activeGroupIndex && impactIndex in group.impacts.indices) {
                val mutableImpacts = group.impacts.toMutableList()
                mutableImpacts[impactIndex] = mutableImpacts[impactIndex].copy(offset = point)
                group.copy(impacts = mutableImpacts.toImmutableList())
            } else group
        }
        return updated.toImmutableList()
    }
}

/**
 * Domain Use Case to handle contextual undo actions depending on current analysis mode.
 */
@Inject
class UndoTargetImpactUseCase {
    operator fun invoke(
        mode: AnalysisMode,
        calibration: TargetCalibration,
        groups: List<ShotGroup>,
        activeGroupIndex: Int
    ): Pair<TargetCalibration, ImmutableList<ShotGroup>> {
        return when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                val updatedCal = if (calibration.referenceP2 != null) {
                    calibration.copy(referenceP2 = null)
                } else if (calibration.referenceP1 != null) {
                    calibration.copy(referenceP1 = null)
                } else {
                    calibration
                }
                Pair(updatedCal, groups.toImmutableList())
            }
            AnalysisMode.SET_AIM_POINT -> {
                val updatedGroups = groups.mapIndexed { idx, group ->
                    if (idx == activeGroupIndex) group.copy(aimPoint = null) else group
                }
                val updatedCal = calibration.copy(aimPoint = null)
                Pair(updatedCal, updatedGroups.toImmutableList())
            }
            AnalysisMode.MARK_IMPACTS -> {
                val updatedGroups = groups.mapIndexed { idx, group ->
                    if (idx == activeGroupIndex && group.impacts.isNotEmpty()) {
                        group.copy(impacts = group.impacts.dropLast(1).toImmutableList())
                    } else group
                }
                Pair(calibration, updatedGroups.toImmutableList())
            }
        }
    }
}

/**
 * Domain Use Case to clear all bullet impacts from the active shot group.
 */
@Inject
class ClearTargetImpactsUseCase {
    operator fun invoke(
        groups: List<ShotGroup>,
        activeGroupIndex: Int
    ): ImmutableList<ShotGroup> {
        val updated = groups.mapIndexed { idx, group ->
            if (idx == activeGroupIndex) {
                group.copy(impacts = persistentListOf())
            } else group
        }
        return updated.toImmutableList()
    }
}

/**
 * Domain Use Case to set or clear the aim point (Point of Aim) for the active group.
 */
@Inject
class SetTargetAimPointUseCase {
    operator fun invoke(
        groups: List<ShotGroup>,
        activeGroupIndex: Int,
        point: PointF?
    ): ImmutableList<ShotGroup> {
        val updated = groups.mapIndexed { idx, group ->
            if (idx == activeGroupIndex) group.copy(aimPoint = point) else group
        }
        return updated.toImmutableList()
    }
}

/**
 * Domain Use Case to add a new shot group tab (Group B, Group C, etc.) up to max capacity.
 */
@Inject
class AddTargetGroupUseCase {
    operator fun invoke(
        groups: List<ShotGroup>,
        activeGroupIndex: Int
    ): Pair<Int, ImmutableList<ShotGroup>> {
        val newGroup = ShotGroupDomainFactory.createNextGroup(groups.size)
        return if (newGroup != null) {
            val newIdx = groups.size
            Pair(newIdx, (groups + newGroup).toImmutableList())
        } else {
            Pair(activeGroupIndex, groups.toImmutableList())
        }
    }
}
