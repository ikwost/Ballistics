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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.hypot

internal data class PerspectiveWarpPlan(
    val width: Int,
    val height: Int,
    val matrix: Matrix
)

object PerspectiveWarpUtil {

    private fun requireOrderedConvexQuad(quad: PerspectiveQuad) {
        val tl = quad.topLeft
        val tr = quad.topRight
        val br = quad.bottomRight
        val bl = quad.bottomLeft
        require(
            tl.x.isFinite() && tl.y.isFinite() &&
                tr.x.isFinite() && tr.y.isFinite() &&
                br.x.isFinite() && br.y.isFinite() &&
                bl.x.isFinite() && bl.y.isFinite()
        ) { "Crop corners must be finite" }

        val tlX = tl.x.toDouble(); val tlY = tl.y.toDouble()
        val trX = tr.x.toDouble(); val trY = tr.y.toDouble()
        val brX = br.x.toDouble(); val brY = br.y.toDouble()
        val blX = bl.x.toDouble(); val blY = bl.y.toDouble()

        val c0 = (trX - tlX) * (brY - trY) - (trY - tlY) * (brX - trX)
        val c1 = (brX - trX) * (blY - brY) - (brY - trY) * (blX - brX)
        val c2 = (blX - brX) * (tlY - blY) - (blY - brY) * (tlX - blX)
        val c3 = (tlX - blX) * (trY - tlY) - (tlY - blY) * (trX - tlX)

        require((c0 > 0.0 && c1 > 0.0 && c2 > 0.0 && c3 > 0.0) || (c0 < 0.0 && c1 < 0.0 && c2 < 0.0 && c3 < 0.0)) {
            "Crop corners must form an ordered, strictly convex quadrilateral"
        }
    }

    internal fun createWarpPlan(bitmapQuad: PerspectiveQuad): PerspectiveWarpPlan {
        requireOrderedConvexQuad(bitmapQuad)
        val pTL = bitmapQuad.topLeft
        val pTR = bitmapQuad.topRight
        val pBR = bitmapQuad.bottomRight
        val pBL = bitmapQuad.bottomLeft

        val topEdge = hypot((pTR.x - pTL.x).toDouble(), (pTR.y - pTL.y).toDouble())
        val bottomEdge = hypot((pBR.x - pBL.x).toDouble(), (pBR.y - pBL.y).toDouble())
        val leftEdge = hypot((pBL.x - pTL.x).toDouble(), (pBL.y - pTL.y).toDouble())
        val rightEdge = hypot((pBR.x - pTR.x).toDouble(), (pBR.y - pTR.y).toDouble())

        // Preserve the existing 100..2048 output-size policy, including positive subpixel crops.
        val targetW = maxOf(topEdge, bottomEdge).toInt().coerceIn(100, 2048)
        val targetH = maxOf(leftEdge, rightEdge).toInt().coerceIn(100, 2048)
        val srcQuad = floatArrayOf(pTL.x, pTL.y, pTR.x, pTR.y, pBR.x, pBR.y, pBL.x, pBL.y)
        val dstQuad = floatArrayOf(
            0f, 0f, targetW.toFloat(), 0f,
            targetW.toFloat(), targetH.toFloat(), 0f, targetH.toFloat()
        )
        val matrix = Matrix()
        require(matrix.setPolyToPoly(srcQuad, 0, dstQuad, 0, 4)) {
            "Crop perspective transform could not be constructed"
        }
        return PerspectiveWarpPlan(targetW, targetH, matrix)
    }

    fun canvasToBitmapQuad(
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int
    ): PerspectiveQuad {
        require(canvasWidth.isFinite() && canvasWidth > 0f &&
            canvasHeight.isFinite() && canvasHeight > 0f &&
            bitmapWidth > 0 && bitmapHeight > 0) { "Crop dimensions must be finite and positive" }
        requireOrderedConvexQuad(quad)
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        require(scale.isFinite() && scale > 0f) { "Crop scale must be finite and positive" }
        val drawWidth = bitmapWidth * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f

        fun mapPoint(p: PointF): PointF {
            val bx = ((p.x - left) / scale).coerceIn(0f, bitmapWidth.toFloat())
            val by = ((p.y - top) / scale).coerceIn(0f, bitmapHeight.toFloat())
            return PointF(bx, by)
        }

        val mapped = PerspectiveQuad(
            topLeft = mapPoint(quad.topLeft),
            topRight = mapPoint(quad.topRight),
            bottomRight = mapPoint(quad.bottomRight),
            bottomLeft = mapPoint(quad.bottomLeft)
        )
        requireOrderedConvexQuad(mapped)
        return mapped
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
        applyMagicColor: Boolean = false,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
    ): Uri {
        require(imageRotationDegrees.isFinite()) { "Crop rotation must be finite" }
        require(canvasWidth.isFinite() && canvasWidth > 0f &&
            canvasHeight.isFinite() && canvasHeight > 0f) { "Crop canvas must be finite and positive" }
        requireOrderedConvexQuad(quad)

        var outputFile: File? = null
        var published = false
        try {
            val result = withContext(ioDispatcher) {
                val uri = sourceImageUri.toUri()
                var sourceBitmap: Bitmap? = null
                var outputBitmap: Bitmap? = null
                try {
                    currentCoroutineContext().ensureActive()
                    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    if (uri.scheme == "file" && uri.path != null) {
                        val file = File(uri.path!!)
                        require(file.exists() && file.length() > 0L) {
                            "Source image file does not exist or is empty"
                        }
                        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, boundsOptions)
                        }
                    }
                    val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
                    require(boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
                        "Failed to read bitmap dimensions"
                    }
                    var inSampleSize = 1
                    while (maxDim / inSampleSize > 2048) inSampleSize *= 2
                    val decodeOptions = BitmapFactory.Options().apply {
                        this.inSampleSize = inSampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    currentCoroutineContext().ensureActive()
                    sourceBitmap = if (uri.scheme == "file" && uri.path != null) {
                        BitmapFactory.decodeFile(uri.path!!, decodeOptions)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, decodeOptions)
                        }
                    } ?: throw IllegalArgumentException("Failed to decode bitmap from URI")

                    val orientation = try {
                        if (uri.scheme == "file" && uri.path != null) {
                            ExifInterface(uri.path!!).getAttributeInt(
                                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                            )
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                                ExifInterface(inputStream).getAttributeInt(
                                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                                )
                            } ?: ExifInterface.ORIENTATION_NORMAL
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        ExifInterface.ORIENTATION_NORMAL
                    }
                    val flipHorizontally = orientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
                        orientation == ExifInterface.ORIENTATION_FLIP_VERTICAL ||
                        orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                        orientation == ExifInterface.ORIENTATION_TRANSVERSE
                    val exifRotation = when (orientation) {
                        ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180f
                        ExifInterface.ORIENTATION_TRANSPOSE -> 270f
                        ExifInterface.ORIENTATION_TRANSVERSE -> 90f
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                    val totalRotation = (exifRotation + imageRotationDegrees) % 360f
                    if (flipHorizontally || totalRotation != 0f) {
                        val rotation = Matrix().apply {
                            if (flipHorizontally) postScale(-1f, 1f)
                            postRotate(totalRotation)
                        }
                        val currentSource = requireNotNull(sourceBitmap)
                        val rotated = Bitmap.createBitmap(
                            currentSource, 0, 0, currentSource.width, currentSource.height, rotation, true
                        )
                        if (rotated !== currentSource) {
                            sourceBitmap = rotated
                            currentSource.recycle()
                        }
                    }

                    val drawableSource = requireNotNull(sourceBitmap)
                    val bitmapQuad = canvasToBitmapQuad(
                        quad, canvasWidth, canvasHeight, drawableSource.width, drawableSource.height
                    )
                    val plan = createWarpPlan(bitmapQuad)
                    // Keep ownership outside the dispatcher switch. If cancellation drops the
                    // Default result, the IO finally block still recycles this bitmap.
                    outputBitmap = createBitmap(plan.width, plan.height)
                    val destination = requireNotNull(outputBitmap)
                    withContext(defaultDispatcher) {
                        currentCoroutineContext().ensureActive()
                        val canvas = Canvas(destination)
                        val paint = Paint().apply { isFilterBitmap = true }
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
                        canvas.drawBitmap(drawableSource, plan.matrix, paint)
                    }

                    currentCoroutineContext().ensureActive()
                    val file = File.createTempFile("camscanner_", ".jpg", context.cacheDir)
                    outputFile = file
                    FileOutputStream(file).use { out ->
                        if (!destination.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                            throw IOException("Failed to encode cropped image")
                        }
                    }
                    currentCoroutineContext().ensureActive()
                    ExifInterface(file.absolutePath).apply {
                        setAttribute(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL.toString()
                        )
                        saveAttributes()
                    }
                    currentCoroutineContext().ensureActive()
                    Uri.fromFile(file)
                } finally {
                    outputBitmap?.recycle()
                    sourceBitmap?.recycle()
                }
            }
            // This check also covers cancellation during the IO-to-caller dispatch. A failed
            // return must remove the partially written file rather than publish its URI.
            currentCoroutineContext().ensureActive()
            published = true
            return result
        } finally {
            if (!published) outputFile?.delete()
        }
    }
}
