package com.eli.ballisticspec.data.scanner

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Robolectric decode/warp/encode cost; device-native bitmap allocations need separate profiling. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PerspectiveWarpPerformanceProbeTest {
    @Test
    fun record2048PixelPerspectiveWarpCost() = runTest {
        println("PROBE_ENV java.version=${System.getProperty("java.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} java.home=${System.getProperty("java.home")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")} host=${System.getenv("COMPUTERNAME") ?: "unknown"} robolectric.sdk=${android.os.Build.VERSION.SDK_INT} graphics.mode.property=${System.getProperty("robolectric.graphicsMode") ?: "unset(default)"}")
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = File(context.cacheDir, "warp_probe_source.jpg")
        val bitmap = Bitmap.createBitmap(2048, 2048, Bitmap.Config.ARGB_8888)
        FileOutputStream(source).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        val quad = PerspectiveQuad(
            topLeft = PointF(0f, 0f), topRight = PointF(2047f, 0f),
            bottomRight = PointF(2047f, 2047f), bottomLeft = PointF(0f, 2047f)
        )
        suspend fun warp() {
            val outputUri = PerspectiveWarpUtil.applyDocumentScan(
                context = context,
                sourceImageUri = source.toURI().toString(),
                quad = quad,
                canvasWidth = 2048f,
                canvasHeight = 2048f,
                applyMagicColor = false
            )
            File(outputUri.path!!).delete()
        }
        try {
            repeat(3) { warp() }
            val timesNs = LongArray(9)
            for (i in timesNs.indices) {
                val start = System.nanoTime()
                warp()
                timesNs[i] = System.nanoTime() - start
            }
            val sorted = timesNs.sorted()
            println(String.format(
                Locale.US,
                "BITMAP_PROBE 2048_source_2047_quad n=9 median_ms=%.6f p90_ms=%.6f min_ms=%.6f max_ms=%.6f samples_ns=%s native_allocations=NOT_RUN",
                sorted[4] / 1e6, sorted[7] / 1e6, sorted.first() / 1e6, sorted.last() / 1e6,
                timesNs.joinToString(",")
            ))
        } finally {
            source.delete()
        }
    }
}
