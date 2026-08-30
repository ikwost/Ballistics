package com.eli.testai.shottimer.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTimestamp
import android.media.MediaRecorder
import android.os.Build
import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioCaptureManager(
    private val context: Context,
    private val shotDetector: ShotDetector
) {
    private var audioRecord: AudioRecord? = null
    private var readingJob: Job? = null
    private val audioTimestamp = AudioTimestamp()

    val sampleRate: Int by lazy {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nativeRateStr = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
        val rate = nativeRateStr?.toIntOrNull() ?: 44100
        if (rate >= 44100) rate else 44100
    }

    @SuppressLint("MissingPermission")
    fun startCapture(scope: CoroutineScope) {
        if (audioRecord != null) return

        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = maxOf(minBufferSize, 2048)

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val isUnprocessedSupported = audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        val audioSource = if (isUnprocessedSupported) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }

        try {
            val record = AudioRecord(
                audioSource,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && audioManager != null) {
                val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                devices.find { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }?.let {
                    record.preferredDevice = it
                }
                record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_TOWARDS_USER)
            }

            record.startRecording()
            audioRecord = record

            readingJob = scope.launch(Dispatchers.IO) {
                Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                val chunkBuffer = ShortArray(256)
                var totalFramesRead = 0L

                while (isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val readCount = record.read(chunkBuffer, 0, chunkBuffer.size)
                    if (readCount > 0) {
                        val arrivalNanoTime = SystemClock.elapsedRealtimeNanos()
                        val hardwareNanoTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            record.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME) == AudioRecord.SUCCESS
                        ) {
                            val frameDelta = totalFramesRead - audioTimestamp.framePosition
                            audioTimestamp.nanoTime + (frameDelta * 1_000_000_000L / sampleRate)
                        } else {
                            arrivalNanoTime
                        }

                        shotDetector.processChunk(chunkBuffer, readCount, hardwareNanoTime, sampleRate)
                        totalFramesRead += readCount
                    }
                }
            }
        } catch (_: Exception) {
            stopCapture()
        }
    }

    fun stopCapture() {
        readingJob?.cancel()
        readingJob = null
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
        shotDetector.reset()
    }
}
