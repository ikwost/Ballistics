package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShotRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateShotSplitsUseCaseTest {

    private val useCase = CalculateShotSplitsUseCase()

    @Test
    fun testEmptyShotsReturnsZeroMetrics() {
        val metrics = useCase.calculate(emptyList())
        assertEquals(0L, metrics.totalTimeMs)
        assertEquals(0L, metrics.firstShotMs)
        assertEquals(0L, metrics.avgSplitMs)
        assertEquals(0L, metrics.bestSplitMs)
        assertEquals(0L, metrics.worstSplitMs)
    }

    @Test
    fun testSingleShotMetrics() {
        val shot = ShotRecord(
            id = "s1",
            sessionId = "sess1",
            shotNumber = 1,
            splitTimeMillis = 1450L,
            absoluteTimeMillis = 1450L
        )
        val metrics = useCase.calculate(listOf(shot))
        assertEquals(1450L, metrics.totalTimeMs)
        assertEquals(1450L, metrics.firstShotMs)
        assertEquals(0L, metrics.avgSplitMs)
        assertEquals(0L, metrics.bestSplitMs)
        assertEquals(0L, metrics.worstSplitMs)
    }

    @Test
    fun testMultipleShotsCalculatesSplitsCorrectly() {
        val shot1 = ShotRecord(id = "s1", sessionId = "sess1", shotNumber = 1, splitTimeMillis = 1200L, absoluteTimeMillis = 1200L)
        val shot2 = ShotRecord(id = "s2", sessionId = "sess1", shotNumber = 2, splitTimeMillis = 250L, absoluteTimeMillis = 1450L)
        val shot3 = ShotRecord(id = "s3", sessionId = "sess1", shotNumber = 3, splitTimeMillis = 350L, absoluteTimeMillis = 1800L)
        val shot4 = ShotRecord(id = "s4", sessionId = "sess1", shotNumber = 4, splitTimeMillis = 200L, absoluteTimeMillis = 2000L)

        val metrics = useCase.calculate(listOf(shot1, shot2, shot3, shot4))
        assertEquals(2000L, metrics.totalTimeMs)
        assertEquals(1200L, metrics.firstShotMs)
        // Splits after 1st: 250, 350, 200 -> avg = (250+350+200)/3 = 266L
        assertEquals(266L, metrics.avgSplitMs)
        assertEquals(200L, metrics.bestSplitMs)
        assertEquals(350L, metrics.worstSplitMs)
    }
}
