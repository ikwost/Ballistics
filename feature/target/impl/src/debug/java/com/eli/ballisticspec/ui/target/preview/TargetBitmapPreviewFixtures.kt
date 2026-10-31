package com.eli.ballisticspec.ui.target.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.feature.target.impl.R as TargetR
import com.eli.ballisticspec.ui.target.TargetAnalysisUiState
import com.eli.ballisticspec.ui.target.components.canvas.TargetBitmapState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

/** Fixed presentation data. No domain calculator, image importer or repository runs here. */
internal object TargetBitmapPreviewFixtures {
    const val width = 800
    const val height = 1000
    // Resolves to the real debug-only PNG, rather than a fabricated content URI.
    const val imageUri = "android.resource://com.eli.ballisticspec.feature.target.impl/drawable/preview_target_paper"

    val calibration = TargetCalibration(
        referenceP1 = PointF(.25f, .8f), referenceP2 = PointF(.75f, .8f),
        referenceLength = 4f, distanceValue = 100f, zeroDistanceValue = 100f
    )
    private val empty = ShotGroup("preview-empty", "1", 0xFF006C40L, PointF(.5f, .44f))

    // 100 source pixels/inch. Centroid equals POA; extremes are indices 0 and 2.
    // ES=sqrt(40^2+20^2)/100 in; H=.4 in; V=.2 in; mean radius=(sqrt(500)+sqrt(250))*2/500 in.
    // MOA/MIL use the same small-angle length/distance convention as the displayed units.
    private val result = ShotGroupResult(
        extremeSpreadInches = .4472136f, extremeSpreadMOA = .4270575f, extremeSpreadMIL = .124226f,
        meanPointOfImpactXInches = 0f, meanPointOfImpactYInches = 0f,
        elevationOffsetMOA = 0f, windageOffsetMOA = 0f, elevationClicks = 0, windageClicks = 0,
        turretIncrement = TurretIncrement.MOA_QUARTER, shotCount = 5,
        furthestShotIndexA = 0, furthestShotIndexB = 2, meanRadiusInches = .1526883f,
        horizontalSpreadInches = .4f, verticalSpreadInches = .2f
    )
    // Pairs 0/1 and 2/3 are 7.071 px apart, below the .223-inch/22.3-px diameter.
    // They are distinct, valid overlapping impacts and must not be deduplicated.
    val fiveShot = empty.copy(
        id = "preview-five", impacts = persistentListOf(
            BulletImpact("preview-shot-1", PointF(.475f, .43f)),
            BulletImpact("preview-shot-2", PointF(.48125f, .435f)),
            BulletImpact("preview-shot-3", PointF(.525f, .45f)),
            BulletImpact("preview-shot-4", PointF(.51875f, .445f)),
            BulletImpact("preview-shot-5", PointF(.5f, .44f))
        ), result = result
    )
    private val secondGroup = fiveShot.copy(
        id = "preview-second", name = "2", colorHex = 0xFF245BA3L,
        aimPoint = PointF(.5f, .65f),
        impacts = fiveShot.impacts.mapIndexed { index, impact ->
            impact.copy(id = "preview-second-${index + 1}", offset = PointF(impact.offset.x, impact.offset.y + .21f))
        }.toPersistentList()
    )

    val calibratedEmpty = TargetAnalysisUiState.Success(
        mode = AnalysisMode.MARK_IMPACTS, targetImageUri = imageUri, aspectRatio = width.toFloat() / height,
        calibration = calibration, groups = persistentListOf(empty)
    )
    val calibrationPending = calibratedEmpty.copy(
        mode = AnalysisMode.CALIBRATE_SCALE,
        calibration = calibration.copy(referenceP2 = null)
    )
    val populated = calibratedEmpty.copy(groups = persistentListOf(fiveShot))
    val multipleGroups = populated.copy(groups = persistentListOf(fiveShot, secondGroup), showGroupRow = true)

    @Composable
    fun bitmap(): TargetBitmapState.Success = TargetBitmapState.Success(
        ImageBitmap.imageResource(TargetR.drawable.preview_target_paper)
    )
}
