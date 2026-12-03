package com.eli.ballisticspec.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.shottimer.ui.history.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShotTimerHistoryLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun text(key: Int, vararg args: Any): String = String.format(Locale.US, context.getString(key), *args)
    private fun session() = ShotTimerSession(
        id = "saved-locale", title = "User Drill ??? ??????? 1.25", timestampEpochMillis = 1700000000000,
        totalTimeMillis = 2345, shotCount = 17, firstShotMillis = 1234,
        averageSplitMillis = 456, bestSplitMillis = 321, worstSplitMillis = 789,
        parTimeMillis = 2044, profileName = "User .308 Win ???", notes = "User note 9.87",
        shots = listOf(ShotRecord("first", "saved-locale", 1, 1234, 1234),
            ShotRecord("later", "saved-locale", 2, 1111, 2345, isLate = true, deltaToParMillis = 301)))
    private fun mount(s: ShotTimerSession, actions: MutableList<ShotTimerHistoryUiAction> = mutableListOf(),
        scoring: MutableList<Triple<Double, Int, String?>> = mutableListOf()) {
        rule.setContent { MaterialTheme { ShotTimerHistoryScreen(
            ShotTimerHistoryUiState.Success(persistentListOf(s)), actions::add, {},
            onNavigateToHitFactor = { time, count, id -> scoring += Triple(time, count, id) }) } }
    }
    private fun share(s: ShotTimerSession): Intent {
        // Either old override or localized description reaches the existing actual callback for RED.
        rule.onNode(hasContentDescription("Share Session") or
            hasContentDescription(context.getString(R.string.shot_timer_share_cd))).performClick()
        val chooser = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertNotNull("actual Share must launch a chooser", chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals(expected(s), chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(context.getString(R.string.shot_timer_share_drill_title), chooser.getStringExtra(Intent.EXTRA_TITLE))
        return checkNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))
    }
    private fun expected(s: ShotTimerSession): String {
        val lines = mutableListOf(text(R.string.shot_timer_report_title), text(R.string.shot_timer_drill_prefix, s.title))
        if (!s.profileName.isNullOrBlank()) lines += text(R.string.shot_timer_report_firearm_format, checkNotNull(s.profileName))
        lines += text(R.string.shot_timer_report_summary_format, String.format(Locale.US, "%.2fs", s.totalTimeMillis / 1000.0), s.shotCount)
        if (s.firstShotMillis > 0) lines += text(R.string.shot_timer_report_draw_format, String.format(Locale.US, "%.2fs", s.firstShotMillis / 1000.0))
        if (s.bestSplitMillis > 0) lines += text(R.string.shot_timer_report_split_summary_format,
            String.format(Locale.US, "%.2fs", s.bestSplitMillis / 1000.0), String.format(Locale.US, "%.2fs", s.averageSplitMillis / 1000.0))
        s.parTimeMillis?.let { lines += text(R.string.shot_timer_par_time) + ": " + String.format(Locale.US, "%.2fs", it / 1000.0) }
        lines += ""
        lines += text(R.string.shot_timer_detailed_splits)
        s.shots.forEach { shot -> lines += text(R.string.shot_timer_report_shot_line_format,
            text(R.string.shot_timer_shot_num_format, shot.shotNumber),
            text(if (shot.shotNumber == 1) R.string.shot_timer_first_shot_split_format else R.string.shot_timer_subsequent_split_format, shot.splitTimeMillis / 1000.0),
            String.format(Locale.US, "%.2fs", shot.absoluteTimeMillis / 1000.0),
            if (shot.isLate) " [" + text(R.string.shot_timer_badge_late) + "]" else "") }
        return lines.joinToString("\n", postfix = "\n")
    }
    private fun assertShared(s: ShotTimerSession = session()) {
        mount(s)
        val intent = share(s)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals(expected(s), intent.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(intent.getStringExtra(Intent.EXTRA_TEXT)!!.contains("User note"))
    }
    @Test fun actualGermanSharePreservesCompleteReportAndStoredAggregates() = assertShared()
    @Test @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun actualHebrewSharePreservesCompleteReport() = assertShared()
    @Test @Config(sdk = [34], qualifiers = "ar-w600dp-h1600dp")
    fun actualArabicSharePreservesCompleteReport() = assertShared()
    @Test @Config(sdk = [34], qualifiers = "fa-w600dp-h1600dp")
    fun actualPersianSharePreservesCompleteReport() = assertShared()
    @Test fun emptyShotsOmitsOptionalLinesAndKeepsFinalNewline() = assertShared(session().copy(
        totalTimeMillis = 0, shotCount = 0, firstShotMillis = 0, bestSplitMillis = 0,
        averageSplitMillis = 999, profileName = "  ", parTimeMillis = null, shots = emptyList()))
    @Test fun oneShotRetainsDrawAndZeroParWithoutInventingIntershotAggregate() = assertShared(session().copy(
        shotCount = 1, bestSplitMillis = 0, averageSplitMillis = 0, parTimeMillis = 0,
        profileName = null, shots = session().shots.take(1)))
@Test fun expandedSessionSurvivesRestorationAndLazyItemDisposal() {
        val restoration = StateRestorationTester(rule)
        val sessions = (1..45).map { session().copy(id = "restore-$it", title = "Drill $it") }.toImmutableList()
        restoration.setContent {
            MaterialTheme {
                ShotTimerHistoryScreen(ShotTimerHistoryUiState.Success(sessions), {}, {})
            }
        }
        val firstCard = rule.onNodeWithTag("session_card_restore-1")
        firstCard.assert(SemanticsMatcher("localized expand action") {
            it.config[SemanticsActions.OnClick].label == context.getString(R.string.btn_expand_details)
        }).performClick()
        firstCard.assert(SemanticsMatcher("localized collapse action") {
            it.config[SemanticsActions.OnClick].label == context.getString(R.string.btn_collapse_details)
        })
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText(context.getString(R.string.shot_timer_detailed_splits)).assertExists()
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(44)
        rule.onNodeWithTag("session_card_restore-1").assertDoesNotExist()
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        rule.onNodeWithText(context.getString(R.string.shot_timer_detailed_splits)).assertExists()
        rule.onNodeWithTag("session_card_restore-1").assert(SemanticsMatcher("restored collapse action") {
            it.config[SemanticsActions.OnClick].label == context.getString(R.string.btn_collapse_details)
        }).performClick()
        rule.onNodeWithText(context.getString(R.string.shot_timer_detailed_splits)).assertDoesNotExist()
    }
    @Test fun actualExpansionAccessibilityDeleteCancelConfirmationAndExactScoringTransfer() {
        val s = session(); val actions = mutableListOf<ShotTimerHistoryUiAction>()
        val scoring = mutableListOf<Triple<Double, Int, String?>>()
        mount(s, actions, scoring)
        rule.onNodeWithTag("session_card_${s.id}").performClick()
        rule.onNodeWithText(context.getString(R.string.shot_timer_badge_first)).assertExists()
        rule.onNodeWithText(context.getString(R.string.shot_timer_badge_late)).assertExists()
        rule.onNodeWithText(context.getString(R.string.shot_timer_calculate_hf_action)).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf(Triple(2.345, 17, s.id)), scoring) }
        rule.onNodeWithContentDescription(context.getString(R.string.shot_timer_share_cd)).assertExists()
        rule.onNodeWithContentDescription(context.getString(R.string.delete)).performClick()
        rule.onNodeWithText(context.getString(R.string.cancel)).performClick()
        rule.runOnIdle { assertTrue(actions.isEmpty()) }
        rule.onNodeWithContentDescription(context.getString(R.string.delete)).performClick()
        rule.onNodeWithText(context.getString(R.string.delete), useUnmergedTree = true).performClick()
        rule.runOnIdle { assertEquals(listOf(ShotTimerHistoryUiAction.DeleteSession(s.id)), actions) }
    }
}
