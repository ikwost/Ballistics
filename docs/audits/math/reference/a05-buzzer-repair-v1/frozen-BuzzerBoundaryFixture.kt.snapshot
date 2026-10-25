package com.eli.ballisticspec.shottimer.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import io.mockk.*
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/** Observable Android boundary only: generation and coroutine code remain real. */
internal class BuzzerBoundaryFixture {
    val context = mockk<Context>()
    val audioManager = mockk<AudioManager>(relaxed = true)
    val vibrator = mockk<Vibrator>(relaxed = true)
    val vibratorManager = mockk<VibratorManager>()
    val track = mockk<AudioTrack>(relaxed = true)
    private val builder = mockk<AudioTrack.Builder>()
    val events = mutableListOf<String>()
    val buffers = mutableListOf<ShortArray>()
    val bufferSizesBytes = mutableListOf<Int>()
    var failAudioBuild = false
    var releases = 0

    init {
        BuzzerFallbackShadow.events = events
        every { context.getSystemService(Context.AUDIO_SERVICE) } returns audioManager
        every { context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) } returns vibratorManager
        every { vibratorManager.defaultVibrator } returns vibrator
        every { audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE) } returns "48000"
        every { audioManager.getStreamVolume(AudioManager.STREAM_ALARM) } returns 10
        every { audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) } returns 10
        every { vibrator.hasVibrator() } returns true
        every { vibrator.vibrate(any<VibrationEffect>()) } answers { events += "haptic" }
        mockkConstructor(AudioTrack.Builder::class)
        every { anyConstructed<AudioTrack.Builder>().setAudioAttributes(any<AudioAttributes>()) } answers {
            events += "track.builder"
            builder
        }
        every { builder.setAudioFormat(any<AudioFormat>()) } returns builder
        every { builder.setBufferSizeInBytes(any()) } answers {
            bufferSizesBytes += firstArg<Int>()
            builder
        }
        every { builder.setTransferMode(any()) } returns builder
        every { builder.build() } answers {
            events += "track.build"
            if (failAudioBuild) throw IllegalStateException("test-only AudioTrack build failure")
            track
        }
        every { track.write(any<ShortArray>(), any(), any()) } answers {
            buffers += firstArg<ShortArray>().copyOf()
            events += "track.write"
            thirdArg<Int>()
        }
        every { track.play() } answers { events += "track.play" }
        every { track.stop() } answers { events += "track.stop" }
        every { track.release() } answers { releases++; events += "track.release" }
    }

    fun count(name: String) = events.count { it == name }

    fun capture(label: String) {
        println("A05_BOUNDARY $label events=$events releases=$releases bufferSamples=${buffers.map { it.size }} bufferBytes=$bufferSizesBytes pcmSha256=${buffers.map(::pcmHash)}")
    }

    companion object {
        /** Hash actual generated PCM as signed little-endian 16-bit samples. No waveform oracle copy. */
        fun pcmHash(samples: ShortArray): String {
            val bytes = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            samples.forEach(bytes::putShort)
            return MessageDigest.getInstance("SHA-256").digest(bytes.array()).joinToString("") { "%02x".format(it) }
        }
    }
}

/** Constructor/start/release shadow distinguishes fallback construction from job cancellation. */
@Implements(ToneGenerator::class)
class BuzzerFallbackShadow {
    @Implementation
    fun __constructor__(streamType: Int, volume: Int) {
        events += "fallback.construct"
    }

    @Implementation
    fun startTone(toneType: Int, durationMs: Int): Boolean {
        events += "fallback.start"
        return true
    }

    @Implementation
    fun release() {
        events += "fallback.release"
    }

    companion object {
        @JvmField var events: MutableList<String> = mutableListOf()
    }
}
