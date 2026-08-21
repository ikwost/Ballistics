package com.eli.testai.data.scanner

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
import com.eli.testai.core.model.PointF
import com.eli.testai.domain.scanner.PerspectiveQuad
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

            val topEdge = hypot((pTR.x - pTL.x).toDouble(), (pTR.y - pTL.y).toDouble()).toFloat()
            val bottomEdge = hypot((pBR.x - pBL.x).toDouble(), (pBR.y - pBL.y).toDouble()).toFloat()
            val leftEdge = hypot((pBL.x - pTL.x).toDouble(), (pBL.y - pTL.y).toDouble()).toFloat()
            val rightEdge = hypot((pBR.x - pTR.x).toDouble(), (pBR.y - pTR.y).toDouble()).toFloat()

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
