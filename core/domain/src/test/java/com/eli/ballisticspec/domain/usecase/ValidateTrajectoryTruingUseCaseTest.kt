package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateTrajectoryTruingUseCaseTest {

    private val useCase = ValidateTrajectoryTruingUseCase()

    @Test
    fun `invoke with MUZZLE_VELOCITY at supersonic Mach 1_2 converges successfully`() = runTest {
        val profile = ShootingProfile(
            id = "prof-test",
            title = ".308 Win",
            distanceYards = 100f,
            caliberName = "308_WIN",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Test Rifle",
            bulletGrain = "168",
            velocityFps = "2650",
            ballisticCoefficient = 0.462f,
            zeroDistanceYards = 100f
        )

        // At 300m, a 2650 fps bullet is comfortably supersonic (Mach > 1.8)
        val input = TruingInput(
            profile = profile,
            targetDistanceMeters = 300f,
            observedElevationMil = 1.3f,
            turretIncrement = TurretIncrement.MIL_TENTH,
            mode = TruingMode.MUZZLE_VELOCITY
        )

        val result = useCase(input)
        assertTrue("Truing should converge at Mach >= 1.20", result.isConverged)
        assertTrue("Trued velocity must be positive", result.truedVelocityFps > 1000f)
    }

    @Test
    fun `invoke with MUZZLE_VELOCITY below Mach 1_2 throws IllegalStateException`() = runTest {
        val profile = ShootingProfile(
            id = "prof-test-subsonic",
            title = ".300 Blackout Subsonic",
            distanceYards = 50f,
            caliberName = "300_BLK",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Shorty",
            bulletGrain = "220",
            velocityFps = "1050", // Subsonic at muzzle! Mach ~ 0.95
            ballisticCoefficient = 0.350f,
            zeroDistanceYards = 50f
        )

        val input = TruingInput(
            profile = profile,
            targetDistanceMeters = 200f,
            observedElevationMil = 6.5f,
            turretIncrement = TurretIncrement.MIL_TENTH,
            mode = TruingMode.MUZZLE_VELOCITY
        )

        var caughtException = false
        try {
            useCase(input)
        } catch (e: IllegalStateException) {
            caughtException = true
            assertTrue("Error message must mention Mach >= 1.20", e.message?.contains("Mach >= 1.20") == true)
        }
        assertTrue("Should reject MV truing below Mach 1.20", caughtException)
    }
}
