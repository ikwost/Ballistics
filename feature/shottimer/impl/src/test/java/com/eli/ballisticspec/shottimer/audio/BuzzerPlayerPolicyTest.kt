package com.eli.ballisticspec.shottimer.audio

import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioTimestamp
import android.os.SystemClock
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [BuzzerFallbackShadow::class])
class BuzzerPlayerPolicyTest {

    @Before
    fun setup() {
        ShadowSystemClock.advanceBy(Duration.ofMillis(10_000))
    }

    @After
    fun cleanup() = unmockkAll()

    @Test
    fun r1RoutesToBuiltInSpeakerAndReportsRejectionOrMissingSpeaker() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val speaker = mockk<AudioDeviceInfo>(relaxed = true) { every { type } returns AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        val btA2dp = mockk<AudioDeviceInfo>(relaxed = true) { every { type } returns AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }

        every { boundary.audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) } returns arrayOf(btA2dp, speaker)
        every { boundary.track.setPreferredDevice(speaker) } returns true
        every { boundary.track.routedDevice } returns speaker

        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        val okResult = player.playStartBuzzer()
        assertEquals(SpeakerRoutingStatus.ROUTED_TO_SPEAKER, okResult.speakerRoutingStatus)
        assertFalse(okResult.speakerRoutingRejected)
        verify(exactly = 1) { boundary.track.setPreferredDevice(speaker) }

        // Par and completion buzzers also route to built-in speaker
        player.playParBuzzer()
        player.playCompletionBuzzer()
        verify(exactly = 4) { boundary.track.setPreferredDevice(speaker) }

        // OS rejection via setPreferredDevice == false
        every { boundary.track.setPreferredDevice(speaker) } returns false
        val rejectedResult = player.playStartBuzzer()
        assertEquals(SpeakerRoutingStatus.REJECTED_BY_OS, rejectedResult.speakerRoutingStatus)
        assertTrue(rejectedResult.speakerRoutingRejected)

        // Missing speaker device
        every { boundary.audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) } returns arrayOf(btA2dp)
        val missingResult = player.playStartBuzzer()
        assertEquals(SpeakerRoutingStatus.SPEAKER_NOT_FOUND, missingResult.speakerRoutingStatus)
        assertTrue(missingResult.speakerRoutingRejected)
    }

    @Test
    fun r1CheckAlarmVolumeReportsMutedVeryLowOkAndUnknown() {
        val boundary = BuzzerBoundaryFixture()
        val player = BuzzerPlayer(boundary.context)

        every { boundary.audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) } returns 10
        every { boundary.audioManager.getStreamVolume(AudioManager.STREAM_ALARM) } returns 0
        assertEquals(AlarmVolumeStatus.MUTED, player.checkAlarmVolume())

        every { boundary.audioManager.getStreamVolume(AudioManager.STREAM_ALARM) } returns 2
        assertEquals(AlarmVolumeStatus.VERY_LOW, player.checkAlarmVolume())

        every { boundary.audioManager.getStreamVolume(AudioManager.STREAM_ALARM) } returns 3
        assertEquals(AlarmVolumeStatus.OK, player.checkAlarmVolume())

        every { boundary.audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) } returns 0
        assertEquals(AlarmVolumeStatus.UNKNOWN, player.checkAlarmVolume())
    }

    @Test
    fun r1StageAudioFocusRequestsTransientExclusiveAndAbandonsIdempotently() {
        val boundary = BuzzerBoundaryFixture()
        every { boundary.audioManager.requestAudioFocus(any<AudioFocusRequest>()) } returns AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        every { boundary.audioManager.abandonAudioFocusRequest(any<AudioFocusRequest>()) } returns AudioManager.AUDIOFOCUS_REQUEST_GRANTED

        val player = BuzzerPlayer(boundary.context)
        assertTrue(player.requestStageAudioFocus())
        // Idempotent while already held
        assertTrue(player.requestStageAudioFocus())
        verify(exactly = 1) {
            boundary.audioManager.requestAudioFocus(match<AudioFocusRequest> {
                it.focusGain == AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
            })
        }

        player.abandonStageAudioFocus()
        player.abandonStageAudioFocus()
        verify(exactly = 1) { boundary.audioManager.abandonAudioFocusRequest(any<AudioFocusRequest>()) }
    }

    @Test
    fun h6WarmUpPreBuildsAndConsumesStartTrackAndStampsLatencyCompensatedStartBeep() = runTest {
        val boundary = BuzzerBoundaryFixture()
        every { boundary.audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER) } returns "256"
        every { boundary.track.getTimestamp(any<AudioTimestamp>()) } answers {
            val ts = firstArg<AudioTimestamp>()
            ts.framePosition = 0L
            ts.nanoTime = System.nanoTime() + 12_000_000L
            true
        }

        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))
        player.warmUp()
        assertEquals(1, boundary.count("track.build"))
        assertEquals(1, boundary.count("track.write"))
        assertEquals(0, boundary.count("track.play"))

        val beforePlayBoottime = SystemClock.elapsedRealtimeNanos()
        val result = player.playStartBuzzer()
        // Consumed warmed track without constructing a second AudioTrack
        assertEquals(1, boundary.count("track.build"))
        assertEquals(1, boundary.count("track.play"))
        assertEquals(1, boundary.releases)
        assertFalse(result.usedFallback)
        assertTrue("outputLatencyNanos=${result.outputLatencyNanos} should be within 0..150ms", result.outputLatencyNanos in 0L..150_000_000L)
        assertTrue(result.startBeepNanoTime >= beforePlayBoottime)

        // Fallback latency when AudioTrack.getTimestamp returns false
        every { boundary.track.getTimestamp(any<AudioTimestamp>()) } returns false
        val fallbackLatencyResult = player.playStartBuzzer()
        val expectedFallbackLatency = (256L * 2L * 1_000_000_000L) / 48_000L
        assertEquals(expectedFallbackLatency, fallbackLatencyResult.outputLatencyNanos)

        // Warmed track released if release() called before playStartBuzzer
        player.warmUp()
        player.release()
        assertEquals(3, boundary.releases)
    }

    @Test
    fun h6MeasureOutputLatencyFallsBackOnFrameOverflowAndStaleOrFutureTimestamps() = runTest {
        val boundary = BuzzerBoundaryFixture()
        every { boundary.audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER) } returns "256"
        val expectedFallbackLatency = (256L * 2L * 1_000_000_000L) / 48_000L

        val player = BuzzerPlayer(boundary.context, StandardTestDispatcher(testScheduler))

        // 1. Overflowing framePosition (18_446_744_073L * 1e9 overflows Long) must fall back cleanly
        every { boundary.track.getTimestamp(any<AudioTimestamp>()) } answers {
            val ts = firstArg<AudioTimestamp>()
            ts.framePosition = 18_446_744_073L
            ts.nanoTime = System.nanoTime() + 12_000_000L
            true
        }
        val overflowResult = player.playStartBuzzer()
        assertEquals(expectedFallbackLatency, overflowResult.outputLatencyNanos)

        // 2. Stale timestamp (1s old -> negative latency) must fall back instead of clamping to 0L
        every { boundary.track.getTimestamp(any<AudioTimestamp>()) } answers {
            val ts = firstArg<AudioTimestamp>()
            ts.framePosition = 0L
            ts.nanoTime = (System.nanoTime() - 1_000_000_000L).coerceAtLeast(1L)
            true
        }
        val staleResult = player.playStartBuzzer()
        assertEquals(expectedFallbackLatency, staleResult.outputLatencyNanos)

        // 3. Excessive future timestamp (> 150ms) must fall back instead of clamping to 150ms
        every { boundary.track.getTimestamp(any<AudioTimestamp>()) } answers {
            val ts = firstArg<AudioTimestamp>()
            ts.framePosition = 0L
            ts.nanoTime = System.nanoTime() + 500_000_000L
            true
        }
        val futureResult = player.playStartBuzzer()
        assertEquals(expectedFallbackLatency, futureResult.outputLatencyNanos)
    }

    @Test
    fun h6CancelledWarmUpReleasesTrackWithoutStoringWarmedStartTrack() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val player = BuzzerPlayer(boundary.context, testDispatcher)

        // Cancel warmUp once track.write() executes (prior to storing warmedStartTrack under warmLock)
        lateinit var warmJob: Job
        every { boundary.track.write(any<ShortArray>(), any(), any()) } answers {
            boundary.events += "track.write"
            warmJob.cancel()
            thirdArg<Int>()
        }

        warmJob = launch { player.warmUp() }
        advanceUntilIdle()

        assertEquals(1, boundary.count("track.build"))
        assertEquals(1, boundary.count("track.write"))
        assertEquals(1, boundary.releases)

        // Subsequent playStartBuzzer must build a fresh track (not consume the cancelled one)
        every { boundary.track.write(any<ShortArray>(), any(), any()) } answers {
            boundary.events += "track.write"
            thirdArg<Int>()
        }
        player.playStartBuzzer()
        assertEquals(2, boundary.count("track.build"))
        assertEquals(2, boundary.releases)
    }

    @Test
    fun h6ConcurrentReleaseDuringInFlightWarmUpReleasesTrackWithoutStoring() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val player = BuzzerPlayer(boundary.context, testDispatcher)

        // Intercept track.write inside uncancelled warmUp() to invoke release() concurrently
        every { boundary.track.write(any<ShortArray>(), any(), any()) } answers {
            boundary.events += "track.write"
            if (boundary.count("track.write") == 1) {
                player.release()
            }
            thirdArg<Int>()
        }

        val warmJob = launch { player.warmUp() }
        advanceUntilIdle()
        warmJob.join()

        assertEquals(1, boundary.count("track.build"))
        assertEquals(1, boundary.count("track.write"))
        assertEquals(1, boundary.releases)

        // Subsequent playStartBuzzer must build a fresh track (not consume the released in-flight track)
        player.playStartBuzzer()
        assertEquals(2, boundary.count("track.build"))
        assertEquals(2, boundary.releases)
    }

    @Test
    fun h6ReleaseBeforeWarmUpDispatchesSkipsBuildingTrackAndAllowsReuse() = runTest {
        val boundary = BuzzerBoundaryFixture()
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val player = BuzzerPlayer(boundary.context, testDispatcher)

        // Enter warmUp() up to withContext(testDispatcher), then call release() before dispatch
        val warmJob = launch(start = CoroutineStart.UNDISPATCHED) { player.warmUp() }
        player.release()
        advanceUntilIdle()
        warmJob.join()

        assertEquals(0, boundary.count("track.build"))
        assertEquals(0, boundary.releases)

        // Multi-stage reuse after release() remains valid: new warmUp() + playStartBuzzer() reuses track
        player.warmUp()
        assertEquals(1, boundary.count("track.build"))
        assertEquals(0, boundary.releases)

        player.playStartBuzzer()
        assertEquals(1, boundary.count("track.build"))
        assertEquals(1, boundary.releases)
    }
}
