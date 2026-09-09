package com.eli.ballisticspec.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot

object PerspectiveWarpUtil {

    fun canvasToBitmapQuad(
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int
    ): PerspectiveQuad {
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        val drawWidth = bitmapWidth * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f

        fun mapPoint(p: PointF): PointF {
            val bx = ((p.x - left) / scale).coerceIn(0f, bitmapWidth.toFloat())
            val by = ((p.y - top) / scale).coerceIn(0f, bitmapHeight.toFloat())
            return PointF(bx, by)
        }

        return PerspectiveQuad(
            topLeft = mapPoint(quad.topLeft),
            topRight = mapPoint(quad.topRight),
            bottomRight = mapPoint(quad.bottomRight),
            bottomLeft = mapPoint(quad.bottomLeft)
        )
    }

    /**
     * Unified CamScanner-style single pass perspective rectifying warp, crop, and optional Magic Color filter enhancement.
     */
    suspend fun applyDocumentScan(
        context: Context,
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float = 0f,
        applyMagicColor: Boolean = false
    ): Uri = withContext(Dispatchers.IO) {
        val uri = sourceImageUri.toUri()

        // 1. Inspect bounds safely
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (!file.exists() || file.length() == 0L) {
                throw IllegalArgumentException("Source image file does not exist or is empty")
            }
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        } else {
            context.contentResolver.openInputStream(uri)?.use { 
                BitmapFactory.decodeStream(it, null, boundsOptions)
            }
        }
        
        var inSampleSize = 1
        val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        while ((maxDim / inSampleSize) > 2048) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        // 2. Decode source bitmap
        var sourceBitmap: Bitmap = if (uri.scheme == "file" && uri.path != null) {
            BitmapFactory.decodeFile(uri.path!!, decodeOptions)
        } else {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            }
        } ?: throw IllegalArgumentException("Failed to decode bitmap from URI")

        // 3. Handle EXIF and user manual rotation safely
        val orientation = try {
            if (uri.scheme == "file" && uri.path != null) {
                ExifInterface(uri.path!!).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } else {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    ExifInterface(inputStream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            }
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        
        val exifRotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        
        val totalRotation = (exifRotation + imageRotationDegrees) % 360f

        if (totalRotation != 0f) {
            val matrix = Matrix().apply { postRotate(totalRotation) }
            val rotatedBitmap = Bitmap.createBitmap(
                sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true
            )
            if (rotatedBitmap != sourceBitmap) {
                sourceBitmap.recycle()
                sourceBitmap = rotatedBitmap
            }
        }

        // 4. Map canvas quad to bitmap pixel quad
        val bitmapQuad = canvasToBitmapQuad(
            quad,
            canvasWidth,
            canvasHeight,
            sourceBitmap.width,
            sourceBitmap.height
        )

        // 5. Perform single-pass homography warp & crop to output rectangle dimensions
        val outputBitmap = withContext(Dispatchers.Default) {
            val pTL = bitmapQuad.topLeft
            val pTR = bitmapQuad.topRight
            val pBR = bitmapQuad.bottomRight
            val pBL = bitmapQuad.bottomLeft

            val topEdge = hypot((pTR.x - pTL.x).toDouble(), (pTR.y - pTL.y).toDouble()).toFloat()
            val bottomEdge = hypot((pBR.x - pBL.x).toDouble(), (pBR.y - pBL.y).toDouble()).toFloat()
            val leftEdge = hypot((pBL.x - pTL.x).toDouble(), (pBL.y - pTL.y).toDouble()).toFloat()
            val rightEdge = hypot((pBR.x - pTR.x).toDouble(), (pBR.y - pTR.y).toDouble()).toFloat()

            // Dynamic output size bounded to 2048px maximum for fast, crisp canvas rendering
            val maxOutputDim = 2048
            val targetW = maxOf(topEdge, bottomEdge).toInt().coerceIn(100, maxOutputDim)
            val targetH = maxOf(leftEdge, rightEdge).toInt().coerceIn(100, maxOutputDim)

            val srcQuad = floatArrayOf(
                pTL.x, pTL.y,
                pTR.x, pTR.y,
                pBR.x, pBR.y,
                pBL.x, pBL.y
            )
            val dstQuad = floatArrayOf(
                0f, 0f,
                targetW.toFloat(), 0f,
                targetW.toFloat(), targetH.toFloat(),
                0f, targetH.toFloat()
            )

            val matrix = Matrix()
            matrix.setPolyToPoly(srcQuad, 0, dstQuad, 0, 4)

            val outBmp = createBitmap(targetW, targetH)
            val canvas = Canvas(outBmp)
            val paint = Paint().apply { isFilterBitmap = true }

            // Optional CamScanner "Magic Color" contrast & sharpening filter
            if (applyMagicColor) {
                val contrast = 1.35f
                val brightness = 10f
                val cm = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, brightness,
                        0f, contrast, 0f, 0f, brightness,
                        0f, 0f, contrast, 0f, brightness,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }

            canvas.drawBitmap(sourceBitmap, matrix, paint)
            outBmp
        }

        sourceBitmap.recycle()

        // 6. Save output image with optimized JPEG quality
        val timestamp = System.currentTimeMillis()
        val outputFile = File(context.cacheDir, "camscanner_$timestamp.jpg")
        FileOutputStream(outputFile).use { out ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }

        val outExif = ExifInterface(outputFile.absolutePath)
        outExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        outExif.saveAttributes()

        outputBitmap.recycle()

        Uri.fromFile(outputFile)
    }
}

