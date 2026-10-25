package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File

private class FakeDocumentScannerEngine(
    var shouldFail: Boolean = false,
    var shouldCancel: Boolean = false,
    var returnedUri: String = "file:///data/user/0/com.eli.ballisticspec/cache/cropped.jpg"
) : DocumentScannerEngine {
    var lastSourceUri: String? = null
    var lastQuad: PerspectiveQuad? = null
    var lastImageRotationDegrees: Float = 0f
    var lastApplyMagicColor: Boolean = false

    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float,
        applyMagicColor: Boolean
    ): String {
        if (shouldCancel) {
            throw CancellationException("Crop cancelled")
        }
        if (shouldFail) {
            throw IllegalStateException("Cropping failed due to invalid matrix")
        }
        lastSourceUri = sourceImageUri
        lastQuad = quad
        lastImageRotationDegrees = imageRotationDegrees
        lastApplyMagicColor = applyMagicColor
        return returnedUri
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CropTargetDocumentUseCaseTest {

    private lateinit var fakeEngine: FakeDocumentScannerEngine
    private lateinit var useCase: CropTargetDocumentUseCase
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        fakeEngine = FakeDocumentScannerEngine()
        useCase = CropTargetDocumentUseCase(
            scannerEngine = fakeEngine,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `invoke with valid quad executes scan and returns Result Success with cropped URI`() = runTest {
        val quad = PerspectiveQuad(
            topLeft = PointF(10f, 10f),
            topRight = PointF(90f, 10f),
            bottomRight = PointF(90f, 90f),
            bottomLeft = PointF(10f, 90f)
        )

        val result = useCase(
            sourceImageUri = "file:///original.jpg",
            quad = quad,
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            applyMagicColor = true
        )

        assertTrue(result is Result.Success)
        assertEquals("file:///data/user/0/com.eli.ballisticspec/cache/cropped.jpg", (result as Result.Success).data)
        assertEquals("file:///original.jpg", fakeEngine.lastSourceUri)
        assertEquals(quad, fakeEngine.lastQuad)
        assertTrue(fakeEngine.lastApplyMagicColor)
    }

    @Test
    fun `invoke when engine throws exception returns Result Error WRITE_FAILED`() = runTest {
        fakeEngine.shouldFail = true
        val quad = PerspectiveQuad(
            topLeft = PointF(0f, 0f),
            topRight = PointF(1f, 0f),
            bottomRight = PointF(1f, 1f),
            bottomLeft = PointF(0f, 1f)
        )

        val result = useCase(
            sourceImageUri = "file:///invalid.jpg",
            quad = quad,
            canvasWidth = 500f,
            canvasHeight = 500f,
            applyMagicColor = false
        )

        assertTrue(result is Result.Error)
        assertEquals(DataError.LocalDatabase.WRITE_FAILED, (result as Result.Error).error)
    }

    @Test
    fun `invoke propagates cancellation instead of reporting a failed crop`() = runTest {
        fakeEngine.shouldCancel = true
        val quad = PerspectiveQuad(
            topLeft = PointF(0f, 0f),
            topRight = PointF(1f, 0f),
            bottomRight = PointF(1f, 1f),
            bottomLeft = PointF(0f, 1f)
        )
        try {
            useCase(
                sourceImageUri = "file:///cancelled.jpg",
                quad = quad,
                canvasWidth = 500f,
                canvasHeight = 500f,
                applyMagicColor = false
            )
            fail("Cancellation must escape the crop use case")
        } catch (e: CancellationException) {
            assertEquals("Crop cancelled", e.message)
        }
    }

    @Test
    fun `late cancellation never strands an undelivered crop result`() {
        val callerScheduler = TestCoroutineScheduler()
        val ioScheduler = TestCoroutineScheduler()
        val callerDispatcher = StandardTestDispatcher(callerScheduler)
        val ioDispatcher = StandardTestDispatcher(ioScheduler)
        val output = File.createTempFile("crop_usecase_late_", ".jpg")
        output.delete()
        val engine = object : DocumentScannerEngine {
            override suspend fun applyDocumentScan(
                sourceImageUri: String,
                quad: PerspectiveQuad,
                canvasWidth: Float,
                canvasHeight: Float,
                imageRotationDegrees: Float,
                applyMagicColor: Boolean
            ): String {
                output.writeText("cropped")
                return output.toURI().toString()
            }
        }
        val crop = CropTargetDocumentUseCase(engine, ioDispatcher)
        val quad = PerspectiveQuad(PointF(0f, 0f), PointF(1f, 0f), PointF(1f, 1f), PointF(0f, 1f))
        var delivered: Result<String, DataError.LocalDatabase>? = null
        val scope = CoroutineScope(SupervisorJob() + callerDispatcher)
        val job = scope.launch {
            delivered = crop("file:///source.jpg", quad, 100f, 100f, applyMagicColor = false)
        }
        try {
            callerScheduler.runCurrent()
            ioScheduler.runCurrent()
            assertTrue("The scan must create its output", output.exists())
            if (delivered == null) job.cancel()
            callerScheduler.runCurrent()
            assertTrue("A completed JPEG must have a delivered result or be deleted",
                delivered != null || !output.exists())
        } finally {
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
            output.delete()
        }
    }
}
