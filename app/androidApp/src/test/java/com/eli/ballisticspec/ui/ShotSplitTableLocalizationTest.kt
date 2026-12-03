package com.eli.ballisticspec.ui

import android.content.Context
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.shottimer.ui.components.ShotSplitTable
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShotSplitTableLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun shot(n: Int, split: Long, delta: Long? = null, late: Boolean = delta != null) =
        ShotRecord("shot-$n", "saved", n, split, 2000L + n, isLate = late, deltaToParMillis = delta)
    private fun text(key: Int, vararg args: Any) = String.format(Locale.US, context.getString(key), *args)
    private fun checkLocalizedRows() {
        val rows = listOf(shot(1, 1234), shot(2, 321, 300), shot(3, 789, 301), shot(4, 456, late = true))
        rule.setContent { MaterialTheme { ShotSplitTable(rows.toImmutableList()) } }
        rule.onNodeWithText(context.getString(R.string.shot_timer_badge_first)).assertExists()
        rule.onNodeWithText("1.23s").assertExists()
        rule.onNodeWithText("+0.32s").assertExists()
        rule.onNodeWithText(context.getString(R.string.shot_timer_badge_best)).assertExists()
        rule.onNodeWithText(context.getString(R.string.shot_timer_badge_slow)).assertExists()
        rule.onNodeWithText(text(R.string.shot_timer_total_grace_format, 2.002, .300)).assertExists()
        rule.onNodeWithText(text(R.string.shot_timer_total_overtime_format, 2.003, .301)).assertExists()
        rule.onNodeWithText("2.00s (" + context.getString(R.string.shot_timer_badge_late) + ")").assertExists()
        assertTrue(rows[1].isWithinGraceWindow); assertFalse(rows[1].isOvertimePenalty)
        assertFalse(rows[2].isWithinGraceWindow); assertTrue(rows[2].isOvertimePenalty)
        assertNull(rows[3].deltaToParMillis)
    }
    @Test fun actualGermanRowsKeepGraceOvertimeAndStoredFlags() = checkLocalizedRows()
    @Test @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun actualHebrewRowsKeepUSNumbers() = checkLocalizedRows()
    @Test @Config(sdk = [34], qualifiers = "ar-w600dp-h1600dp")
    fun actualArabicRowsKeepUSNumbers() = checkLocalizedRows()
    @Test @Config(sdk = [34], qualifiers = "fa-w600dp-h1600dp")
    fun actualPersianRowsKeepUSNumbers() = checkLocalizedRows()
    @Test fun equalSubsequentSplitsDoNotInventBestOrSlowBadges() {
        rule.setContent { MaterialTheme { ShotSplitTable(persistentListOf(shot(1, 1000), shot(2, 500), shot(3, 500))) } }
        rule.onAllNodesWithText(context.getString(R.string.shot_timer_badge_best)).assertCountEquals(0)
        rule.onAllNodesWithText(context.getString(R.string.shot_timer_badge_slow)).assertCountEquals(0)
        rule.onAllNodesWithText("+0.50s").assertCountEquals(2)
    }
    @Test fun emptyComponentUsesLocalizedEmptyState() {
        rule.setContent { MaterialTheme { ShotSplitTable(persistentListOf()) } }
        rule.onNodeWithText(context.getString(R.string.shot_timer_no_shots)).assertExists()
    }
    @Test fun actualLazyListAutomaticallyRevealsNewLastShot() {
        val rows = mutableStateOf(listOf(shot(1, 1234)))
        rule.setContent { MaterialTheme { ShotSplitTable(rows.value.toImmutableList(), Modifier.height(320.dp)) } }
        rule.onNodeWithText("#1").assertIsDisplayed()
        rule.runOnIdle { rows.value = (1..40).map { shot(it, 1000 + it.toLong()) } }
        rule.waitForIdle()
        rule.onNodeWithText("#40").assertIsDisplayed()
        rule.onNodeWithText("#1").assertDoesNotExist()
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        rule.onNodeWithText(context.getString(R.string.shot_timer_badge_first)).assertIsDisplayed()
    }
}
