package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.deviationUnitSymbol
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.ui.mapper.displayCorrection
import com.eli.ballisticspec.core.ui.mapper.displayEnergy
import com.eli.ballisticspec.core.ui.mapper.displayVelocity
import com.eli.ballisticspec.core.ui.mapper.nameRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private object ExportColorPalette {
    val Background = Color.parseColor("#12141C")
    val CardBackground = Color.parseColor("#1A1D28")
    val CardBorder = Color.parseColor("#2E3446")
    val Title = Color.WHITE
    val SectionTitle = Color.parseColor("#4A90E2")
    val Label = Color.parseColor("#8E99B0")
    val Value = Color.parseColor("#E0E6ED")
    val HeaderText = Color.parseColor("#64B5F6")
    val CellText = Color.parseColor("#FFFFFF")
    val BadgeText = Color.WHITE
    val GridLine = Color.parseColor("#2A3142")
    val HeaderBackground = Color.parseColor("#232938")
    val AltRowBackground = Color.parseColor("#181B26")
    val ZeroRowBackground = Color.parseColor("#1E2D4A")
    val FooterText = Color.parseColor("#6C758A")
    val BadgeZero = Color.parseColor("#1976D2")
    val BadgePositive = Color.parseColor("#2E7D32")
    val BadgeNegative = Color.parseColor("#C62828")
    val ApexGreen = Color.parseColor("#4CAF50")
}

object BallisticTableExporter {

    suspend fun exportTableBitmap(context: Context, state: BallisticTableUiState.Success): File? = withContext(Dispatchers.IO) {
        val bitmap = renderTableBitmap(context, state)
        saveBitmapToCache(context, bitmap)
    }

    suspend fun shareTableAsImage(context: Context, state: BallisticTableUiState.Success) {
        val file = exportTableBitmap(context, state)
        if (file != null) {
            withContext(Dispatchers.Main) {
                shareImageFile(context, file)
            }
        }
    }

    private fun renderTableBitmap(context: Context, state: BallisticTableUiState.Success): Bitmap {
        val width = 1080
        val padding = 48f
        val cardPadding = 32f
        val usableWidth = width - (padding * 2)

        val activeColumns = BallisticColumn.entries.filter { state.selectedColumns.contains(it) }
        val points = state.result.points

        // Pre-allocated Paints
        val bgPaint = Paint().apply {
            color = ExportColorPalette.Background
            style = Paint.Style.FILL
        }

        val cardBgPaint = Paint().apply {
            color = ExportColorPalette.CardBackground
            style = Paint.Style.FILL
        }

        val cardBorderPaint = Paint().apply {
            color = ExportColorPalette.CardBorder
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.Title
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.SectionTitle
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.Label
            textSize = 22f
            typeface = Typeface.DEFAULT
        }

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.Value
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.HeaderText
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.CellText
            textSize = 24f
            typeface = Typeface.DEFAULT
        }

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.BadgeText
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val gridLinePaint = Paint().apply {
            color = ExportColorPalette.GridLine
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val headerBgPaint = Paint().apply {
            color = ExportColorPalette.HeaderBackground
            style = Paint.Style.FILL
        }

        val altRowPaint = Paint().apply {
            color = ExportColorPalette.AltRowBackground
            style = Paint.Style.FILL
        }

        val zeroRowBgPaint = Paint().apply {
            color = ExportColorPalette.ZeroRowBackground
            style = Paint.Style.FILL
        }

        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ExportColorPalette.FooterText
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val badgeBgPaint = Paint().apply {
            style = Paint.Style.FILL
        }

        val greenTextPaint = Paint(valuePaint).apply {
            color = ExportColorPalette.ApexGreen
        }

        // Heights calculation
        val headerCardHeight = 220f
        val tableHeaderHeight = 64f
        val rowHeight = 60f
        val tableHeight = tableHeaderHeight + (points.size * rowHeight)
        val summaryCardHeight = 130f
        val footerHeight = 50f

        val totalHeight = (padding * 2) + 60f + 24f + headerCardHeight + 32f + tableHeight + 32f + summaryCardHeight + 24f + footerHeight
        val bitmap = Bitmap.createBitmap(width, totalHeight.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background
        canvas.drawRect(0f, 0f, width.toFloat(), totalHeight, bgPaint)

        var currentY = padding

        // 2. Title
        val exportTitle = context.getString(R.string.export_table_title)
        canvas.drawText(exportTitle, padding, currentY + 40f, titlePaint)
        currentY += 84f

        // 3. Ammunition & Rifle Parameters Card
        val paramCardRect = RectF(padding, currentY, width - padding, currentY + headerCardHeight)
        canvas.drawRoundRect(paramCardRect, 20f, 20f, cardBgPaint)
        canvas.drawRoundRect(paramCardRect, 20f, 20f, cardBorderPaint)

        val paramStartY = currentY + cardPadding
        val setupTitle = context.getString(R.string.export_setup_title)
        canvas.drawText(setupTitle, padding + cardPadding, paramStartY + 20f, sectionTitlePaint)

        val col1X = padding + cardPadding
        val col2X = padding + (usableWidth / 2f) + (cardPadding / 2f)
        val row1Y = paramStartY + 70f
        val row2Y = paramStartY + 125f

        // Row 1 Left & Right
        val ammoName = context.getString(state.params.ammoPreset.nameRes)
        canvas.drawText("Preset: $ammoName", col1X, row1Y, valuePaint)
        val unitText = context.getString(state.unitSystem.nameRes)
        canvas.drawText("System: $unitText", col2X, row1Y, valuePaint)

        // Row 2 Left & Right
        val zeroStr = "${UnitConverterUtil.formatWholeOrDecimal(state.params.zeroDistance)} ${state.unitSystem.distanceUnitSymbol}"
        val velVal = if (state.isMetric) "${state.params.muzzleVelocityMps.roundToInt()} m/s" else "${state.params.muzzleVelocityFps.roundToInt()} fps"
        val velStr = "$velVal | BC: ${"%.3f".format(state.params.ballisticCoefficientG1)}"
        canvas.drawText("Zero: $zeroStr  Â·  V0: $velStr", col1X, row2Y, valuePaint)

        val riserStr = if (state.params.riserHeightInches == 0f) "0.0\"" else "+${state.params.riserHeightInches}\""
        canvas.drawText("Sight Ht: ${"%.2f".format(state.params.sightHeightInches)}\"  Â·  Riser: $riserStr", col2X, row2Y, valuePaint)

        currentY += headerCardHeight + 32f

        // 4. Data Table
        val colWeights = mapOf(
            BallisticColumn.DISTANCE to 1.3f,
            BallisticColumn.ELEVATION to 1.5f,
            BallisticColumn.SCOPE_CORRECTION to 1.6f,
            BallisticColumn.VELOCITY to 1.3f,
            BallisticColumn.ENERGY to 1.3f,
            BallisticColumn.FLIGHT_TIME to 1.2f
        )
        val totalWeight = activeColumns.sumOf { (colWeights[it] ?: 1.0f).toDouble() }.toFloat()
        val colWidths = activeColumns.associateWith { col ->
            val w = colWeights[col] ?: 1.0f
            (usableWidth * (w / totalWeight))
        }

        val tableRect = RectF(padding, currentY, width - padding, currentY + tableHeight)
        canvas.drawRoundRect(tableRect, 16f, 16f, cardBgPaint)

        // Table Header Row
        val headerRect = RectF(padding, currentY, width - padding, currentY + tableHeaderHeight)
        canvas.drawRoundRect(headerRect, 16f, 16f, headerBgPaint)
        // Cover bottom rounded corners of header
        canvas.drawRect(padding, currentY + tableHeaderHeight - 16f, width - padding, currentY + tableHeaderHeight, headerBgPaint)

        val zeroBadgeText = context.getString(R.string.badge_zero)

        var colX = padding
        activeColumns.forEach { col ->
            val colW = colWidths[col] ?: 100f
            val headerTitle = when (col) {
                BallisticColumn.DISTANCE -> "${context.getString(R.string.col_distance_header)} (${state.unitSystem.distanceUnitSymbol})"
                BallisticColumn.ELEVATION -> context.getString(R.string.col_elevation_header_format, state.unitSystem.deviationUnitSymbol)
                BallisticColumn.SCOPE_CORRECTION -> context.getString(R.string.col_scope_header_format, state.selectedCorrectionUnit.symbol)
                BallisticColumn.VELOCITY -> context.getString(R.string.col_speed_header_format, if (state.isMetric) "m/s" else "fps")
                BallisticColumn.ENERGY -> context.getString(R.string.col_energy_header_format, if (state.isMetric) "J" else "ft-lb")
                BallisticColumn.FLIGHT_TIME -> context.getString(R.string.col_time_header)
            }
            canvas.drawText(headerTitle, colX + 16f, currentY + 40f, headerTextPaint)
            colX += colW
        }

        // Horizontal line under header
        canvas.drawLine(padding, currentY + tableHeaderHeight, width - padding, currentY + tableHeaderHeight, gridLinePaint)

        var rowY = currentY + tableHeaderHeight

        // Data Rows
        points.forEachIndexed { index, pt ->
            val rowRect = RectF(padding, rowY, width - padding, rowY + rowHeight)
            if (pt.isZeroDistance) {
                canvas.drawRect(rowRect, zeroRowBgPaint)
            } else if (index % 2 == 1) {
                canvas.drawRect(rowRect, altRowPaint)
            }

            var cellX = padding
            val devVal = if (state.isMetric) pt.deviationCm else pt.deviationInches

            activeColumns.forEach { col ->
                val colW = colWidths[col] ?: 100f

                when (col) {
                    BallisticColumn.DISTANCE -> {
                        val distStr = "${UnitConverterUtil.formatWholeOrDecimal(pt.distance)} ${state.unitSystem.distanceUnitSymbol}"
                        val p = if (pt.isZeroDistance) valuePaint else cellTextPaint
                        canvas.drawText(distStr, cellX + 16f, rowY + 38f, p)
                    }
                    BallisticColumn.ELEVATION -> {
                        val badgeColor = when {
                            pt.isZeroDistance -> ExportColorPalette.BadgeZero
                            devVal >= 0f -> ExportColorPalette.BadgePositive
                            else -> ExportColorPalette.BadgeNegative
                        }
                        val badgeText = when {
                            pt.isZeroDistance -> zeroBadgeText
                            devVal > 0f -> "+${"%.1f".format(devVal)} ${state.unitSystem.deviationUnitSymbol}"
                            else -> "${"%.1f".format(devVal)} ${state.unitSystem.deviationUnitSymbol}"
                        }
                        val badgeWidth = badgeTextPaint.measureText(badgeText) + 24f
                        val badgeRect = RectF(cellX + 16f, rowY + 12f, cellX + 16f + badgeWidth, rowY + 48f)

                        badgeBgPaint.color = badgeColor
                        canvas.drawRoundRect(badgeRect, 10f, 10f, badgeBgPaint)
                        canvas.drawText(badgeText, cellX + 28f, rowY + 36f, badgeTextPaint)
                    }
                    BallisticColumn.SCOPE_CORRECTION -> {
                        canvas.drawText(pt.displayCorrection(state.selectedCorrectionUnit), cellX + 16f, rowY + 38f, cellTextPaint)
                    }
                    BallisticColumn.VELOCITY -> {
                        canvas.drawText(pt.displayVelocity(state.isMetric), cellX + 16f, rowY + 38f, cellTextPaint)
                    }
                    BallisticColumn.ENERGY -> {
                        canvas.drawText(pt.displayEnergy(state.isMetric), cellX + 16f, rowY + 38f, cellTextPaint)
                    }
                    BallisticColumn.FLIGHT_TIME -> {
                        canvas.drawText("${pt.flightTimeMs.roundToInt()} ms", cellX + 16f, rowY + 38f, cellTextPaint)
                    }
                }

                // Vertical column divider
                if (cellX > padding) {
                    canvas.drawLine(cellX, rowY, cellX, rowY + rowHeight, gridLinePaint)
                }

                cellX += colW
            }

            // Horizontal row divider
            canvas.drawLine(padding, rowY + rowHeight, width - padding, rowY + rowHeight, gridLinePaint)
            rowY += rowHeight
        }

        // Draw outer border around table
        canvas.drawRoundRect(tableRect, 16f, 16f, cardBorderPaint)

        currentY += tableHeight + 32f

        // 5. Crossover Summary Card
        val summaryCardRect = RectF(padding, currentY, width - padding, currentY + summaryCardHeight)
        canvas.drawRoundRect(summaryCardRect, 16f, 16f, cardBgPaint)
        canvas.drawRoundRect(summaryCardRect, 16f, 16f, cardBorderPaint)

        val res = state.result
        val sumColWidth = usableWidth / 3f

        // Summary Col 1: Near Zero
        val sum1X = padding + 24f
        canvas.drawText(context.getString(R.string.near_zero), sum1X, currentY + 42f, labelPaint)
        val nearStr = res.nearZeroDistance?.let { "${UnitConverterUtil.formatWholeOrDecimal(it)} ${state.unitSystem.distanceUnitSymbol}" } ?: "N/A"
        canvas.drawText(nearStr, sum1X, currentY + 88f, valuePaint)

        // Summary Col 2: Far Zero
        val sum2X = padding + sumColWidth + 24f
        canvas.drawText(context.getString(R.string.far_zero), sum2X, currentY + 42f, labelPaint)
        val farStr = "${UnitConverterUtil.formatWholeOrDecimal(res.farZeroDistance)} ${state.unitSystem.distanceUnitSymbol}"
        canvas.drawText(farStr, sum2X, currentY + 88f, sectionTitlePaint)

        // Summary Col 3: Peak Apex
        val sum3X = padding + (sumColWidth * 2f) + 24f
        canvas.drawText(context.getString(R.string.peak_apex), sum3X, currentY + 42f, labelPaint)
        val apexStr = "+${"%.1f".format(res.apexHeightDeviation)} ${state.unitSystem.deviationUnitSymbol} @ ${UnitConverterUtil.formatWholeOrDecimal(res.apexDistance)}${state.unitSystem.distanceUnitSymbol}"
        canvas.drawText(apexStr, sum3X, currentY + 88f, greenTextPaint)

        currentY += summaryCardHeight + 28f

        // 6. Branding Footer
        val footerText = context.getString(R.string.export_footer)
        val footerWidth = footerTextPaint.measureText(footerText)
        canvas.drawText(footerText, width - padding - footerWidth, currentY + 24f, footerTextPaint)

        return bitmap
    }

    private fun saveBitmapToCache(context: Context, bitmap: Bitmap): File? {
        return try {
            val cacheDir = context.cacheDir
            // Cleanup older shared images first
            cacheDir.listFiles()?.filter { it.name.startsWith("ballistic_table_") && it.name.endsWith(".png") }?.forEach { it.delete() }

            val file = File(cacheDir, "ballistic_table_${System.currentTimeMillis()}.png")
            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            outputStream.flush()
            outputStream.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun shareImageFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareTitle = context.getString(R.string.share_table)
        val tableTitle = context.getString(R.string.ballistic_table_title)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, tableTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, shareTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(chooser)
    }
}


