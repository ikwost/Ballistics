package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import java.util.Locale
import org.junit.Test

/** Observational cost of processing quiet PCM while the entire chunk is blanked. */
class ShotDetectorGatedPerformanceProbeTest {
    @Test
    fun recordBlankedAudioChunkCost() {
        println("PROBE_ENV java.version=${System.getProperty("java.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} java.home=${System.getProperty("java.home")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")} host=${System.getenv("COMPUTERNAME") ?: "unknown"}")
        val detector = ShotDetector().apply {
            armDetection(Long.MAX_VALUE)
            sensitivityThreshold = 0.8f
            echoLockoutMs = 100
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            operatingMode = TimerOperatingMode.LIVE_FIRE
        }
        val samples = FloatArray(1024) { i -> if (i % 2 == 0) 0.001f else -0.001f }
        val threadBean = (ManagementFactory.getThreadMXBean() as? ThreadMXBean)
            ?.takeIf { it.isThreadAllocatedMemorySupported }
            ?.also { if (!it.isThreadAllocatedMemoryEnabled) it.isThreadAllocatedMemoryEnabled = true }
        var sequence = 0L
        fun process() {
            val startNanos = 1_000_000_000L + sequence * 1024L * 1_000_000_000L / 48_000L
            detector.processChunk(samples, samples.size, startNanos, 48_000)
            sequence++
        }
        repeat(100) { process() }
        val timeNs = LongArray(51)
        val allocatedBytes = LongArray(51)
        for (i in timeNs.indices) {
            val beforeBytes = threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            val start = System.nanoTime()
            process()
            timeNs[i] = System.nanoTime() - start
            val afterBytes = threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            allocatedBytes[i] = if (beforeBytes < 0 || afterBytes < 0) -1L else afterBytes - beforeBytes
        }
        val sorted = timeNs.sorted()
        println(String.format(
            Locale.US,
            "AUDIO_PROBE blanked_1024samples_48k n=51 chunk_duration_ms=%.6f median_ms=%.6f p90_ms=%.6f max_ms=%.6f samples_ns=%s allocated_bytes=%s",
            1024.0 * 1000.0 / 48000.0,
            sorted[25] / 1e6, sorted[45] / 1e6, sorted.last() / 1e6,
            timeNs.joinToString(","),
            if (allocatedBytes.all { it >= 0 }) allocatedBytes.joinToString(",") else "NOT_RUN"
        ))
    }
}
