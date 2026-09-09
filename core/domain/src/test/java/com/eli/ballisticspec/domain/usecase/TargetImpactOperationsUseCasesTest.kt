package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.util.ShotGroupDomainFactory
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TargetImpactOperationsUseCasesTest {

    @Test
    fun `ChangeTargetGunTypeUseCase updates caliber, turret, and resets riser height`() {
        val useCase = ChangeTargetGunTypeUseCase()
        val initialCalibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            gunType = GunTypePreset.HANDGUN,
            caliber = CaliberPreset.CAL_9MM,
            turretIncrement = TurretIncrement.MOA_HALF,
            riserHeightInches = 1.25f
        )

        val updated = useCase(initialCalibration, GunTypePreset.AR15)

        assertEquals(GunTypePreset.AR15, updated.gunType)
        assertEquals(CaliberPreset.CAL_223_REM, updated.caliber)
        assertEquals(TurretIncrement.MOA_HALF, updated.turretIncrement)
        assertEquals(0.0f, updated.riserHeightInches, 0.001f)
    }

    @Test
    fun `AddTargetImpactUseCase appends impact to active group only`() {
        val useCase = AddTargetImpactUseCase()
        val groups: List<ShotGroup> = persistentListOf(
            ShotGroupDomainFactory.createInitialGroup(),
            ShotGroupDomainFactory.createNextGroup(1)!!
        )

        val updated = useCase(groups, activeGroupIndex = 1, point = PointF(0.45f, 0.55f))

        assertEquals(0, updated[0].impacts.size)
        assertEquals(1, updated[1].impacts.size)
        assertEquals(PointF(0.45f, 0.55f), updated[1].impacts[0].offset)
    }

    @Test
    fun `UpdateTargetImpactUseCase updates specified impact coordinate`() {
        val addUseCase = AddTargetImpactUseCase()
        val updateUseCase = UpdateTargetImpactUseCase()
        var groups: List<ShotGroup> = persistentListOf(ShotGroupDomainFactory.createInitialGroup())
        groups = addUseCase(groups, activeGroupIndex = 0, point = PointF(0.1f, 0.1f))

        val updated = updateUseCase(groups, activeGroupIndex = 0, impactIndex = 0, point = PointF(0.2f, 0.2f))

        assertEquals(PointF(0.2f, 0.2f), updated[0].impacts[0].offset)
    }

    @Test
    fun `UndoTargetImpactUseCase removes last impact in MARK_IMPACTS mode`() {
        val addUseCase = AddTargetImpactUseCase()
        val undoUseCase = UndoTargetImpactUseCase()
        var groups: List<ShotGroup> = persistentListOf(ShotGroupDomainFactory.createInitialGroup())
        groups = addUseCase(groups, 0, PointF(0.1f, 0.1f))
        groups = addUseCase(groups, 0, PointF(0.2f, 0.2f))

        val (cal, updated) = undoUseCase(AnalysisMode.MARK_IMPACTS, TargetCalibration(referenceP1 = null, referenceP2 = null), groups, activeGroupIndex = 0)

        assertEquals(1, updated[0].impacts.size)
        assertEquals(PointF(0.1f, 0.1f), updated[0].impacts[0].offset)
    }

    @Test
    fun `UndoTargetImpactUseCase removes reference points in CALIBRATE_SCALE mode`() {
        val undoUseCase = UndoTargetImpactUseCase()
        val calWithP2 = TargetCalibration(referenceP1 = PointF(0.1f, 0.1f), referenceP2 = PointF(0.5f, 0.5f))
        val groups = persistentListOf(ShotGroupDomainFactory.createInitialGroup())

        val (calAfterUndoP2, _) = undoUseCase(AnalysisMode.CALIBRATE_SCALE, calWithP2, groups, activeGroupIndex = 0)
        assertNotNull(calAfterUndoP2.referenceP1)
        assertNull(calAfterUndoP2.referenceP2)

        val (calAfterUndoP1, _) = undoUseCase(AnalysisMode.CALIBRATE_SCALE, calAfterUndoP2, groups, activeGroupIndex = 0)
        assertNull(calAfterUndoP1.referenceP1)
        assertNull(calAfterUndoP1.referenceP2)
    }

    @Test
    fun `ClearTargetImpactsUseCase empties active group impacts`() {
        val addUseCase = AddTargetImpactUseCase()
        val clearUseCase = ClearTargetImpactsUseCase()
        var groups: List<ShotGroup> = persistentListOf(ShotGroupDomainFactory.createInitialGroup())
        groups = addUseCase(groups, 0, PointF(0.1f, 0.1f))
        groups = addUseCase(groups, 0, PointF(0.2f, 0.2f))

        val updated = clearUseCase(groups, activeGroupIndex = 0)

        assertEquals(0, updated[0].impacts.size)
    }

    @Test
    fun `SetTargetAimPointUseCase updates aim point on active group`() {
        val useCase = SetTargetAimPointUseCase()
        val groups = persistentListOf(ShotGroupDomainFactory.createInitialGroup())

        val updated = useCase(groups, activeGroupIndex = 0, point = PointF(0.5f, 0.5f))

        assertEquals(PointF(0.5f, 0.5f), updated[0].aimPoint)
    }

    @Test
    fun `AddTargetGroupUseCase creates new group up to max limit`() {
        val useCase = AddTargetGroupUseCase()
        var groups = persistentListOf(ShotGroupDomainFactory.createInitialGroup())

        val (newIdx, updated) = useCase(groups, activeGroupIndex = 0)

        assertEquals(1, newIdx)
        assertEquals(2, updated.size)
        assertEquals("B", updated[1].name)
    }
}
