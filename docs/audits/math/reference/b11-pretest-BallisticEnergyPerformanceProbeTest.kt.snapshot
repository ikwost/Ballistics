package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import java.util.Locale
import org.junit.Test

/** Narrow existing table_1500m protocol; allocations are sorted, not time-paired. */
class BallisticEnergyPerformanceProbeTest {
    private val threadBean = (ManagementFactory.getThreadMXBean() as? ThreadMXBean)
        ?.takeIf { it.isThreadAllocatedMemorySupported }
        ?.also { if (!it.isThreadAllocatedMemoryEnabled) it.isThreadAllocatedMemoryEnabled = true }

    @Test fun recordTable1500m() {
        println("ENERGY_ENV java.version=${System.getProperty("java.version")} java.runtime.version=${System.getProperty("java.runtime.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")}")
        val tableParams = BallisticTrajectoryParams(
            muzzleVelocityMps = 800f, ballisticCoefficientG1 = .5f, sightHeightInches = 1.5f,
            zeroDistance = 100f, unitSystem = MeasurementUnitSystem.METRIC,
            customDistances = listOf(500f, 1000f, 1500f))
        println("ENERGY_INPUT $tableParams warmups=20 samples=21 entire_calculateTrajectory_timed=true allocations_sorted=true")
        measure("table_1500m") { BallisticTrajectoryMath.calculateTrajectory(tableParams).points.size }
    }

    private fun measure(label: String, operation: () -> Number) {
        repeat(20) { blackHole = operation().toDouble() }
        val timeNs = LongArray(21)
        val allocatedBytes = LongArray(21)
        for (sample in timeNs.indices) {
            val beforeBytes = threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            val beforeNs = System.nanoTime()
            blackHole = operation().toDouble()
            timeNs[sample] = System.nanoTime() - beforeNs
            val afterBytes = threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            allocatedBytes[sample] = if (beforeBytes < 0 || afterBytes < 0) -1 else afterBytes - beforeBytes
        }
        val sorted = timeNs.sorted()
        val allocation = if (allocatedBytes.all { it >= 0 }) {
            allocatedBytes.sorted().joinToString(",")
        } else "NOT_RUN"
        println(String.format(
            Locale.US,
            "MATH_PROBE %s n=%d median_ms=%.6f p90_ms=%.6f min_ms=%.6f max_ms=%.6f samples_ns=%s allocated_bytes=%s",
            label, sorted.size, sorted[10] / 1e6, sorted[18] / 1e6,
            sorted.first() / 1e6, sorted.last() / 1e6,
            timeNs.joinToString(","), allocation
        ))
    }

    companion object {
        @Volatile private var blackHole = 0.0
    }
}
