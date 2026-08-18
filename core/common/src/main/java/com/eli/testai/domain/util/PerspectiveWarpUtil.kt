package com.eli.testai.domain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot

data class PerspectiveQuad(
    val topLeft: Offset,
    val topRight: Offset,
    val bottomRight: Offset,
    val bottomLeft: Offset
)

object PerspectiveWarpUtil {

    fun createDefaultQuad(
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int = 1000,
        bitmapHeight: Int = 1000
    ): PerspectiveQuad {
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        val drawWidth = bitmapWidth * scale
        val drawHeight = bitmapHeight * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f

        val insetX = drawWidth * 0.1f
        val insetY = drawHeight * 0.1f

        return PerspectiveQuad(
            topLeft = Offset(left + insetX, top + insetY),
            topRight = Offset(left + drawWidth - insetX, top + insetY),
            bottomRight = Offset(left + drawWidth - insetX, top + drawHeight - insetY),
            bottomLeft = Offset(left + insetX, top + drawHeight - insetY)
        )
    }

    fun isConvexQuad(quad: PerspectiveQuad): Boolean {
        val p0 = quad.topLeft
        val p1 = quad.topRight
        val p2 = quad.bottomRight
        val p3 = quad.bottomLeft

        val cp0 = (p1.x - p0.x) * (p2.y - p1.y) - (p1.y - p0.y) * (p2.x - p1.x)
        val cp1 = (p2.x - p1.x) * (p3.y - p2.y) - (p2.y - p1.y) * (p3.x - p2.x)
        val cp2 = (p3.x - p2.x) * (p0.y - p3.y) - (p3.y - p2.y) * (p0.x - p3.x)
        val cp3 = (p0.x - p3.x) * (p1.y - p0.y) - (p0.y - p3.y) * (p1.x - p0.x)

        val allPositive = cp0 > 0 && cp1 > 0 && cp2 > 0 && cp3 > 0
        val allNegative = cp0 < 0 && cp1 < 0 && cp2 < 0 && cp3 < 0

        return allPositive || allNegative
    }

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

        fun mapPoint(p: Offset): Offset {
            val bx = ((p.x - left) / scale).coerceIn(0f, bitmapWidth.toFloat())
            val by = ((p.y - top) / scale).coerceIn(0f, bitmapHeight.toFloat())
            return Offset(bx, by)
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
    context(context: Context)
    suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        applyMagicColor: Boolean = false
    ): Uri = withContext(Dispatchers.IO) {
        val uri = sourceImageUri.toUri()

        // 1. Load source bitmap safely
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        context.contentResolver.openInputStream(uri)?.use { 
            BitmapFactory.decodeStream(it, null, options)
        }
        
        var inSampleSize = 1
        while (options.outWidth / inSampleSize > 4096 || options.outHeight / inSampleSize > 4096) {
            inSampleSize *= 2
        }

        options.inJustDecodeBounds = false
        options.inSampleSize = inSampleSize
        var sourceBitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IllegalArgumentException("Failed to decode bitmap from URI")

        // 2. Handle EXIF rotation
        var orientation = ExifInterface.ORIENTATION_NORMAL
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            val exif = ExifInterface(inputStream)
            orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
        
        val rotationDegrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        
        if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            val rotatedBitmap = Bitmap.createBitmap(
                sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true
            )
            if (rotatedBitmap != sourceBitmap) {
                sourceBitmap.recycle()
                sourceBitmap = rotatedBitmap
            }
        }

        // 3. Map canvas quad to bitmap pixel quad
        val bitmapQuad = canvasToBitmapQuad(
            quad,
            canvasWidth,
            canvasHeight,
            sourceBitmap.width,
            sourceBitmap.height
        )

        // 4. Perform single-pass homography warp & crop to output rectangle dimensions
        val outputBitmap = withContext(Dispatchers.Default) {
            val pTL = bitmapQuad.topLeft
            val pTR = bitmapQuad.topRight
            val pBR = bitmapQuad.bottomRight
            val pBL = bitmapQuad.bottomLeft

            val topEdge = hypot(pTR.x - pTL.x, pTR.y - pTL.y)
            val bottomEdge = hypot(pBR.x - pBL.x, pBR.y - pBL.y)
            val leftEdge = hypot(pBL.x - pTL.x, pBL.y - pTL.y)
            val rightEdge = hypot(pBR.x - pTR.x, pBR.y - pTR.y)

            // Dynamic output size based on maximum edge length
            val targetW = maxOf(topEdge, bottomEdge).toInt().coerceIn(100, 4096)
            val targetH = maxOf(leftEdge, rightEdge).toInt().coerceIn(100, 4096)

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

        // 5. Save output image
        val timestamp = System.currentTimeMillis()
        val outputFile = File(context.cacheDir, "camscanner_$timestamp.jpg")
        FileOutputStream(outputFile).use { out ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        val outExif = ExifInterface(outputFile.absolutePath)
        outExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        outExif.saveAttributes()

        outputBitmap.recycle()

        Uri.fromFile(outputFile)
    }
}


