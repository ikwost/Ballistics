package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BallisticTableExporterTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `exportTableBitmap creates valid cached png file`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.RIMFIRE_22LR,
            zeroDistance = 50f,
            muzzleVelocityMps = 320f,
            ballisticCoefficientG1 = 0.12f,
            sightHeightInches = 1.5f,
            riserHeightInches = 0f
        )
        val state = BallisticTableUiState.Success(
            params = params,
            selectedColumns = kotlinx.collections.immutable.persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION),
            selectedCorrectionUnit = AngularCorrectionUnit.MOA,
            result = BallisticTrajectoryResult(
                params = params,
                points = emptyList(),
                nearZeroDistance = 15f,
                farZeroDistance = 50f,
                apexDistance = 30f,
                apexHeightDeviation = 1.2f
            )
        )
        
        val file = BallisticTableExporter.exportTableBitmap(context, state)
        assertNotNull(file)
        org.junit.Assert.assertTrue(file?.exists() == true)
        org.junit.Assert.assertTrue(file?.length() ?: 0L > 0L)
        file?.delete()
    }
}
