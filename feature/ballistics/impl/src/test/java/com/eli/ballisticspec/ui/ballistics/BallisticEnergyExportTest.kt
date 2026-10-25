package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.*
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowLegacyCanvas
import java.util.Locale

/** Records the actual exporter Canvas calls; no formatter or render algorithm is duplicated. */
@Implements(Canvas::class)
class EnergyCanvasShadow : ShadowLegacyCanvas() {
    companion object { val drawnText = mutableListOf<String>() }
    @Implementation
    public override fun drawText(text: String, x: Float, y: Float, paint: Paint) {
        drawnText += text
        super.drawText(text, x, y, paint)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [EnergyCanvasShadow::class])
class BallisticEnergyExportTest {
    private val point = TrajectoryPoint(100f, 0f, 0f, 0f, 0f, 0, 0, 700f, 2296f, 1000.75f, 140f)
    private fun state(distance: MeasurementUnitSystem, energy: EnergyUnit): BallisticTableUiState.Success {
        val params = BallisticTrajectoryParams(unitSystem = distance)
        return BallisticTableUiState.Success(params, BallisticTrajectoryResult(params, listOf(point),
            nearZeroDistance = null, farZeroDistance = 100f, apexDistance = 50f, apexHeightDeviation = 1f),
            energyUnit = energy, selectedColumns = persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ENERGY))
    }
    private fun png(distance: MeasurementUnitSystem, energy: EnergyUnit) {
        EnergyCanvasShadow.drawnText.clear()
        val render = BallisticTableExporter::class.java.getDeclaredMethod("renderTableBitmap", Context::class.java, BallisticTableUiState.Success::class.java)
        render.isAccessible = true
        render.invoke(BallisticTableExporter, ApplicationProvider.getApplicationContext<Context>(), state(distance, energy))
        assertTrue(EnergyCanvasShadow.drawnText.toString(), EnergyCanvasShadow.drawnText.contains("ENERGY (${energy.symbol})"))
        assertTrue(EnergyCanvasShadow.drawnText.toString(), EnergyCanvasShadow.drawnText.contains(if (energy == EnergyUnit.JOULES) "1001 J" else "738 ${energy.symbol}"))
    }
    @Test fun metricFootPoundsPng() = png(MeasurementUnitSystem.METRIC, EnergyUnit.FOOT_POUNDS)
    @Test fun imperialJoulesPng() = png(MeasurementUnitSystem.IMPERIAL, EnergyUnit.JOULES)
    @Test fun fullPngMatrix() { for (d in MeasurementUnitSystem.entries) for (e in EnergyUnit.entries) png(d, e) }
    @Test fun canonicalCsvBytesRemainIndependentOfDisplayEnergyAndLocale() = kotlinx.coroutines.test.runTest {
        val locale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            for (d in MeasurementUnitSystem.entries) for (e in EnergyUnit.entries) {
                val s = state(d, e)
                val file = BallisticTableExporter.exportTableCsv(ApplicationProvider.getApplicationContext(), s)!!
                val distanceHeader = if (d == MeasurementUnitSystem.METRIC) "DISTANCE_M" else "DISTANCE_YD"
                assertArrayEquals("$distanceHeader,ENERGY_J\r\n100.0,1001\r\n".toByteArray(Charsets.UTF_8), file.readBytes())
            }
        } finally { Locale.setDefault(locale) }
    }
}
