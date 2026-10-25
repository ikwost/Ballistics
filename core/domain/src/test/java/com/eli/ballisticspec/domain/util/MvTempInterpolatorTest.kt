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
        assertEquals(2827f, velocity, 0.01f)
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

    private fun exact(expected: Float, table: List<MvTempNode>, query: Float, sensitivity: Float = 0f) {
        assertEquals(expected.toBits(), MvTempInterpolator.interpolateVelocity(table, query, 2800f, sensitivity).toBits())
    }
    private fun rejects(table: List<MvTempNode> = emptyList(), query: Float = 15f,
                        fallback: Float = 2800f, sensitivity: Float = 0f) {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            MvTempInterpolator.interpolateVelocity(table, query, fallback, sensitivity)
        }
    }
    @Test fun representedTemperaturesHaveNoSnapBand() {
        exact(2775f, listOf(MvTempNode(0f,2750f), MvTempNode(.0005f,2800f)), .00025f)
    }
    @Test fun subnormalTemperatureIntervalsRemainDistinct() {
        exact(2850f, listOf(MvTempNode(0f,2750f), MvTempNode(Float.MIN_VALUE,2800f)), 2f*Float.MIN_VALUE)
    }
    @Test fun doubleDifferencesAvoidFiniteEndpointOverflow() {
        exact(2000f, listOf(MvTempNode(-Float.MAX_VALUE,1000f), MvTempNode(Float.MAX_VALUE,3000f)), 0f)
        exact(2800f, listOf(MvTempNode(Float.MAX_VALUE,2800f)), Float.MAX_VALUE, Float.MAX_VALUE)
    }
    @Test fun singletonAndSignedSensitivityKeepFahrenheitDelta() {
        for(table in listOf(emptyList(),listOf(MvTempNode(15f,2800f)))) {
            assertEquals(2827f, MvTempInterpolator.interpolateVelocity(table,25f,2800f,1.5f),.01f)
            assertEquals(2773f, MvTempInterpolator.interpolateVelocity(table,25f,2800f,-1.5f),.01f)
            exact(2800f,table,15f,0f)
        }
    }
    @Test fun exactNodeAndUnsortedCallerListArePreserved() {
        val table = mutableListOf(MvTempNode(35f,2850f),MvTempNode(0f,2750f),MvTempNode(15f,2800f))
        val before = table.toList()
        exact(2800f,table,15f)
        assertEquals(2775f,MvTempInterpolator.interpolateVelocity(table,7.5f,2800f),.01f)
        assertEquals(before,table)
        exact(Float.MIN_VALUE,listOf(MvTempNode(0f,Float.MIN_VALUE)),0f)
    }
    @Test fun allInvalidScalarsRejectEvenWhenUnused() {
        for(v in listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY)) {
            rejects(query=v); rejects(sensitivity=v); rejects(fallback=v)
            rejects(listOf(MvTempNode(v,2800f)))
            rejects(listOf(MvTempNode(0f,2800f),MvTempNode(10f,v)),query=0f)
        }
        for(v in listOf(0f,-1f)) {
            rejects(fallback=v); rejects(listOf(MvTempNode(0f,v)))
        }
    }
    @Test fun duplicateTemperaturesRejectEqualUnequalAndSignedZero() {
        for(table in listOf(listOf(MvTempNode(1f,100f),MvTempNode(1f,100f)),
            listOf(MvTempNode(1f,100f),MvTempNode(1f,200f)),
            listOf(MvTempNode(-0f,100f),MvTempNode(0f,200f)))) rejects(table,query=1f)
    }
    @Test fun finalFloatMustRemainFiniteAndPositive() {
        val table = listOf(MvTempNode(0f,1f),MvTempNode(1f,2f))
        rejects(table,query=-1f); rejects(table,query=-2f)
        rejects(listOf(MvTempNode(0f,Float.MAX_VALUE/2f),MvTempNode(1f,Float.MAX_VALUE)),query=2f)
        rejects(listOf(MvTempNode(0f,Float.MIN_VALUE),MvTempNode(1f,2f*Float.MIN_VALUE)),query=-.5f)
    }

}
