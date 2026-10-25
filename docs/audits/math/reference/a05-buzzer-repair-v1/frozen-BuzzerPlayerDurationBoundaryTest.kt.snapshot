package com.eli.ballisticspec.shottimer.audio

import io.mockk.unmockkAll
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [BuzzerFallbackShadow::class])
class BuzzerPlayerDurationBoundaryTest {
    @After fun cleanup() = unmockkAll()

    private fun validCustom(start: Boolean) = runTest {
        val boundary = BuzzerBoundaryFixture()
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        try {
            if (start) player.playStartBuzzer(44_740) else player.playParBuzzer(44_740)
            assertEquals(listOf(2_147_520), boundary.buffers.map { it.size })
            assertEquals(listOf(4_295_040), boundary.bufferSizesBytes)
            assertEquals(1, boundary.count("track.play"))
            assertEquals(1, boundary.releases)
            assertEquals(0, boundary.count("fallback.construct"))
        } finally {
            boundary.capture("custom44740 start=$start")
        }
    }

    private fun invalid(start: Boolean, duration: Int) = runTest {
        val boundary = BuzzerBoundaryFixture()
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        val failure = try {
            if (start) player.playStartBuzzer(duration) else player.playParBuzzer(duration)
            null
        } catch (error: Throwable) {
            error
        }
        boundary.capture("invalid start=$start duration=$duration error=${failure?.javaClass?.name}")
        assertTrue("Expected explicit IllegalArgumentException before Android effects, actual=${failure?.javaClass?.name} events=${boundary.events}",
            failure is IllegalArgumentException && boundary.events.isEmpty() && boundary.buffers.isEmpty())
    }

    @Test fun start44740MillisecondsUsesLongSampleArithmetic() = validCustom(true)
    @Test fun par44740MillisecondsUsesLongSampleArithmetic() = validCustom(false)
    @Test fun startNegativeRejectedBeforeAndroidEffects() = invalid(true, -1)
    @Test fun parNegativeRejectedBeforeAndroidEffects() = invalid(false, -1)
    @Test fun startZeroRejectedBeforeAndroidEffects() = invalid(true, 0)
    @Test fun parZeroRejectedBeforeAndroidEffects() = invalid(false, 0)
    @Test fun startUnrepresentableSamplesRejectedBeforeAllocation() = invalid(true, Int.MAX_VALUE)
    @Test fun parUnrepresentableSamplesRejectedBeforeAllocation() = invalid(false, Int.MAX_VALUE)
    // At48k old Int multiplication wraps to32000 =>32 samples: no giant allocation in RED.
    @Test fun startUnrepresentablePcmBytesRejectedBeforeAllocation() = invalid(true, 22_369_622)
    @Test fun parUnrepresentablePcmBytesRejectedBeforeAllocation() = invalid(false, 22_369_622)

    @Test fun serviceStartPresetPcmCompatibilityCapture() = runTest {
        val boundary = BuzzerBoundaryFixture()
        BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler)).playStartBuzzer()
        boundary.capture("preset-start200")
        assertEquals("cf31249bf939fbf658562cf81c52389395c0106f4d8c06bff2765b83933d03f4", BuzzerBoundaryFixture.pcmHash(boundary.buffers.single()))
        assertEquals(listOf(9600), boundary.buffers.map { it.size })
        assertEquals(listOf(19200), boundary.bufferSizesBytes)
        assertEquals(1, boundary.releases)
    }

    @Test fun serviceParPresetPcmCompatibilityCapture() = runTest {
        val boundary = BuzzerBoundaryFixture()
        BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler)).playParBuzzer()
        boundary.capture("preset-par150")
        assertEquals("b9f9f55168da39c7f48715e0449588572fcb77bfbc21a163b6305dc43950be6e", BuzzerBoundaryFixture.pcmHash(boundary.buffers.single()))
        assertEquals(listOf(7200), boundary.buffers.map { it.size })
        assertEquals(listOf(14400), boundary.bufferSizesBytes)
        assertEquals(1, boundary.releases)
    }

    @Test fun serviceCompletionPresetPcmCompatibilityCapture() = runTest {
        val boundary = BuzzerBoundaryFixture()
        BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler)).playCompletionBuzzer()
        boundary.capture("preset-completion80")
        assertEquals("0f04d252c1848464e93641a11fd28bac6853a109c1e9c672fb70ae926fd18c25", BuzzerBoundaryFixture.pcmHash(boundary.buffers[0]))
        assertEquals("0f04d252c1848464e93641a11fd28bac6853a109c1e9c672fb70ae926fd18c25", BuzzerBoundaryFixture.pcmHash(boundary.buffers[1]))
        assertEquals(listOf(3840,3840), boundary.buffers.map { it.size })
        assertEquals(listOf(7680,7680), boundary.bufferSizesBytes)
        assertEquals(2, boundary.releases)
        assertEquals(BuzzerBoundaryFixture.pcmHash(boundary.buffers[0]), BuzzerBoundaryFixture.pcmHash(boundary.buffers[1]))
    }
}
