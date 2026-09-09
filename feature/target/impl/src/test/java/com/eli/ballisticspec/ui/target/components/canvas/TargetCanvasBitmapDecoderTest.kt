package com.eli.ballisticspec.ui.target.components.canvas

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetCanvasBitmapDecoderTest {

    @Test
    fun calculateInSampleSize_whenImageSmallerThanMaxDimension_returnsOne() {
        val sampleSize = calculateInSampleSize(rawWidth = 1920, rawHeight = 1080, maxDimension = 2048)
        assertEquals(1, sampleSize)
    }

    @Test
    fun calculateInSampleSize_whenImageExactMaxDimension_returnsOne() {
        val sampleSize = calculateInSampleSize(rawWidth = 2048, rawHeight = 1536, maxDimension = 2048)
        assertEquals(1, sampleSize)
    }

    @Test
    fun calculateInSampleSize_whenImageTwiceMaxDimension_returnsTwo() {
        val sampleSize = calculateInSampleSize(rawWidth = 4000, rawHeight = 3000, maxDimension = 2048)
        assertEquals(2, sampleSize)
    }

    @Test
    fun calculateInSampleSize_whenImageFourTimesMaxDimension_returnsFour() {
        val sampleSize = calculateInSampleSize(rawWidth = 8000, rawHeight = 6000, maxDimension = 2048)
        assertEquals(4, sampleSize)
    }

    @Test
    fun calculateInSampleSize_portraitOrientation_computesBasedOnLongestEdge() {
        val sampleSize = calculateInSampleSize(rawWidth = 3000, rawHeight = 4000, maxDimension = 2048)
        assertEquals(2, sampleSize)
    }

    @Test
    fun calculateInSampleSize_squareImage_computesCorrectly() {
        val sampleSize = calculateInSampleSize(rawWidth = 4096, rawHeight = 4096, maxDimension = 2048)
        assertEquals(2, sampleSize)
    }
}
