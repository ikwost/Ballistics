package com.eli.ballisticspec.shottimer.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRecordingConfiguration
import android.media.AudioRouting
import android.media.AudioTimestamp
import android.media.MediaRecorder
import android.os.SystemClock
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioCaptureManagerPolicyTest {
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val detector = mockk<ShotDetector>(relaxed = true)

    @Before
    fun setup() {
        ShadowSystemClock.advanceBy(Duration.ofMillis(5_000))
    }

    @After
    fun cleanup() {
        scope.cancel()
        scheduler.runCurrent()
        unmockkAll()
    }

    private fun mockAudioManager(
        unprocessed: String? = "false",
        burstFrames: String = "256",
        sampleRate: String = "48000",
        inputs: Array<AudioDeviceInfo> = emptyArray()
    ): Pair<Context, AudioManager> {
        val ctx = mockk<Context>(relaxed = true)
        val am = mockk<AudioManager>(relaxed = true)
        every { ctx.getSystemService(Context.AUDIO_SERVICE) } returns am
        every { am.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) } returns unprocessed
        every { am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER) } returns burstFrames
        every { am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE) } returns sampleRate
        every { am.getDevices(AudioManager.GET_DEVICES_INPUTS) } returns inputs
        return ctx to am
    }

    @Test
    fun h2SingleThreadCaptureExecutorOwnsFullAudioRecordLifecycleAndRingBufferSizing() {
        val (ctx, _) = mockAudioManager(burstFrames = "256")
        val manager = AudioCaptureManager(ctx, detector)
        val observedThreads = mutableListOf<String>()
        val observedBufferSizes = mutableListOf<Pair<Int, Int>>()
        val releasedLatch = CountDownLatch(1)

        val record = mockk<AudioRecord>(relaxed = true)
        var state = AudioRecord.RECORDSTATE_STOPPED
        every { record.state } returns AudioRecord.STATE_INITIALIZED
        every { record.recordingState } answers { state }
        every { record.startRecording() } answers {
            observedThreads += Thread.currentThread().name
            state = AudioRecord.RECORDSTATE_RECORDING
        }
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            observedThreads += Thread.currentThread().name
            AudioRecord.ERROR_DEAD_OBJECT
        }
        every { record.read(any<ShortArray>(), any(), any(), any()) } answers {
            observedThreads += Thread.currentThread().name
            AudioRecord.ERROR_DEAD_OBJECT
        }
        every { record.stop() } answers {
            observedThreads += Thread.currentThread().name
            state = AudioRecord.RECORDSTATE_STOPPED
        }
        every { record.release() } answers {
            observedThreads += Thread.currentThread().name
            releasedLatch.countDown()
        }

        manager.minimumBufferSize = { _, encoding ->
            if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 1024 else 512
        }
        manager.recorderFactory = { _, _, encoding, size ->
            observedThreads += Thread.currentThread().name
            observedBufferSizes += encoding to size
            record
        }

        val realScope = CoroutineScope(SupervisorJob())
        try {
            assertTrue(manager.startCapture(realScope))
            assertTrue("Worker release timed out", releasedLatch.await(3, TimeUnit.SECONDS))
            assertTrue(observedThreads.isNotEmpty())
            assertTrue(
                "All AudioRecord lifecycle calls must run on ShotTimerAudioCapture thread, saw=$observedThreads",
                observedThreads.all { it.startsWith("ShotTimerAudioCapture") }
            )
            // Float: maxOf(1024*2, 256*4*4) = 4096
            assertEquals(listOf(AudioFormat.ENCODING_PCM_FLOAT to 4096), observedBufferSizes)
        } finally {
            manager.release()
            realScope.cancel()
        }
    }

    @Test
    fun h2Pcm16RingBufferUsesBytesPerFrameMultiplierWithoutPrecedenceBug() {
        val (ctx, _) = mockAudioManager(burstFrames = "512")
        val manager = AudioCaptureManager(ctx, detector)
        val capturedSizes = mutableListOf<Int>()
        val record = mockk<AudioRecord>(relaxed = true)
        every { record.state } returns AudioRecord.STATE_INITIALIZED
        every { record.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { record.read(any<ShortArray>(), any(), any(), any()) } returns AudioRecord.ERROR_DEAD_OBJECT

        manager.dispatcherFactory = { dispatcher }
        manager.minimumBufferSize = { _, encoding ->
            if (encoding == AudioFormat.ENCODING_PCM_FLOAT) AudioRecord.ERROR_BAD_VALUE else 1024
        }
        manager.recorderFactory = { _, _, _, size ->
            capturedSizes += size
            record
        }

        assertTrue(manager.startCapture(scope))
        scheduler.runCurrent()

        // minBufferSize*2 = 2048; nativeBurstFrames(512) * bytesPerFrame(2) * 4 = 4096
        assertEquals(listOf(4096), capturedSizes)
    }

    @Test
    fun h3SourceIsOutermostProbeLoopAndUnprocessedRequiresExactTrueProperty() {
        val (ctxTrue, _) = mockAudioManager(unprocessed = "TRUE")
        val managerTrue = AudioCaptureManager(ctxTrue, detector).apply {
            dispatcherFactory = { dispatcher }
            minimumBufferSize = { _, _ -> 1024 }
        }
        val probedPairsTrue = mutableListOf<Pair<Int, Int>>()
        val record = mockk<AudioRecord>(relaxed = true)
        every { record.state } returns AudioRecord.STATE_INITIALIZED
        every { record.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { record.read(any<ShortArray>(), any(), any(), any()) } returns AudioRecord.ERROR_DEAD_OBJECT

        managerTrue.recorderFactory = { source, _, encoding, _ ->
            probedPairsTrue += source to encoding
            if (source == MediaRecorder.AudioSource.UNPROCESSED && encoding == AudioFormat.ENCODING_PCM_16BIT) {
                record
            } else {
                mockk<AudioRecord>(relaxed = true).apply {
                    every { state } returns AudioRecord.STATE_UNINITIALIZED
                }
            }
        }
        assertTrue(managerTrue.startCapture(scope))
        scheduler.runCurrent()

        // UNPROCESSED PCM_FLOAT fails -> tries UNPROCESSED PCM_16BIT before VOICE_RECOGNITION!
        assertEquals(
            listOf(
                MediaRecorder.AudioSource.UNPROCESSED to AudioFormat.ENCODING_PCM_FLOAT,
                MediaRecorder.AudioSource.UNPROCESSED to AudioFormat.ENCODING_PCM_FLOAT,
                MediaRecorder.AudioSource.UNPROCESSED to AudioFormat.ENCODING_PCM_FLOAT,
                MediaRecorder.AudioSource.UNPROCESSED to AudioFormat.ENCODING_PCM_16BIT
            ),
            probedPairsTrue
        )

        // Null property must NOT treat UNPROCESSED as supported
        val (ctxNull, _) = mockAudioManager(unprocessed = null)
        val managerNull = AudioCaptureManager(ctxNull, detector).apply {
            dispatcherFactory = { dispatcher }
            minimumBufferSize = { _, _ -> 1024 }
        }
        val probedSourcesNull = mutableListOf<Int>()
        every { record.read(any<FloatArray>(), any(), any(), any()) } returns AudioRecord.ERROR_DEAD_OBJECT
        managerNull.recorderFactory = { source, _, _, _ ->
            probedSourcesNull += source
            record
        }
        assertTrue(managerNull.startCapture(scope))
        scheduler.runCurrent()
        assertEquals(listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION), probedSourcesNull)
    }

    @Test
    fun h3AllowsWiredUsbMicExcludesBluetoothScoAndUsesUnspecifiedDirection() {
        val btSco = mockk<AudioDeviceInfo>(relaxed = true) { every { type } returns AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
        val builtinMic = mockk<AudioDeviceInfo>(relaxed = true) { every { type } returns AudioDeviceInfo.TYPE_BUILTIN_MIC }
        val usbMic = mockk<AudioDeviceInfo>(relaxed = true) { every { type } returns AudioDeviceInfo.TYPE_USB_HEADSET }

        val (ctxWithUsb, _) = mockAudioManager(inputs = arrayOf(btSco, builtinMic, usbMic))
        val managerUsb = AudioCaptureManager(ctxWithUsb, detector).apply {
            dispatcherFactory = { dispatcher }
            minimumBufferSize = { _, _ -> 1024 }
        }
        val recordUsb = mockk<AudioRecord>(relaxed = true)
        every { recordUsb.state } returns AudioRecord.STATE_INITIALIZED
        every { recordUsb.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { recordUsb.read(any<FloatArray>(), any(), any(), any()) } returns AudioRecord.ERROR_DEAD_OBJECT
        managerUsb.recorderFactory = { _, _, _, _ -> recordUsb }

        assertTrue(managerUsb.startCapture(scope))
        scheduler.runCurrent()

        verify(exactly = 1) { recordUsb.preferredDevice = usbMic }
        verify(exactly = 1) { recordUsb.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_UNSPECIFIED) }
        verify(exactly = 0) { recordUsb.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_TOWARDS_USER) }
        verify(exactly = 1) { recordUsb.removeOnRoutingChangedListener(any<AudioRouting.OnRoutingChangedListener>()) }

        // Without USB mic, BT SCO is excluded and BUILTIN_MIC is selected
        val (ctxBtOnly, _) = mockAudioManager(inputs = arrayOf(btSco, builtinMic))
        val managerBt = AudioCaptureManager(ctxBtOnly, detector).apply {
            dispatcherFactory = { dispatcher }
            minimumBufferSize = { _, _ -> 1024 }
        }
        val recordBt = mockk<AudioRecord>(relaxed = true)
        val listenerSlot = slot<AudioRouting.OnRoutingChangedListener>()
        every { recordBt.state } returns AudioRecord.STATE_INITIALIZED
        every { recordBt.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { recordBt.addOnRoutingChangedListener(capture(listenerSlot), any()) } answers {}
        every { recordBt.read(any<FloatArray>(), any(), any(), any()) } returnsMany listOf(1, AudioRecord.ERROR_DEAD_OBJECT)
        managerBt.recorderFactory = { _, _, _, _ -> recordBt }

        assertTrue(managerBt.startCapture(scope))
        scheduler.runCurrent()
        verify(atLeast = 1) { recordBt.preferredDevice = builtinMic }
        verify(exactly = 0) { recordBt.preferredDevice = btSco }
    }

    @Test
    fun h4ClampsSkewedAudioTimestampEnforcesMonotonicityAndHandlesClientSilenced() {
        val (ctx, _) = mockAudioManager()
        val manager = AudioCaptureManager(ctx, detector).apply {
            dispatcherFactory = { dispatcher }
            minimumBufferSize = { _, _ -> 1024 }
        }
        val failures = mutableListOf<AudioCaptureFailure>()
        manager.onError = { failures += it }

        val emittedTimestamps = mutableListOf<Long>()
        every { detector.processChunk(any(), any(), any(), any(), any(), any()) } answers {
            emittedTimestamps += arg<Long>(2)
        }

        val callbackSlot = slot<AudioManager.AudioRecordingCallback>()
        val record = mockk<AudioRecord>(relaxed = true)
        every { record.state } returns AudioRecord.STATE_INITIALIZED
        every { record.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { record.audioSessionId } returns 777
        every { record.registerAudioRecordingCallback(any<Executor>(), capture(callbackSlot)) } answers {}

        var callIndex = 0
        every { record.getTimestamp(any(), AudioTimestamp.TIMEBASE_BOOTTIME) } answers {
            val ts = firstArg<AudioTimestamp>()
            callIndex++
            when (callIndex) {
                1 -> {
                    // Skewed 2 seconds into the future -> must clamp to <= arrival + 20ms
                    ts.nanoTime = SystemClock.elapsedRealtimeNanos() + 2_000_000_000L
                    ts.framePosition = 0L
                    AudioRecord.SUCCESS
                }
                else -> {
                    // Jumps 2 seconds backward -> must clamp >= arrival - 250ms AND remain >= chunk 1 timestamp
                    ts.nanoTime = maxOf(1L, SystemClock.elapsedRealtimeNanos() - 2_000_000_000L)
                    ts.framePosition = 256L
                    AudioRecord.SUCCESS
                }
            }
        }

        var readNum = 0
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            readNum++
            when (readNum) {
                1, 2 -> 256
                else -> {
                    val silencedConfig = mockk<AudioRecordingConfiguration>(relaxed = true) {
                        every { clientAudioSessionId } returns 777
                        every { isClientSilenced } returns true
                    }
                    callbackSlot.captured.onRecordingConfigChanged(mutableListOf(silencedConfig))
                    256
                }
            }
        }

        manager.recorderFactory = { _, _, _, _ -> record }
        val arrivalBefore = SystemClock.elapsedRealtimeNanos()
        assertTrue(manager.startCapture(scope))
        scheduler.runCurrent()
        val arrivalAfter = SystemClock.elapsedRealtimeNanos()

        assertEquals(2, emittedTimestamps.size)
        assertTrue(
            "Timestamp 1 (${emittedTimestamps[0]}) must stay within +20ms of arrival ($arrivalAfter)",
            emittedTimestamps[0] <= arrivalAfter + 20_000_000L
        )
        assertTrue(
            "Timestamp 2 (${emittedTimestamps[1]}) must be monotonic >= Timestamp 1 (${emittedTimestamps[0]})",
            emittedTimestamps[1] >= emittedTimestamps[0]
        )
        assertTrue(
            "Timestamp 2 (${emittedTimestamps[1]}) must not drop below arrival - 250ms",
            emittedTimestamps[1] >= (arrivalBefore - 250_000_000L).coerceAtLeast(0L)
        )
        assertEquals(listOf(AudioCaptureFailure.INTERRUPTED), failures)
        verify(exactly = 1) { record.unregisterAudioRecordingCallback(callbackSlot.captured) }
        verify(exactly = 1) { record.release() }
    }

    @Test
    fun h4FallbackTimestampReanchorsAfterClockJumpInsteadOfPinningToClampEdge() {
        val (ctx, _) = mockAudioManager()
        val manager = AudioCaptureManager(ctx, detector).apply {
            dispatcherFactory = { dispatcher }
            minimumBufferSize = { _, _ -> 1024 }
        }
        val emittedTimestamps = mutableListOf<Long>()
        every { detector.processChunk(any(), any(), any(), any(), any(), any()) } answers {
            emittedTimestamps += arg<Long>(2)
        }
        val record = mockk<AudioRecord>(relaxed = true)
        every { record.state } returns AudioRecord.STATE_INITIALIZED
        every { record.recordingState } returns AudioRecord.RECORDSTATE_RECORDING
        every { record.getTimestamp(any(), AudioTimestamp.TIMEBASE_BOOTTIME) } returns AudioRecord.ERROR_INVALID_OPERATION

        var readIdx = 0
        every { record.read(any<FloatArray>(), any(), any(), any()) } answers {
            readIdx++
            when (readIdx) {
                1 -> 256
                2 -> {
                    // Simulate a 600ms OS stall; fallback anchor must re-anchor near arrival time
                    ShadowSystemClock.advanceBy(Duration.ofMillis(600))
                    256
                }
                3 -> {
                    ShadowSystemClock.advanceBy(Duration.ofMillis(5))
                    256
                }
                else -> AudioRecord.ERROR_DEAD_OBJECT
            }
        }
        manager.recorderFactory = { _, _, _, _ -> record }
        assertTrue(manager.startCapture(scope))
        scheduler.runCurrent()

        assertEquals(3, emittedTimestamps.size)
        val deltaAfterReanchorMs = (emittedTimestamps[2] - emittedTimestamps[1]) / 1_000_000L
        assertTrue(
            "After re-anchoring, chunk 3 should advance by ~5ms (~5.33ms frames), not +250ms edge drift; got ${deltaAfterReanchorMs}ms",
            deltaAfterReanchorMs in 1L..20L
        )
    }

    @Test
    fun l1DefaultRecorderFactoryUsesAudioRecordBuilderWithContextOnApi31Plus() {
        val ctx = RuntimeEnvironment.getApplication()
        val manager = AudioCaptureManager(ctx, detector)
        val built = manager.recorderFactory(
            MediaRecorder.AudioSource.MIC,
            48_000,
            AudioFormat.ENCODING_PCM_16BIT,
            4096
        )
        try {
            assertEquals(48_000, built.sampleRate)
        } finally {
            built.release()
        }
    }
}
