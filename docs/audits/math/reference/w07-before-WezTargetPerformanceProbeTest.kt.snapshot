package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import org.junit.Test

/** Fixed public-input desktop observation: no latency threshold or field-accuracy claim. */
class WezTargetPerformanceProbeTest {
    @Test fun recordFixedSilhouetteInputs() {
        println("WEZ_ENV java.version=${System.getProperty("java.version")} java.runtime.version=${System.getProperty("java.runtime.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")}")
        val nominal = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 900f), windBracket = WindBracket(speedAverageMps = 4f))
        val u = WezUncertainties(muzzleVelocitySdFps = 12f, rangeErrorSdPercent = 1.5f,
            windSpeedSdMps = 1f, riflePrecisionMoa = .6f)
        val bean = (ManagementFactory.getThreadMXBean() as? ThreadMXBean)?.takeIf { it.isThreadAllocatedMemorySupported }
            ?.also { if (!it.isThreadAllocatedMemoryEnabled) it.isThreadAllocatedMemoryEnabled = true }
        for (type in listOf(WezTargetSilhouette.IPSC_FULL, WezTargetSilhouette.NATO_E_TYPE)) {
        val target = TargetDimensions.forSilhouette(type)
        fun run() = MonteCarloWezSimulator.simulate(nominal, 900f, target, u, 4.47f, 42L)
        repeat(20) { run().also { blackHole = it.hitProbabilityPercent; sinkCount = it.hitsCount + it.impactCoordinatesPacked.size } }
        val times = LongArray(21)
        val allocations = LongArray(21)
        repeat(21) { i ->
            val beforeBytes = bean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            val start = System.nanoTime()
            run().also { blackHole = it.hitProbabilityPercent; sinkCount = it.hitsCount + it.impactCoordinatesPacked.size }
            times[i] = System.nanoTime() - start
            val afterBytes = bean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            allocations[i] = if (beforeBytes < 0 || afterBytes < 0) -1 else afterBytes - beforeBytes
        }
        println("WEZ_TARGET_PROBE type=$type seed=42 warmups=20 samples=21 nominal_solve_outside_clock=true supplied_W=4.47 n=1000 samples_ns=${times.joinToString(",")} calling_thread_allocated_bytes=${allocations.joinToString(",")} blackHole=$blackHole sinkCount=$sinkCount")
        }
    }
    companion object { @Volatile private var blackHole = 0f; @Volatile private var sinkCount = 0 }
}
