package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import org.junit.Test

/** Fixed three-case public solve observation: no timing/allocation/field-accuracy assertion. */
class SniperZeroAtmospherePerformanceProbeTest {
    @Test fun recordThreeZeroAtmospheres() {
        println("B15_ENV java.version=${System.getProperty("java.version")} java.runtime.version=${System.getProperty("java.runtime.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")}")
        val bean = (ManagementFactory.getThreadMXBean() as? ThreadMXBean)?.takeIf { it.isThreadAllocatedMemorySupported }
            ?.also { if (!it.isThreadAllocatedMemoryEnabled) it.isThreadAllocatedMemoryEnabled = true }
        val live = SniperBallisticsSolver.computeAtmosphere(1013.25f, 15f, 0f)
        val target = SniperTargetInput(distanceMeters = 800f, latitudeDegrees = 0f, azimuthHeadingDegrees = 0f,
            lookAngleDegrees = 0f, cantAngleDegrees = 0f, targetSpeedMps = 0f)
        val wind = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)
        for ((label, zero) in listOf("standard" to ZeroConditions(300f, 15f, 1013.25f),
                "low_pressure" to ZeroConditions(300f, 15f, 650f), "hot" to ZeroConditions(300f, 40f, 1013.25f))) {
            fun solve() = SniperBallisticsSolver.solve(DragModel.G1, .5f, 168f, 800f, 0f, 1.5f,
                zero, live, target, wind, barrelTwistInches = 10f, bulletLengthInches = 1.25f, caliberDiameterInches = .308f)
            repeat(20) { blackHole = solve().elevationMil }
            val times = LongArray(21)
            val allocations = LongArray(21)
            repeat(21) { i ->
                val beforeBytes = bean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
                val start = System.nanoTime()
                blackHole = solve().elevationMil
                times[i] = System.nanoTime() - start
                val afterBytes = bean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
                allocations[i] = if (beforeBytes < 0 || afterBytes < 0) -1 else afterBytes - beforeBytes
            }
            println("B15_PROBE case=$label zero_T=${zero.temperatureCelsius} zero_P=${zero.stationPressureHpa} warmups=20 samples=21 input_creation_outside_clock=true whole_zero_plus_live_solve_inside=true samples_ns=${times.joinToString(",")} calling_thread_allocated_bytes=${allocations.joinToString(",")} blackHole=$blackHole")
        }
    }
    companion object { @Volatile private var blackHole = 0f }
}
