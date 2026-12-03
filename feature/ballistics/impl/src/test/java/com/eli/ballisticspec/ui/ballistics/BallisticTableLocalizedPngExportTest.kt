package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import android.text.Layout
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.mapper.nameRes
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.shadow.api.Shadow
import org.robolectric.util.ReflectionHelpers.ClassParameter
import org.robolectric.shadows.ShadowNativeCanvas
import java.io.File
import java.nio.file.Files
import java.util.Locale

data class ExportTextDraw(val text: String, val x: Float, val y: Float, val width: Float, val size: Float)

/** Records real calls and forwards to Android's native renderer. */
@Implements(Canvas::class)
class LocalizedExportCanvasShadow : ShadowNativeCanvas() {
    @RealObject private lateinit var canvas: Canvas
    companion object { val draws = mutableListOf<ExportTextDraw>() }
    @Implementation fun drawText(text: String, x: Float, y: Float, paint: Paint) {
        draws += ExportTextDraw(text, x, y, paint.measureText(text), paint.textSize)
        Shadow.directlyOn<Any?>(canvas, Canvas::class.java.name, "drawText", ClassParameter.from(String::class.java, text),
            ClassParameter.from(Float::class.javaPrimitiveType, x), ClassParameter.from(Float::class.javaPrimitiveType, y),
            ClassParameter.from(Paint::class.java, paint))
    }
}

@Implements(Layout::class)
class LocalizedExportLayoutShadow {
    @RealObject private lateinit var layout: Layout
    companion object {
        val layouts = mutableListOf<Layout>()
        val bounds = mutableListOf<RectF>()
    }
    @Implementation fun draw(canvas: Canvas) {
        layouts += layout
        bounds += RectF(0f, 0f, layout.width.toFloat(), layout.height.toFloat()).also { canvas.matrix.mapRect(it) }
        Shadow.directlyOn<Any?>(layout, Layout::class.java.name, "draw", ClassParameter.from(Canvas::class.java, canvas))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [LocalizedExportCanvasShadow::class, LocalizedExportLayoutShadow::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticTableLocalizedPngExportTest {
    private fun export(tag: String, nearZero: Float? = null) = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>().let {
            it.createConfigurationContext(Configuration(it.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) })
        }
        val params = BallisticTrajectoryParams(muzzleVelocityMps = 853.44f, sightHeightInches = 1.75f, riserHeightInches = .5f)
        val point = TrajectoryPoint(100f, 0f, 0f, 0f, 0f, 0, 0, 700f, 2296f, 1000.75f, 140f)
        val state = BallisticTableUiState.Success(params, BallisticTrajectoryResult(params, listOf(point),
            nearZeroDistance = nearZero, farZeroDistance = 100f, apexDistance = 50f, apexHeightDeviation = 1f),
            selectedColumns = persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ENERGY))
        LocalizedExportCanvasShadow.draws.clear(); LocalizedExportLayoutShadow.layouts.clear(); LocalizedExportLayoutShadow.bounds.clear()
        val file = BallisticTableExporter.exportTableBitmap(context, state)!!
        val evidence = System.getenv("LOCALIZED_EXPORT_EVIDENCE")?.takeIf { it.isNotBlank() }?.let { baseDir ->
            File(baseDir, System.getenv("EXPORT_RUN")?.takeIf { it.isNotBlank() } ?: "default").apply { mkdirs() }
        } ?: Files.createTempDirectory("ballisticspec-localized-export-").toFile()
        val captureTag = tag + if(nearZero == null) "" else "-near-zero"
        file.copyTo(File(evidence, "export-$captureTag.png"), overwrite = true)
        val bitmap = BitmapFactory.decodeFile(file.path)
        assertEquals(1080, bitmap.width)
        val expected = listOf(
            context.getString(R.string.export_preset_format, params.ammoPreset.displayName),
            context.getString(R.string.export_system_format, context.getString(state.unitSystem.nameRes)),
            context.getString(R.string.export_zero_velocity_format, "100 yd", "2800 fps", String.format(Locale.US, "%.3f", params.ballisticCoefficientG1)),
            context.getString(R.string.export_sight_riser_format, "1.75\"", "+0.5\""),
            if(nearZero == null) context.getString(R.string.export_value_unavailable) else "0 yd")
        val draws = LocalizedExportCanvasShadow.draws.toList()
        val layouts = LocalizedExportLayoutShadow.layouts.toList()
        val bounds = LocalizedExportLayoutShadow.bounds.toList()
        fun plain(text: String) = text.replace("\u2066", "").replace("\u2069", "").replace('\u00A0', ' ')
        val drawn = draws.map { plain(it.text) } + layouts.map { plain(it.text.toString()) }
        File(evidence, "draws-$captureTag.txt").writeText(draws.joinToString("\n") + "\nLAYOUTS\n" + layouts.joinToString("\n") {
            "${it.text} | width=${it.width} height=${it.height} lines=${it.lineCount} rtl=${it.getParagraphDirection(0)} widths=" + (0 until it.lineCount).joinToString { n -> it.getLineWidth(n).toString() }
        }, Charsets.UTF_8)
        for (text in expected) assertTrue("$tag missing actual draw: $text; actual=$drawn", text in drawn)
        for ((index, layout) in layouts.withIndex()) {
            val rect = bounds[index]
            assertTrue("layout remains in bitmap: $rect", rect.left >= 48f && rect.right <= 1032f && rect.top >= 0f && rect.bottom < bitmap.height)
            for (line in 0 until layout.lineCount) {
                assertEquals(0, layout.getEllipsisCount(line))
                assertTrue("$tag line exceeds actual cell", layout.getLineWidth(line) <= layout.width + 1f)
            }
            var ink = 0
            for (y in rect.top.toInt() until rect.bottom.toInt()) for (x in rect.left.toInt() until rect.right.toInt())
                if (bitmap.getPixel(x,y) == layout.paint.color) ink++
            assertTrue("actual PNG must contain visible glyph ink for ${layout.text}", ink > 10)
            if (index < 4 && rect.left > 500f) {
                var overflow = 0
                for(y in rect.top.toInt() until rect.bottom.toInt()) for(x in rect.right.toInt() until bitmap.width)
                    if(bitmap.getPixel(x,y) == layout.paint.color) overflow++
                assertEquals("right setup text must not paint beyond its cell",0,overflow)
            }
        }
        // Setup strings must remain inside their measured layout; no ellipsis or clipped lines.
        for (text in expected.take(4)) {
            val layout = layouts.singleOrNull { plain(it.text.toString()) == text }
            if (layout != null) {
                assertTrue(layout.paint.textSize >= 26f)
                for (line in 0 until layout.lineCount) {
                    assertEquals(0, layout.getEllipsisCount(line))
                    assertTrue("$tag $text exceeds layout", layout.getLineWidth(line) <= layout.width + 1f)
                }
            } else {
                val draw = draws.single { it.text == text }
                val right = if (draw.x < 500f) 524f else 1000f
                assertTrue("$tag setup overlap: $draw right=$right", draw.x + draw.width <= right)
            }
        }
        // The original formatted numerical and nominal technical values remain in the drawn strings.
        assertTrue(drawn.any { "V0" in it && "BC" in it && "2800 fps" in it })
        assertTrue(drawn.any { params.ammoPreset.displayName in it })
        if(nearZero != null) assertFalse(context.getString(R.string.export_value_unavailable) in drawn)
        if (tag != "de") {
            val preset = layouts.single { plain(it.text.toString()) == expected[0] }.text.toString()
            assertTrue(preset.contains("\u2066${params.ammoPreset.displayName}\u2069"))
            val values = layouts.single { plain(it.text.toString()) == expected[2] }.text.toString()
            for (value in listOf("100 yd", "V0:\u00A02800\u00A0fps", "BC:\u00A00.304")) assertTrue(values.contains("\u2066$value\u2069"))
        }
    }
    @Test fun germanActualPngLabelsAndFit() = export("de")
    @Test fun hebrewActualPngLabelsAndFit() = export("he")
    @Test fun arabicActualPngLabelsAndFit() = export("ar")
    @Test fun persianActualPngLabelsAndFit() = export("fa")
    @Test fun availableNearZeroRemainsNumeric() = export("de",0f)
}
