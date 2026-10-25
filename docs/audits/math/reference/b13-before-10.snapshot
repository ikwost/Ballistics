package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.MvTempNode
import org.junit.Assert.assertEquals
import org.junit.Test

class MvTempInterpolatorTest {

    @Test
    fun emptyTable_withZeroSensitivity_returnsFallbackVelocity() {
        val velocity = MvTempInterpolator.interpolateVelocity(
            table = emptyList(),
            targetTempCelsius = 25f,
            fallbackVelocityFps = 2800f,
            sensitivityFpsPerF = 0f
        )
        assertEquals(2800f, velocity, 0.01f)
    }

    @Test
    fun emptyTable_withSensitivity_appliesLinearSensitivityFrom59F() {
        // 25°C = 77°F. Delta from 59°F is 18°F.
        // Sensitivity 1.5 fps/°F -> 2800 + 18 * 1.5 = 2827 fps.
        val velocity = MvTempInterpolator.interpolateVelocity(
            table = emptyList(),
            targetTempCelsius = 25f,
            fallbackVelocityFps = 2800f,
            sensitivityFpsPerF = 1.5f
        )
        assertEquals(2827f, velocity, 0.5f)
    }

    @Test
    fun multiNodeTable_interpolatesExactBetweenNodes() {
        // Table: (0°C, 2750 fps), (15°C, 2800 fps), (35°C, 2850 fps)
        val table = listOf(
            MvTempNode(temperatureCelsius = 0f, velocityFps = 2750f),
            MvTempNode(temperatureCelsius = 15f, velocityFps = 2800f),
            MvTempNode(temperatureCelsius = 35f, velocityFps = 2850f)
        )

        // Query exactly at 15°C
        assertEquals(2800f, MvTempInterpolator.interpolateVelocity(table, 15f, 2800f), 0.01f)

        // Query at 7.5°C (halfway between 0°C and 15°C) -> 2775 fps
        assertEquals(2775f, MvTempInterpolator.interpolateVelocity(table, 7.5f, 2800f), 0.01f)

        // Query at 25°C (halfway between 15°C and 35°C) -> 2825 fps
        assertEquals(2825f, MvTempInterpolator.interpolateVelocity(table, 25f, 2800f), 0.01f)
    }

    @Test
    fun multiNodeTable_extrapolatesBeyondBounds() {
        val table = listOf(
            MvTempNode(temperatureCelsius = 0f, velocityFps = 2750f),
            MvTempNode(temperatureCelsius = 10f, velocityFps = 2800f)
        )
        // Slope = (2800 - 2750) / 10 = 5 fps/°C
        // Query at -10°C -> 2750 + (-10 - 0) * 5 = 2700 fps
        assertEquals(2700f, MvTempInterpolator.interpolateVelocity(table, -10f, 2800f), 0.01f)

        // Query at 20°C -> 2800 + (20 - 10) * 5 = 2850 fps
        assertEquals(2850f, MvTempInterpolator.interpolateVelocity(table, 20f, 2800f), 0.01f)
    }
}
