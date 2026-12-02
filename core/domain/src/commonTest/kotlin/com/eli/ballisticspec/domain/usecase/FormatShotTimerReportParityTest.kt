package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShotRecord
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FormatShotTimerReportParityTest {
    @Test
    fun formatsFirearmSplitsHalfUpRoundingAndLateTag() {
        val useCase = FormatShotTimerReportUseCase()
        val splits = listOf(
            ShotRecord(sessionId = "s1", shotNumber = 1, splitTimeMillis = 1500L, absoluteTimeMillis = 1500L),
            ShotRecord(sessionId = "s1", shotNumber = 2, splitTimeMillis = 350L, absoluteTimeMillis = 1850L),
            ShotRecord(sessionId = "s1", shotNumber = 3, splitTimeMillis = 400L, absoluteTimeMillis = 2250L, isLate = true)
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

        assertTrue("Firearm: Glock 17 (9mm)" in report)
        assertTrue("Total Time: 2.25s | Shots: 3" in report)
        assertTrue("Draw (1st Shot): 1.50s" in report)
        assertTrue("Best Split: 0.35s | Avg Split: 0.38s" in report)
        assertTrue("Par Time: 2.00s" in report)
        assertTrue("Shot #1: 1.50s (1st) -> Total: 1.50s" in report)
        assertTrue("Shot #2: +0.35s -> Total: 1.85s" in report)
        assertTrue("Shot #3: +0.40s -> Total: 2.25s [LATE]" in report)
        assertFalse("Time Limit:" in report)
    }

    @Test
    fun includesTimeLimitAndOmitsZeroSplitSummary() {
        val useCase = FormatShotTimerReportUseCase()
        val report = useCase(
            drillName = "Steel Challenge",
            totalTimeMs = 12_450L,
            shotCount = 6,
            parTimeMillis = 3500L,
            stageTimeLimitMillis = 30_000L
        )

        assertTrue("Total Time: 12.45s | Shots: 6" in report)
        assertTrue("Par Time: 3.50s" in report)
        assertTrue("Time Limit: 30.00s" in report)
        assertFalse("Firearm:" in report)
        assertFalse("Draw (1st Shot):" in report)
        assertFalse("Best Split:" in report)
    }
}
