package com.eli.ballisticspec.domain.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ImageAcquisitionRepositoryTest {
    @Test
    fun cameraTempImageKeepsFileAndCaptureIdentitiesSeparate() {
        val image = CameraTempImage("file:///tmp/example.jpg", "content://fixture/example.jpg")
        assertEquals("file:///tmp/example.jpg", image.fileUriString)
        assertEquals("content://fixture/example.jpg", image.captureUriString)
        assertNotEquals(image.fileUriString, image.captureUriString)
    }

    @Test
    fun portAllowsUnavailableCameraCapture() {
        val port: ImageAcquisitionRepository = object : ImageAcquisitionRepository {
            override suspend fun copyUriToCache(sourceUriString: String, prefix: String) = sourceUriString
            override fun createCameraTempImage(): CameraTempImage? = null
        }
        assertNull(port.createCameraTempImage())
    }
}
