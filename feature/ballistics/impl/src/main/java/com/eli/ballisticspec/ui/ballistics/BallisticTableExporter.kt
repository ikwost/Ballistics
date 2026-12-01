package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.domain.export.BallisticCsvEncoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
    ): String = BallisticCsvEncoder.exportToRfc4180Csv(points, visibleColumns)

    suspend fun exportTableCsv(
        context: Context,
        state: BallisticTableUiState.Success,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): File? = withContext(ioDispatcher) {
        try {
            val activeColumns = BallisticColumn.entries.filter { state.selectedColumns.contains(it) }
            val csvContent = BallisticCsvEncoder.encodeLiveCsv(
                points = state.result.points,
                visibleColumns = activeColumns,
                isMetric = state.result.params.unitSystem.isMetric
            )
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
