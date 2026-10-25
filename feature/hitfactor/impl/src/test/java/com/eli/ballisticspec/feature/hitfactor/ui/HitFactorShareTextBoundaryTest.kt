package com.eli.ballisticspec.feature.hitfactor.ui

import android.content.Context
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Frozen decimal references, independent of model getters and formatter arithmetic. */
class HitFactorShareTextBoundaryTest {
    private val context = mockk<Context> {
        every { getString(any()) } returns "label"
        every { getString(any(), *anyVararg()) } returns "summary"
        every { getString(R.string.shot_timer_hf_hero_label) } returns "HF"
    }

    private fun share(score: HitFactorScore) =
        generateHitFactorShareText(context, score, "Major", "Minor")

    private fun line(text: String, category: String): String =
        text.lineSequence().single { it.contains(" $category: ") }.substringAfter(" $category: ")

    private fun assertRows(category: String, cases: List<Pair<Int, String>>, score: (Int) -> HitFactorScore) {
        // Evaluate every frozen row even on RED, then report all mismatches together.
        val mismatches = cases.mapNotNull { (count, expected) ->
            val actual = line(share(score(count)), category)
            if (actual == "$count ($expected pts)") null else "$category count=$count expected=$expected actual=$actual"
        }
        assertEquals(emptyList<String>(), mismatches)
    }

    @Test fun aThresholdsBothPowerFactors() {
        for (pf in ScoringPowerFactor.entries) assertRows("A", listOf(
            429496728 to "2147483640", 429496729 to "2147483645",
            429496730 to "2147483650", 429496731 to "2147483655"
        )) { HitFactorScore(powerFactor = pf, aHits = it) }
    }
    @Test fun majorCThresholds() = assertRows("C", listOf(
        536870910 to "2147483640", 536870911 to "2147483644",
        536870912 to "2147483648", 536870913 to "2147483652"
    )) { HitFactorScore(powerFactor = ScoringPowerFactor.MAJOR, cHits = it) }
    @Test fun minorCThresholds() = assertRows("C", listOf(
        715827881 to "2147483643", 715827882 to "2147483646",
        715827883 to "2147483649", 715827884 to "2147483652"
    )) { HitFactorScore(cHits = it) }
    @Test fun majorDThresholds() = assertRows("D", listOf(
        1073741822 to "2147483644", 1073741823 to "2147483646",
        1073741824 to "2147483648", 1073741825 to "2147483650"
    )) { HitFactorScore(powerFactor = ScoringPowerFactor.MAJOR, dHits = it) }
    @Test fun minorDRepresentableEndpoints() = assertRows("D", listOf(
        0 to "0", 2147483646 to "2147483646", 2147483647 to "2147483647"
    )) { HitFactorScore(dHits = it) }

    private val penaltyRows = listOf(
        214748363 to "-2147483630", 214748364 to "-2147483640",
        214748365 to "-2147483650", 214748366 to "-2147483660"
    )
    @Test fun missThresholdsBothPowerFactors() {
        for (pf in ScoringPowerFactor.entries) assertRows("Misses", penaltyRows) { HitFactorScore(powerFactor = pf, misses = it) }
    }
    @Test fun noShootThresholdsBothPowerFactors() {
        for (pf in ScoringPowerFactor.entries) assertRows("No-Shoots", penaltyRows) { HitFactorScore(powerFactor = pf, noShoots = it) }
    }
    @Test fun proceduralThresholdsBothPowerFactors() {
        for (pf in ScoringPowerFactor.entries) assertRows("Procedurals", penaltyRows) { HitFactorScore(powerFactor = pf, procedurals = it) }
    }
    private fun assertSix(score: HitFactorScore, expected: List<String>) {
        val text = share(score)
        val categories = listOf("A", "C", "D", "Misses", "No-Shoots", "Procedurals")
        assertEquals(expected, categories.map { line(text, it) })
        for (category in categories.drop(3)) assertEquals(1, line(text, category).count { it == '-' })
    }
    @Test fun zeroBothPowerFactors() {
        for (pf in ScoringPowerFactor.entries) assertSix(HitFactorScore(powerFactor = pf), listOf(
            "0 (0 pts)", "0 (0 pts)", "0 (0 pts)", "0 (-0 pts)", "0 (-0 pts)", "0 (-0 pts)"
        ))
    }
    @Test fun allSixMaximumMajor() = assertSix(
        HitFactorScore(ScoringPowerFactor.MAJOR, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE),
        listOf("2147483647 (10737418235 pts)", "2147483647 (8589934588 pts)", "2147483647 (4294967294 pts)",
            "2147483647 (-21474836470 pts)", "2147483647 (-21474836470 pts)", "2147483647 (-21474836470 pts)")
    )
    @Test fun allSixMaximumMinor() = assertSix(
        HitFactorScore(ScoringPowerFactor.MINOR, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE),
        listOf("2147483647 (10737418235 pts)", "2147483647 (6442450941 pts)", "2147483647 (2147483647 pts)",
            "2147483647 (-21474836470 pts)", "2147483647 (-21474836470 pts)", "2147483647 (-21474836470 pts)")
    )
    @Test fun ordinaryCompositeMajorAndMinor() {
        assertSix(HitFactorScore(ScoringPowerFactor.MAJOR, 10, 3, 2, 1, 2, 3, 2.0),
            listOf("10 (50 pts)", "3 (12 pts)", "2 (4 pts)", "1 (-10 pts)", "2 (-20 pts)", "3 (-30 pts)"))
        assertSix(HitFactorScore(ScoringPowerFactor.MINOR, 10, 3, 2, 1, 2, 3, 2.0),
            listOf("10 (50 pts)", "3 (9 pts)", "2 (2 pts)", "1 (-10 pts)", "2 (-20 pts)", "3 (-30 pts)"))
    }
    @Test fun negativeInputsAreNormalizedByActualUseCase() {
        val score = CalculateHitFactorUseCase()(aHits = -1, cHits = Int.MIN_VALUE, dHits = -3,
            misses = -4, noShoots = Int.MIN_VALUE, procedurals = -6, stageTimeSeconds = 2.0)
        assertSix(score, listOf("0 (0 pts)", "0 (0 pts)", "0 (0 pts)", "0 (-0 pts)", "0 (-0 pts)", "0 (-0 pts)"))
    }
    @Test fun freshNullAndSentinelTimerHandoffsReachFormatter() {
        for (sessionId in listOf(null, "sentinel-history-id")) {
            val vm = HitFactorViewModel(HitFactorUseCases(CalculateHitFactorUseCase(), CalculateTacticalBreakEvenUseCase()))
            vm.initialize(2.0, 429496730, sessionId)
            val state = vm.uiState.value as HitFactorUiState.Ready
            assertEquals(sessionId, state.sessionId)
            assertEquals(1073741825.0, state.score.hitFactor, 0.0)
            assertEquals(Int.MAX_VALUE, state.score.rawPoints) // existing capped summary contract
            val text = share(state.score)
            assertTrue(text, text.contains("HF: 1073741825.0000"))
            assertEquals("429496730 (2147483650 pts)", line(text, "A"))
        }
    }
    @Test fun largeCancellationKeepsExactComponentsAndSmallHitFactor() {
        val score = CalculateHitFactorUseCase()(aHits = 500000000, misses = 249999999, stageTimeSeconds = 2.0)
        assertEquals(10, score.rawPoints)
        assertEquals(5.0, score.hitFactor, 0.0)
        val text = share(score)
        assertTrue(text, text.contains("HF: 5.0000"))
        assertEquals(listOf("500000000 (2500000000 pts)", "249999999 (-2499999990 pts)"),
            listOf(line(text, "A"), line(text, "Misses")))
    }
}
