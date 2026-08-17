package com.eli.testai.ui.target.components.canvas

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberTargetBitmap(
    targetImageUri: String?,
    imageRotationDegrees: Float
): ImageBitmap? {
    val context = LocalContext.current

    return produceState<ImageBitmap?>(
        initialValue = null,
        key1 = targetImageUri,
        key2 = imageRotationDegrees
    ) {
        val decoded = if (targetImageUri == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                decodeTargetImage(context, targetImageUri, imageRotationDegrees)
            }
        }
        value = decoded
        awaitDispose {
            value = null
        }
    }.value
}

private fun decodeTargetImage(
    context: Context,
    targetImageUri: String,
    imageRotationDegrees: Float
): ImageBitmap? {
    return try {
        val uri = Uri.parse(targetImageUri)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        if (uri.scheme == "file") {
            BitmapFactory.decodeFile(uri.path, options)
        } else {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }

        var sampleSize = 1
        val reqWidth = 2048
        val reqHeight = 2048
        if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
            val halfHeight = options.outHeight / 2
            val halfWidth = options.outWidth / 2
            while (halfHeight / sampleSize >= reqHeight && halfWidth / sampleSize >= reqWidth) {
                sampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = if (uri.scheme == "file") {
            BitmapFactory.decodeFile(uri.path, decodeOptions)
        } else {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOptions) }
        }

        if (rawBitmap == null) null
        else {
            val exifOrientation = try {
                val exif = if (uri.scheme == "file") {
                    ExifInterface(uri.path ?: "")
                } else {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        ExifInterface(pfd.fileDescriptor)
                    }
                }
                exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    ?: ExifInterface.ORIENTATION_NORMAL
            } catch (e: Exception) {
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
                val rotatedBitmap = android.graphics.Bitmap.createBitmap(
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
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}


