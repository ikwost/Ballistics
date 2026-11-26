package com.eli.ballisticspec.shottimer.audio

import android.media.AudioRecord
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioCaptureFailureTest {
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val errors = mutableListOf<Any>()
    private val uncaught = mutableListOf<Throwable>()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher + CoroutineExceptionHandler { _, e -> uncaught.add(e) })
    private val record = mockk<AudioRecord>(relaxed = true)
    private val detector = mockk<ShotDetector>(relaxed = true)
    private lateinit var manager: AudioCaptureManager
    private var recording = AudioRecord.RECORDSTATE_STOPPED
    @Before fun setup() {
        every { record.state } returns AudioRecord.STATE_INITIALIZED
        every { record.recordingState } answers { recording }
        every { record.startRecording() } answers { recording = AudioRecord.RECORDSTATE_RECORDING }
        every { record.stop() } answers { recording = AudioRecord.RECORDSTATE_STOPPED }
        every { record.read(any<FloatArray>(), any(), any(), any()) } returns AudioRecord.ERROR_DEAD_OBJECT
        manager = AudioCaptureManager(RuntimeEnvironment.getApplication(), detector)
        manager.minimumBufferSize = { _, _ -> 1024 }
        manager.recorderFactory = { _, _, _, _ -> record }
        manager.dispatcherFactory = { dispatcher }
        manager.onError = { errors.add(it) }
    }
    @After fun cleanup() { manager.release(); scope.cancel(); scheduler.runCurrent(); unmockkAll() }
    @Test fun failedStartReleases() {
        every { record.startRecording() } throws IllegalStateException("start unavailable")
        manager.startCapture(scope); scheduler.runCurrent()
        assertEquals(1, errors.size); verify(exactly = 1) { record.release() }
    }
    @Test fun negativeReadReleases() {
        manager.startCapture(scope); scheduler.runCurrent()
        assertEquals(1, errors.size); verify(exactly = 1) { record.release() }
        assertTrue(uncaught.isEmpty())
    }
    @Test fun readThrowReleases() {
        every { record.read(any<FloatArray>(), any(), any(), any()) } throws IllegalStateException("read unavailable")
        manager.startCapture(scope); scheduler.runCurrent()
        assertTrue(uncaught.isEmpty()); assertEquals(1, errors.size)
        verify(exactly = 1) { record.release() }
    }
    @Test fun unexpectedStop() {
        every { record.startRecording() } answers { recording = AudioRecord.RECORDSTATE_STOPPED }
        manager.startCapture(scope); scheduler.runCurrent()
        assertEquals(1, errors.size); verify(exactly = 1) { record.release() }
    }
    @Test fun stopThrowReleases() {
        every { record.stop() } throws IllegalStateException("stop failed")
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            manager.stopCapture(); 0
        }
        manager.startCapture(scope); scheduler.runCurrent()
        verify(exactly = 1) { record.release() }; assertTrue(errors.isEmpty())
    }
    @Test fun intentionalStopSilent() {
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            manager.stopCapture(); 0
        }
        manager.startCapture(scope); scheduler.runCurrent()
        verify(exactly = 1) { record.release() }; assertTrue(errors.isEmpty()); assertTrue(uncaught.isEmpty())
    }
    @Test fun noCandidates() {
        manager.minimumBufferSize = { _, _ -> AudioRecord.ERROR_BAD_VALUE }
        manager.startCapture(scope); scheduler.runCurrent()
        assertEquals(1, errors.size); verify(exactly = 0) { record.startRecording() }
    }

    @Test fun parentCancellationBeforeWorkerStartsReleasesSilently() {
        assertTrue(manager.startCapture(scope)); scope.cancel(); scheduler.runCurrent()
        verify(exactly = 0) { record.startRecording() }
        verify(exactly = 0) { record.release() }
        verify(exactly = 0) { record.read(any<FloatArray>(), any(), any(), any()) }
        assertTrue(errors.isEmpty())
    }

    @Test fun parentCancellationAfterWorkerStartsReleasesSilently() {
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            scope.cancel(); 0
        }
        assertTrue(manager.startCapture(scope)); scheduler.runCurrent()
        verify(exactly = 1) { record.release() }
        assertTrue(errors.isEmpty())
    }
    @Test fun reusedCaptureHandsFailureToLatestCallback() {
        assertTrue(manager.startCapture(scope))
        val latest = mutableListOf<AudioCaptureFailure>()
        manager.onError = { latest.add(it) }
        assertTrue(manager.startCapture(scope)); scheduler.runCurrent()
        assertTrue(errors.isEmpty()); assertEquals(listOf(AudioCaptureFailure.INTERRUPTED), latest)
        verify(exactly = 1) { record.startRecording() }
        verify(exactly = 1) { record.release() }
    }
    @Test fun pcm16FallbackConvertsSamplesAndReleasesOnReadFailure() {
        manager.minimumBufferSize = { _, encoding ->
            if (encoding == android.media.AudioFormat.ENCODING_PCM_FLOAT) -2 else 1024
        }
        var read = false
        every { record.read(any<ShortArray>(), any(), any(), any()) } answers {
            if (read) AudioRecord.ERROR_DEAD_OBJECT else {
                read = true; firstArg<ShortArray>()[0] = -16384; 1
            }
        }
        assertTrue(manager.startCapture(scope)); scheduler.runCurrent()
        verify(exactly = 1) { detector.processChunk(match { it[0] == -.5f }, 1, any(), any(), any(), 0L) }
        verify(exactly = 0) { record.read(any<FloatArray>(), any(), any(), any()) }
        verify(exactly = 1) { record.release() }
        assertEquals(listOf(AudioCaptureFailure.INTERRUPTED), errors)
    }
    @Test fun stoppedInFlightReadCannotReportFailure() {
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            manager.stopCapture(); AudioRecord.ERROR_DEAD_OBJECT
        }
        manager.startCapture(scope); scheduler.runCurrent()
        assertTrue(errors.isEmpty()); verify(exactly = 1) { record.release() }
    }
    private fun replaceDuringRead(result: Int) {
        val replacement = mockk<AudioRecord>(relaxed = true)
        every { replacement.state } returns AudioRecord.STATE_INITIALIZED
        every { replacement.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { replacement.read(any<FloatArray>(), any(), any(), any()) } returns AudioRecord.ERROR_DEAD_OBJECT
        val latest = mutableListOf<AudioCaptureFailure>()
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            manager.stopCapture()
            manager.recorderFactory = { _, _, _, _ -> replacement }
            manager.onError = { latest.add(it) }
            assertTrue(manager.startCapture(scope)); result
        }
        manager.startCapture(scope); scheduler.runCurrent()
        assertTrue(errors.isEmpty()); assertEquals(listOf(AudioCaptureFailure.INTERRUPTED), latest)
        verify(exactly = 0) { detector.processChunk(any(), any(), any(), any(), any(), any()) }
        verify(exactly = 1) { record.release() }
        verify(exactly = 1) { replacement.release() }
    }
    @Test fun replacedInFlightErrorCannotFailNewCapture() = replaceDuringRead(AudioRecord.ERROR_DEAD_OBJECT)
    @Test fun replacedInFlightDataCannotReachDetector() = replaceDuringRead(1)
    @Test fun deliveredFramePositionsAndEpochFollowCaptureOwnership() {
        val positions = mutableListOf<Long>()
        val epochs = mutableListOf<PcmCaptureEpoch>()
        every { detector.processChunk(any(), any(), any(), any(), any(), any()) } answers {
            epochs.add(arg(4)); positions.add(arg(5))
        }
        every { record.read(any<FloatArray>(), any(), any(), any()) } returnsMany
            listOf(1, 0, 2, AudioRecord.ERROR_DEAD_OBJECT)
        assertTrue(manager.startCapture(scope))
        assertTrue(manager.startCapture(scope)) // Reuse does not create a new epoch.
        scheduler.runCurrent()
        assertEquals(listOf(0L, 1L), positions)
        assertSame(epochs[0], epochs[1])
        every { record.read(any<FloatArray>(), any(), any(), any()) } returnsMany
            listOf(1, AudioRecord.ERROR_DEAD_OBJECT)
        assertTrue(manager.startCapture(scope)); scheduler.runCurrent()
        assertEquals(listOf(0L, 1L, 0L), positions)
        assertNotSame(epochs[0], epochs[2])
    }

}