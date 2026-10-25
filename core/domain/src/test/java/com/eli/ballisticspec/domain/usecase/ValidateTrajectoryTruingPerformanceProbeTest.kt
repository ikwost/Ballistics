package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** Named observational probe. It has no elapsed-time or allocation assertions. */
class ValidateTrajectoryTruingPerformanceProbeTest {
    @Test
    fun recordExistingImperialVelocityInverseFixture() = runBlocking {
        println("PROBE_ENV java.version=${System.getProperty("java.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} java.home=${System.getProperty("java.home")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")} host=${System.getenv("COMPUTERNAME") ?: "unknown"}")
        val profile = ShootingProfile(
            id = "truing-probe",
            title = ".308 Win",
            distanceYards = 100f,
            caliberName = "308_WIN",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Probe Rifle",
            bulletGrain = "168",
            velocityFps = "2650",
            ballisticCoefficient = 0.462f,
            zeroDistanceYards = 100f
        )
        val input = TruingInput(
            profile = profile,
            targetDistanceMeters = 300f,
            observedElevationMil = 1.3f,
            turretIncrement = TurretIncrement.MIL_TENTH,
            mode = TruingMode.MUZZLE_VELOCITY
        )
        val useCase = ValidateTrajectoryTruingUseCase(Dispatchers.Unconfined)
        val threadBean = (ManagementFactory.getThreadMXBean() as? ThreadMXBean)
            ?.takeIf { it.isThreadAllocatedMemorySupported }
            ?.also { if (!it.isThreadAllocatedMemoryEnabled) it.isThreadAllocatedMemoryEnabled = true }

        repeat(2) { latestVelocityMps = useCase(input).truedVelocityMps }
        val timeNs = LongArray(5)
        val allocatedBytes = LongArray(5)
        var converged = false
        var residualMil = Float.NaN
        for (index in timeNs.indices) {
            val beforeThread = Thread.currentThread().id
            val beforeBytes = threadBean?.getThreadAllocatedBytes(beforeThread) ?: -1L
            val beforeNs = System.nanoTime()
            val result = useCase(input)
            timeNs[index] = System.nanoTime() - beforeNs
            val afterThread = Thread.currentThread().id
            val afterBytes = threadBean?.getThreadAllocatedBytes(afterThread) ?: -1L
            allocatedBytes[index] = if (beforeThread == afterThread && beforeBytes >= 0 && afterBytes >= 0) {
                afterBytes - beforeBytes
            } else -1L
            latestVelocityMps = result.truedVelocityMps
            converged = result.isConverged
            residualMil = result.simulatedElevationMil - result.targetElevationMil
        }
        val sorted = timeNs.sorted()
        println(String.format(
            Locale.US,
            "TRUING_PROBE imperial_2650fps_300m_1p3mil warmups=2 n=%d median_ms=%.6f p90_ms=%.6f min_ms=%.6f max_ms=%.6f converged=%s residual_mil=%.8f trued_mps=%.5f samples_ns=%s allocated_bytes=%s",
            sorted.size, sorted[2] / 1e6, sorted[3] / 1e6, sorted.first() / 1e6,
            sorted.last() / 1e6, converged, residualMil, latestVelocityMps,
            timeNs.joinToString(","),
            if (allocatedBytes.all { it >= 0 }) allocatedBytes.joinToString(",") else "NOT_RUN"
        ))
    }

    companion object {
        @Volatile private var latestVelocityMps = 0f
    }
}
