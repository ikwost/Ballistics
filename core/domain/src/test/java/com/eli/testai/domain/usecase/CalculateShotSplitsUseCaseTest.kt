package com.eli.testai.domain.usecase

import com.eli.testai.core.model.ShotRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateShotSplitsUseCaseTest {

    private val useCase = CalculateShotSplitsUseCase()

    @Test
    fun testEmptyShotsYieldsZero() {
        val result = useCase.calculate(emptyList())
        assertEquals(0L, result.totalTimeMs)
        assertEquals(0L, result.firstShotMs)
        assertEquals(0L, result.avgSplitMs)
        assertEquals(0L, result.bestSplitMs)
        assertEquals(0L, result.worstSplitMs)
    }

    @Test
    fun testSingleShotMetrics() {
        val shots = listOf(
            ShotRecord(sessionId = "s1", shotNumber = 1, splitTimeMillis = 1500L, absoluteTimeMillis = 1500L)
        )
        val result = useCase.calculate(shots)
        assertEquals(1500L, result.totalTimeMs)
        assertEquals(1500L, result.firstShotMs)
        assertEquals(0L, result.avgSplitMs)
        assertEquals(0L, result.bestSplitMs)
        assertEquals(0L, result.worstSplitMs)
    }

    @Test
    fun testSplitMetricsWithFiveShots() {
        val shots = listOf(
            ShotRecord(sessionId = "s1", shotNumber = 1, splitTimeMillis = 1200L, absoluteTimeMillis = 1200L),
            ShotRecord(sessionId = "s1", shotNumber = 2, splitTimeMillis = 250L, absoluteTimeMillis = 1450L),
            ShotRecord(sessionId = "s1", shotNumber = 3, splitTimeMillis = 200L, absoluteTimeMillis = 1650L),
            ShotRecord(sessionId = "s1", shotNumber = 4, splitTimeMillis = 300L, absoluteTimeMillis = 1950L),
            ShotRecord(sessionId = "s1", shotNumber = 5, splitTimeMillis = 250L, absoluteTimeMillis = 2200L)
        )
        val result = useCase.calculate(shots)
        assertEquals(2200L, result.totalTimeMs)
        assertEquals(1200L, result.firstShotMs)
        assertEquals(250L, result.avgSplitMs) // (250 + 200 + 300 + 250) / 4 = 250
        assertEquals(200L, result.bestSplitMs)
        assertEquals(300L, result.worstSplitMs)
    }
}
