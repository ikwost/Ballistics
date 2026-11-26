package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShotRecord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FormatShotTimerReportUseCaseTest {

    private lateinit var useCase: FormatShotTimerReportUseCase

    @Before
    fun setUp() {
        useCase = FormatShotTimerReportUseCase()
    }

    @Test
    fun `generates report with firearm and split times`() {
        val splits = listOf(
            ShotRecord(sessionId = "test-session", shotNumber = 1, splitTimeMillis = 1500L, absoluteTimeMillis = 1500L, isLate = false),
            ShotRecord(sessionId = "test-session", shotNumber = 2, splitTimeMillis = 350L, absoluteTimeMillis = 1850L, isLate = false),
            ShotRecord(sessionId = "test-session", shotNumber = 3, splitTimeMillis = 400L, absoluteTimeMillis = 2250L, isLate = true)
        )

        val report = useCase(
            drillName = "Bill Drill",
            displayRifleName = "Glock 17",
            displayCaliberName = "9mm",
            totalTimeMs = 2250L,
            shotCount = 3,
            firstShotMs = 1500L,
            bestSplitMs = 350L,
            avgSplitMs = 375L,
            parTimeMillis = 2000L,
            splits = splits
        )

        assertTrue(report.contains("Bill Drill"))
        assertTrue(report.contains("Firearm: Glock 17 (9mm)"))
        assertTrue(report.contains("Total Time: 2.25s | Shots: 3"))
        assertTrue(report.contains("Draw (1st Shot): 1.50s"))
        assertTrue(report.contains("Best Split: 0.35s | Avg Split: 0.38s"))
        assertTrue(report.contains("Par Time: 2.00s"))
        assertTrue(report.contains("Shot #1: 1.50s (1st) -> Total: 1.50s"))
        assertTrue(report.contains("Shot #2: +0.35s -> Total: 1.85s"))
        assertTrue(report.contains("Shot #3: +0.40s -> Total: 2.25s [LATE]"))
        assertFalse(report.contains("Time Limit:"))
    }

    @Test
    fun `includes time limit line when stageTimeLimitMillis is provided`() {
        val report = useCase(
            drillName = "Steel Challenge",
            totalTimeMs = 12_450L,
            shotCount = 6,
            parTimeMillis = 3500L,
            stageTimeLimitMillis = 30_000L
        )

        assertTrue(report.contains("Par Time: 3.50s"))
        assertTrue(report.contains("Time Limit: 30.00s"))
    }
}
