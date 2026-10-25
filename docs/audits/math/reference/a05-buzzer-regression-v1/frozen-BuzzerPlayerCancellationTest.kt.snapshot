package com.eli.ballisticspec.shottimer.audio

import io.mockk.unmockkAll
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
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
class BuzzerPlayerCancellationTest {
    @After fun cleanup() = unmockkAll()

    @Test fun startCancellationReleasesOnceWithoutPostCancelHapticOrFallback() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        val job = launch { player.playStartBuzzer() }
        runCurrent()
        assertEquals(1, boundary.count("track.play"))
        assertEquals(1, boundary.count("haptic"))
        val before = boundary.events.size
        job.cancel()
        runCurrent()
        boundary.capture("start-cancel before=$before post=${boundary.events.drop(before)}")
        assertEquals(1, boundary.releases)
        assertEquals("Cancellation must add cleanup only", listOf("track.release"), boundary.events.drop(before))
    }

    @Test fun parCancellationReleasesOnceWithoutPostCancelHapticOrFallback() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        val job = launch { player.playParBuzzer() }
        runCurrent()
        assertEquals(1, boundary.count("track.play"))
        assertEquals(1, boundary.count("haptic"))
        val before = boundary.events.size
        job.cancel()
        runCurrent()
        boundary.capture("par-cancel before=$before post=${boundary.events.drop(before)}")
        assertEquals(1, boundary.releases)
        assertEquals("Cancellation must add cleanup only", listOf("track.release"), boundary.events.drop(before))
    }

    @Test fun completionFirstBurstCancellationDoesNotConstructSecondTrack() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        val job = launch { player.playCompletionBuzzer() }
        runCurrent()
        assertEquals(1, boundary.count("track.play"))
        val before = boundary.events.size
        job.cancel()
        runCurrent()
        boundary.capture("completion-cancel post=${boundary.events.drop(before)}")
        assertEquals(1, boundary.releases)
        assertEquals(1, boundary.count("track.builder"))
        assertEquals(1, boundary.count("haptic"))
        assertEquals(listOf("track.release"), boundary.events.drop(before))
    }

    @Test fun fallbackCancellationReleasesOnceWithoutStartingAnotherTone() = runTest {
        val boundary = BuzzerBoundaryFixture().apply { failAudioBuild = true }
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        val job = launch { player.playStartBuzzer() }
        runCurrent()
        assertEquals(1, boundary.count("fallback.construct"))
        assertEquals(1, boundary.count("fallback.start"))
        val before = boundary.events.size
        job.cancel()
        runCurrent()
        boundary.capture("fallback-cancel post=${boundary.events.drop(before)}")
        assertEquals(listOf("fallback.release"), boundary.events.drop(before))
        assertEquals(0, boundary.releases)
    }

    @Test fun ordinaryBuildFailureStillStartsAndReleasesOneFallback() = runTest {
        val boundary = BuzzerBoundaryFixture().apply { failAudioBuild = true }
        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        player.playParBuzzer()
        boundary.capture("ordinary-build-failure")
        assertEquals(1, boundary.count("track.build"))
        assertEquals(1, boundary.count("haptic"))
        assertEquals(1, boundary.count("fallback.construct"))
        assertEquals(1, boundary.count("fallback.start"))
        assertEquals(1, boundary.count("fallback.release"))
        assertEquals(0, boundary.releases)
    }
}
