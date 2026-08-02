package com.eli.testai.domain.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.geometry.Offset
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

data class CropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

object PerspectiveWarpUtil {

    fun createDefaultCropRect(
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int = 1000,
        bitmapHeight: Int = 1000
    ): CropRect {
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        val drawWidth = bitmapWidth * scale
        val drawHeight = bitmapHeight * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f

        val insetX = drawWidth * 0.1f
        val insetY = drawHeight * 0.1f

        return CropRect(
            left = left + insetX,
            top = top + insetY,
            right = left + drawWidth - insetX,
            bottom = top + drawHeight - insetY
        )
    }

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

    suspend fun applyPerspectiveWarp(
        context: Context,
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float
    ): Uri = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceImageUri)

        // 1. Load the source bitmap from URI with inSampleSize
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

        // 2. Read EXIF orientation and apply rotation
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

        // 3. Convert canvas-coordinate quad to bitmap-pixel coordinates
        val bitmapQuad = canvasToBitmapQuad(
            quad,
            canvasWidth,
            canvasHeight,
            sourceBitmap.width,
            sourceBitmap.height
        )

        // 4. Calculate 4-point homography matrix rectifying perspective while preserving the full photo
        val outputBitmap = withContext(Dispatchers.Default) {
            val pTL = bitmapQuad.topLeft
            val pTR = bitmapQuad.topRight
            val pBR = bitmapQuad.bottomRight
            val pBL = bitmapQuad.bottomLeft

            val topEdge = hypot(pTR.x - pTL.x, pTR.y - pTL.y)
            val bottomEdge = hypot(pBR.x - pBL.x, pBR.y - pBL.y)
            val leftEdge = hypot(pBL.x - pTL.x, pBL.y - pTL.y)
            val rightEdge = hypot(pBR.x - pTR.x, pBR.y - pTR.y)

            val refW = maxOf(topEdge, bottomEdge)
            val refH = maxOf(leftEdge, rightEdge)

            val srcQuad = floatArrayOf(
                pTL.x, pTL.y,
                pTR.x, pTR.y,
                pBR.x, pBR.y,
                pBL.x, pBL.y
            )
            val dstQuad = floatArrayOf(
                0f, 0f,
                refW, 0f,
                refW, refH,
                0f, refH
            )

            val matrix = Matrix()
            matrix.setPolyToPoly(srcQuad, 0, dstQuad, 0, 4)

            // Map full photo outer corners through matrix to calculate total uncropped canvas bounds
            val bmpW = sourceBitmap.width.toFloat()
            val bmpH = sourceBitmap.height.toFloat()
            val outerSrc = floatArrayOf(0f, 0f, bmpW, 0f, bmpW, bmpH, 0f, bmpH)
            val outerDst = FloatArray(8)
            matrix.mapPoints(outerDst, outerSrc)

            val minX = minOf(outerDst[0], outerDst[2], outerDst[4], outerDst[6])
            val maxX = maxOf(outerDst[0], outerDst[2], outerDst[4], outerDst[6])
            val minY = minOf(outerDst[1], outerDst[3], outerDst[5], outerDst[7])
            val maxY = maxOf(outerDst[1], outerDst[3], outerDst[5], outerDst[7])

            val outWidth = (maxX - minX).toInt().coerceIn(100, 4096)
            val outHeight = (maxY - minY).toInt().coerceIn(100, 4096)

            // Post-translate matrix to shift entire transformed photo into [0, outWidth] x [0, outHeight]
            matrix.postTranslate(-minX, -minY)

            val outBmp = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(outBmp)
            val paint = Paint().apply { isFilterBitmap = true }

            canvas.drawBitmap(sourceBitmap, matrix, paint)
            outBmp
        }

        // 5. Recycle source bitmap
        sourceBitmap.recycle()

        // 6. Save output bitmap as JPEG
        val timestamp = System.currentTimeMillis()
        val outputFile = File(context.cacheDir, "perspective_warp_$timestamp.jpg")
        FileOutputStream(outputFile).use { out ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        // 7. Set EXIF orientation to ORIENTATION_NORMAL
        val outExif = ExifInterface(outputFile.absolutePath)
        outExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        outExif.saveAttributes()

        // 8. Recycle output bitmap
        outputBitmap.recycle()

        // 9. Return Uri
        Uri.fromFile(outputFile)
    }

    suspend fun applyImageCrop(
        context: Context,
        sourceImageUri: String,
        cropRect: CropRect,
        canvasWidth: Float,
        canvasHeight: Float
    ): Uri = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceImageUri)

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
        } ?: throw IllegalArgumentException("Failed to decode bitmap for cropping")

        // Read EXIF orientation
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

        // Map canvas coordinates to bitmap pixel coordinates
        val scale = minOf(canvasWidth / sourceBitmap.width.toFloat(), canvasHeight / sourceBitmap.height.toFloat())
        val drawWidth = sourceBitmap.width * scale
        val leftOffset = (canvasWidth - drawWidth) / 2f
        val topOffset = 0f

        val cropX = (((cropRect.left - leftOffset) / scale).toInt()).coerceIn(0, sourceBitmap.width - 1)
        val cropY = (((cropRect.top - topOffset) / scale).toInt()).coerceIn(0, sourceBitmap.height - 1)
        val cropW = (((cropRect.right - cropRect.left) / scale).toInt()).coerceIn(10, sourceBitmap.width - cropX)
        val cropH = (((cropRect.bottom - cropRect.top) / scale).toInt()).coerceIn(10, sourceBitmap.height - cropY)

        val croppedBitmap = Bitmap.createBitmap(sourceBitmap, cropX, cropY, cropW, cropH)
        if (croppedBitmap != sourceBitmap) {
            sourceBitmap.recycle()
        }

        val timestamp = System.currentTimeMillis()
        val outputFile = File(context.cacheDir, "crop_$timestamp.jpg")
        FileOutputStream(outputFile).use { out ->
            croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        val outExif = ExifInterface(outputFile.absolutePath)
        outExif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        outExif.saveAttributes()

        croppedBitmap.recycle()

        Uri.fromFile(outputFile)
    }
}
