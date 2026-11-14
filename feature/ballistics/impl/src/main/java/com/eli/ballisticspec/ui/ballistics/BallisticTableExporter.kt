package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.isMetric
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object BallisticTableExporter {

    suspend fun exportTableBitmap(
        context: Context,
        state: BallisticTableUiState.Success,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): File? = withContext(ioDispatcher) {
        val bitmap = renderTableBitmap(context, state)
        saveBitmapToCache(context, bitmap)
    }

    suspend fun shareTableAsImage(
        context: Context,
        state: BallisticTableUiState.Success,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ) {
        val file = exportTableBitmap(context, state, ioDispatcher = ioDispatcher)
        if (file != null) {
            withContext(mainDispatcher) {
                shareImageFile(context, file)
            }
        }
    }

    private fun saveBitmapToCache(context: Context, bitmap: Bitmap): File? {
        return try {
            val cacheDir = context.cacheDir
            cacheDir.listFiles()?.filter { it.name.startsWith("ballistic_table_") && it.name.endsWith(".png") }?.forEach { it.delete() }

            val file = File(cacheDir, "ballistic_table_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                outputStream.flush()
            }
            file
        } catch (_: Exception) {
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

    fun exportToRfc4180Csv(
        points: List<TrajectoryPoint>,
        visibleColumns: List<BallisticColumn>
    ): String = encodeCsv(points, visibleColumns, distanceHeader = null)

    private fun encodeCsv(
        points: List<TrajectoryPoint>,
        visibleColumns: List<BallisticColumn>,
        distanceHeader: String?
    ): String {
        val sb = StringBuilder()
        sb.append(visibleColumns.joinToString(",") { column ->
            if (distanceHeader == null) column.name else when (column) {
                BallisticColumn.DISTANCE -> distanceHeader
                BallisticColumn.ELEVATION_ANGLE -> "ELEVATION_ANGLE_MOA"
                BallisticColumn.TURRET_CLICKS -> "TURRET_CLICKS_QUARTER_MOA"
                BallisticColumn.WINDAGE_AVG -> "WINDAGE_AVG_MOA"
                BallisticColumn.WINDAGE_GUST -> "WINDAGE_GUST_MOA"
                BallisticColumn.MOVING_LEAD -> "MOVING_LEAD_MOA"
                BallisticColumn.DROP_OFFSET -> "DROP_OFFSET_IN"
                BallisticColumn.REMAINING_VELOCITY -> "REMAINING_VELOCITY_FPS"
                BallisticColumn.MACH_NUMBER -> "MACH_NUMBER"
                BallisticColumn.FLIGHT_TIME -> "FLIGHT_TIME_S"
                BallisticColumn.ENERGY -> "ENERGY_J"
                BallisticColumn.HIT_PROBABILITY -> "HIT_PROBABILITY_PCT"
                BallisticColumn.DANGER_SPACE -> "DANGER_SPACE_YD"
                BallisticColumn.MAX_ORDINATE -> "MAX_ORDINATE_IN"
            }
        }).append("\r\n")

        for (pt in points) {
            val row = visibleColumns.joinToString(",") { col ->
                when (col) {
                    BallisticColumn.DISTANCE -> if (distanceHeader == null) String.format(Locale.US, "%.0f", pt.distance) else pt.distance.toString()
                    BallisticColumn.ELEVATION_ANGLE -> String.format(Locale.US, "%.2f", pt.elevationMOA)
                    BallisticColumn.TURRET_CLICKS -> "${pt.turretClicksQuarterMOA} clk"
                    BallisticColumn.WINDAGE_AVG -> String.format(Locale.US, "%.2f", pt.windageMOA)
                    BallisticColumn.WINDAGE_GUST -> String.format(Locale.US, "%.2f", pt.windageGustMOA)
                    BallisticColumn.MOVING_LEAD -> String.format(Locale.US, "%.2f", pt.leadMOA)
                    BallisticColumn.DROP_OFFSET -> String.format(Locale.US, "%.1f", pt.dropInches)
                    BallisticColumn.REMAINING_VELOCITY -> String.format(Locale.US, "%.1f", pt.remainingVelocityFps)
                    BallisticColumn.MACH_NUMBER -> String.format(Locale.US, "%.2f", pt.machNumber)
                    BallisticColumn.FLIGHT_TIME -> String.format(Locale.US, "%.3f", pt.flightTimeMs / 1000f)
                    BallisticColumn.ENERGY -> String.format(Locale.US, "%.0f", pt.energyJoules)
                    BallisticColumn.HIT_PROBABILITY -> String.format(Locale.US, "%.1f%%", pt.hitProbabilityPercent)
                    BallisticColumn.DANGER_SPACE -> String.format(Locale.US, "%.1f", pt.dangerSpaceYards)
                    BallisticColumn.MAX_ORDINATE -> String.format(Locale.US, "%.1f", pt.maxOrdinateInches)
                }
            }
            sb.append(row).append("\r\n")
        }
        return sb.toString()
    }

    suspend fun exportTableCsv(
        context: Context,
        state: BallisticTableUiState.Success,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): File? = withContext(ioDispatcher) {
        try {
            val activeColumns = BallisticColumn.entries.filter { state.selectedColumns.contains(it) }
            val distanceHeader = if (state.result.params.unitSystem.isMetric) "DISTANCE_M" else "DISTANCE_YD"
            val csvContent = encodeCsv(state.result.points, activeColumns, distanceHeader)
            val cacheDir = context.cacheDir
            cacheDir.listFiles()?.filter { it.name.startsWith("ballistic_table_") && it.name.endsWith(".csv") }?.forEach { it.delete() }
            val file = File(cacheDir, "ballistic_table_${System.currentTimeMillis()}.csv")
            file.writeText(csvContent, Charsets.UTF_8)
            file
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun shareTableAsCsv(
        context: Context,
        state: BallisticTableUiState.Success,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main
    ) {
        val file = exportTableCsv(context, state, ioDispatcher = ioDispatcher)
        if (file != null) {
            withContext(mainDispatcher) {
                shareCsvFile(context, file)
            }
        }
    }

    private fun shareCsvFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareTitle = context.getString(R.string.share_csv_title)
        val tableTitle = context.getString(R.string.ballistic_table_title)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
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
