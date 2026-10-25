package com.eli.ballisticspec.data.scanner

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import io.mockk.coEvery
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class AndroidDocumentScannerEngineTest {

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var engine: AndroidDocumentScannerEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        engine = AndroidDocumentScannerEngine(context, testDispatcher)
        mockkObject(PerspectiveWarpUtil)
    }

    @After
    fun teardown() {
        unmockkObject(PerspectiveWarpUtil)
    }

    @Test
    fun `applyDocumentScan calls PerspectiveWarpUtil and returns uri string`() = runTest(testDispatcher) {
        val quad = PerspectiveQuad(PointF(0f, 0f), PointF(100f, 0f), PointF(100f, 100f), PointF(0f, 100f))
        val expectedUri = android.net.Uri.parse("file://test.jpg")
        
        coEvery {
            PerspectiveWarpUtil.applyDocumentScan(context, "test_uri", quad, 100f, 100f, 90f, true)
        } returns expectedUri

        val result = engine.applyDocumentScan("test_uri", quad, 100f, 100f, 90f, true)
        
        assertEquals("file://test.jpg", result)
    }

    @Test
    fun `late cancellation never strands an undelivered crop URI`() {
        val callerScheduler = TestCoroutineScheduler()
        val ioScheduler = TestCoroutineScheduler()
        val callerDispatcher = StandardTestDispatcher(callerScheduler)
        val ioDispatcher = StandardTestDispatcher(ioScheduler)
        val scanner = AndroidDocumentScannerEngine(context, ioDispatcher)
        val quad = PerspectiveQuad(PointF(0f, 0f), PointF(100f, 0f), PointF(100f, 100f), PointF(0f, 100f))
        var output: File? = null
        var delivered: String? = null
        coEvery {
            PerspectiveWarpUtil.applyDocumentScan(context, "test_uri", quad, 100f, 100f, 0f, false)
        } coAnswers {
            File.createTempFile("scanner_adapter_late_", ".jpg", context.cacheDir).also { output = it }
                .let(android.net.Uri::fromFile)
        }

        val scope = CoroutineScope(SupervisorJob() + callerDispatcher)
        val job = scope.launch {
            delivered = scanner.applyDocumentScan("test_uri", quad, 100f, 100f, 0f, false)
        }
        try {
            callerScheduler.runCurrent()
            ioScheduler.runCurrent()
            assertTrue("The scan must create its output", output?.exists() == true)
            if (delivered == null) job.cancel()
            callerScheduler.runCurrent()
            assertTrue("A completed JPEG must have a delivered URI or be deleted",
                delivered != null || output?.exists() == false)
        } finally {
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
            output?.delete()
        }
    }
}
