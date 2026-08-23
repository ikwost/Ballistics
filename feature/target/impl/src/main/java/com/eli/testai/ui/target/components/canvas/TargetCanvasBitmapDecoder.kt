package com.eli.testai.ui.target.components.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import com.eli.testai.core.common.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Exhaustive visual state representation for Target Canvas image decoding.
 */
@Immutable
sealed interface TargetBitmapState {

    /**
     * No target photo is selected (targetImageUri is null).
     * Renders TargetCanvasEmptyState.
     */
    @Immutable
    data object Empty : TargetBitmapState

    /**
     * Image is actively being imported, cached to disk, or decoded on Dispatchers.IO.
     * Renders TargetCanvasLoadingOverlay.
     */
    @Immutable
    data object Loading : TargetBitmapState

    /**
     * Bitmap decoded, EXIF-oriented, and ready for sub-millimeter precision canvas rendering.
     * Renders TargetCanvasOverlay.
     */
    @Immutable
    data class Success(val bitmap: ImageBitmap) : TargetBitmapState

    /**
     * Decoding failed due to I/O error, corrupt file format, or memory constraints.
     * Triggers Snackbar notification and falls back to empty state.
     */
    @Immutable
    data class Error(val message: String) : TargetBitmapState
}

@Composable
fun rememberTargetBitmapState(
    targetImageUri: String?,
    imageRotationDegrees: Float,
    isExternalProcessing: Boolean = false
): TargetBitmapState {
    val context = LocalContext.current

    return produceState<TargetBitmapState>(
        initialValue = when {
            targetImageUri == null && !isExternalProcessing -> TargetBitmapState.Empty
            else -> TargetBitmapState.Loading
        },
        key1 = targetImageUri,
        key2 = imageRotationDegrees,
        key3 = isExternalProcessing
    ) {
        if (targetImageUri == null && !isExternalProcessing) {
            value = TargetBitmapState.Empty
            return@produceState
        }

        if (isExternalProcessing) {
            value = TargetBitmapState.Loading
            return@produceState
        }

        value = TargetBitmapState.Loading

        val decoded = withContext(Dispatchers.IO) {
            decodeTargetImageSafely(context, targetImageUri!!, imageRotationDegrees)
        }

        value = if (decoded != null) {
            TargetBitmapState.Success(decoded)
        } else {
            TargetBitmapState.Error(context.getString(R.string.err_target_image_load_failed))
        }
    }.value
}

@Composable
fun rememberTargetBitmap(
    targetImageUri: String?,
    imageRotationDegrees: Float
): ImageBitmap? {
    return when (val state = rememberTargetBitmapState(targetImageUri, imageRotationDegrees)) {
        is TargetBitmapState.Success -> state.bitmap
        else -> null
    }
}

fun decodeTargetImageSafely(
    context: Context,
    targetImageUri: String,
    imageRotationDegrees: Float
): ImageBitmap? {
    return try {
        val uri = Uri.parse(targetImageUri)
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }

        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (!file.exists() || file.length() == 0L) return null
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
        }

        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        var sampleSize = 1
        val reqWidth = 2048
        val reqHeight = 2048
        if (boundsOptions.outHeight > reqHeight || boundsOptions.outWidth > reqWidth) {
            val halfHeight = boundsOptions.outHeight / 2
            val halfWidth = boundsOptions.outWidth / 2
            while (halfHeight / sampleSize >= reqHeight && halfWidth / sampleSize >= reqWidth) {
                sampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val rawBitmap: Bitmap? = if (uri.scheme == "file" && uri.path != null) {
            (try {
                BitmapFactory.decodeFile(uri.path, decodeOptions)
            } catch (_: Throwable) {
                null
            }) ?: context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: if (uri.path != null) {
                try {
                    BitmapFactory.decodeFile(uri.path, decodeOptions)
                } catch (_: Throwable) {
                    null
                }
            } else null
        }

        if (rawBitmap == null) null
        else {
            val exifOrientation = try {
                val exif = if (uri.scheme == "file" && uri.path != null) {
                    ExifInterface(uri.path!!)
                } else {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        ExifInterface(pfd.fileDescriptor)
                    }
                }
                exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val baseDegrees = when (exifOrientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            val totalRotation = (baseDegrees + imageRotationDegrees) % 360f

            if (totalRotation != 0f) {
                val matrix = Matrix().apply { postRotate(totalRotation) }
                val rotatedBitmap = Bitmap.createBitmap(
                    rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
                )
                if (rotatedBitmap != rawBitmap) {
                    rawBitmap.recycle()
                }
                rotatedBitmap.asImageBitmap()
            } else {
                rawBitmap.asImageBitmap()
            }
        }
    } catch (_: OutOfMemoryError) {
        System.gc()
        null
    } catch (e: Exception) {
        null
    }
}


