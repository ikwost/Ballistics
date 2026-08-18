package com.eli.testai.data.scanner

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.PerspectiveWarpUtil
import io.mockk.coEvery
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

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
        val quad = PerspectiveQuad(androidx.compose.ui.geometry.Offset.Unspecified, androidx.compose.ui.geometry.Offset.Unspecified, androidx.compose.ui.geometry.Offset.Unspecified, androidx.compose.ui.geometry.Offset.Unspecified)
        val expectedUri = android.net.Uri.parse("file://test.jpg")
        
        coEvery {
            with(context) {
                PerspectiveWarpUtil.applyDocumentScan("test_uri", quad, 100f, 100f, true)
            }
        } returns expectedUri

        val result = engine.applyDocumentScan("test_uri", quad, 100f, 100f, true)
        
        assertEquals("file://test.jpg", result)
    }
}
