package com.eli.ballisticspec.ui.target.components.canvas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.eli.ballisticspec.core.common.R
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
    val errorMessage = stringResource(R.string.err_target_image_load_failed)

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
            TargetBitmapState.Error(errorMessage)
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

/**
 * Calculates optimal power-of-two inSampleSize ensuring maximum image dimension is bounded to maxDimension.
 */
fun calculateInSampleSize(
    rawWidth: Int,
    rawHeight: Int,
    maxDimension: Int = 2048
): Int {
    var inSampleSize = 1
    val maxDim = maxOf(rawWidth, rawHeight)
    while ((maxDim / inSampleSize) > maxDimension) {
        inSampleSize *= 2
    }
    return inSampleSize.coerceAtLeast(1)
}

fun decodeTargetImageSafely(
    context: Context,
    targetImageUri: String,
    imageRotationDegrees: Float
): ImageBitmap? {
    return try {
        val uri = targetImageUri.toUri()

        // Modern ImageDecoder pipeline (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = if (uri.scheme == "file" && uri.path != null) {
                    val file = File(uri.path!!)
                    if (!file.exists() || file.length() == 0L) return null
                    ImageDecoder.createSource(file)
                } else {
                    ImageDecoder.createSource(context.contentResolver, uri)
                }

                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val rawW = info.size.width
                    val rawH = info.size.height
                    val maxDim = 2048
                    if (rawW > maxDim || rawH > maxDim) {
                        val scale = minOf(maxDim.toFloat() / rawW, maxDim.toFloat() / rawH)
                        val targetW = (rawW * scale).toInt().coerceAtLeast(1)
                        val targetH = (rawH * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }

                val extraRotation = imageRotationDegrees % 360f
                if (extraRotation != 0f) {
                    val matrix = Matrix().apply { postRotate(extraRotation) }
                    val rotatedBitmap = Bitmap.createBitmap(
                        bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                    )
                    if (rotatedBitmap != bitmap) {
                        bitmap.recycle()
                    }
                    return rotatedBitmap.asImageBitmap()
                } else {
                    return bitmap.asImageBitmap()
                }
            } catch (_: Throwable) {
                // Fallback to BitmapFactory if ImageDecoder encounters platform/format issue
            }
        }

        // Legacy / Robust BitmapFactory pipeline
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

        val sampleSize = calculateInSampleSize(boundsOptions.outWidth, boundsOptions.outHeight, 2048)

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
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream)
                    }
                }
                exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val flipHorizontally = exifOrientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
                exifOrientation == ExifInterface.ORIENTATION_FLIP_VERTICAL ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
            val baseDegrees = when (exifOrientation) {
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180f
                ExifInterface.ORIENTATION_TRANSPOSE -> 270f
                ExifInterface.ORIENTATION_TRANSVERSE -> 90f
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            val totalRotation = (baseDegrees + imageRotationDegrees) % 360f

            if (flipHorizontally || totalRotation != 0f) {
                val matrix = Matrix().apply {
                    if (flipHorizontally) postScale(-1f, 1f)
                    postRotate(totalRotation)
                }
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



