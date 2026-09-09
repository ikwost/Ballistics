package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeDocumentScannerEngine(
    var shouldFail: Boolean = false,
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
}
