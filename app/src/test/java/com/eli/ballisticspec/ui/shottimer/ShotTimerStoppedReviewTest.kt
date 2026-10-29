package com.eli.ballisticspec.ui.shottimer

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.ui.ShotTimerStoppedReview
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiState
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-w1200dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShotTimerStoppedReviewTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val list get() = rule.onNodeWithTag("stopped_review_list")
    private val header get() = rule.onNodeWithTag("stopped_review_header")

    private fun ready(count: Int) = ShotTimerUiState.Ready(
        timerState = TimerState.Stopped(9870L, count, emptyList(), false),
        activeProfile = null, displayRifleName = null, displayCaliberName = null,
        isCustomRifle = false, sensitivityThreshold = .8f, echoLockoutMs = 100,
        delayMode = StartDelayMode.RANDOM_1_3S, parTimeMillis = 9000L,
        rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode = TimerOperatingMode.LIVE_FIRE, highVisHud = false,
        splits = (1..count).map {
            ShotRecord("review-$it", "review", it, it * 200L, if (it == 1) 1100L else 200L)
        }.toImmutableList(),
        // Deliberately differs from stopped elapsed time; the UI must display 9.87s.
        metrics = CalculateShotSplitsUseCase.SplitMetrics(1234L, 1100L, 200L, 200L, 200L)
    )

    @androidx.compose.runtime.Composable
    private fun Review(
        count: Int = 50,
        width: Int = 400,
        height: Int = 760,
        fontScale: Float = 1f,
        rtl: Boolean = false,
        landscape: Boolean = false
    ) {
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, fontScale),
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            MaterialTheme {
                ShotTimerStoppedReview(ready(count), landscape,
                    Modifier.requiredSize(width.dp, height.dp),
                    profileContent = { Box(Modifier.fillMaxWidth().height(48.dp).testTag("review_profile")) },
                    setupContent = { Box(Modifier.fillMaxWidth().height(80.dp).testTag("review_setup")) },
                    controls = {
                        Button(onClick = {}, modifier = Modifier.height(64.dp).testTag("review_start")) {
                            Text(stringResource(R.string.shot_timer_start))
                        }
                    })
            }
        }
    }

    private fun assertSingleSummary() {
        rule.onAllNodesWithTag("stopped_review_summary").assertCountEquals(1)
        rule.onNodeWithTag("stopped_review_summary")
            .assertTextContains("9.87s", substring = true)
            .assertTextContains(context.getString(R.string.shot_timer_over_par), substring = true)
    }

    private fun assertLastAboveControls(count: Int) {
        list.performScrollToNode(hasTestTag("shot_split_review-$count"))
        list.performTouchInput { swipeUp() }
        val last = rule.onNodeWithTag("shot_split_review-$count").assertIsDisplayed().getUnclippedBoundsInRoot()
        val controls = rule.onNodeWithTag("stopped_review_controls").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("Final row must end above fixed controls: row=$last controls=$controls", last.bottom <= controls.top + 1.dp)
    }

    @Test fun emptyStopKeepsElapsedSummaryAndControls() {
        rule.setContent { Review(count = 0) }
        assertSingleSummary()
        rule.onNodeWithText(context.getString(R.string.shot_timer_no_shots_stopped)).assertIsDisplayed()
        rule.onNodeWithTag("review_start").assertIsDisplayed().assertHasClickAction()
    }

@Test fun shortLandscapeInitiallyShowsShotsAndKeepsReviewDetailsReachable() {
        rule.setContent { Review(count = 6, width = 800, height = 296, landscape = true) }
        assertSingleSummary()
        rule.onNodeWithTag("shot_split_review-1").assertIsDisplayed()
        rule.onNodeWithTag("review_start").assertIsDisplayed().assertHasClickAction()
        list.performScrollToNode(hasTestTag("review_profile"))
        rule.onNodeWithTag("review_profile").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("review_setup"))
        rule.onNodeWithTag("review_setup").assertIsDisplayed()
    }
    @Test fun oneShotIsReachable() { rule.setContent { Review(count = 1) }; assertLastAboveControls(1) }
    @Test fun fourShotsAreReachable() { rule.setContent { Review(count = 4) }; assertLastAboveControls(4) }
    @Test fun fiveShotsAreReachable() { rule.setContent { Review(count = 5) }; assertLastAboveControls(5) }
    @Test fun fiftyShotsAreReachable() { rule.setContent { Review() }; assertLastAboveControls(50) }
    @Test fun twoHundredShotsAreReachable() { rule.setContent { Review(count = 200) }; assertLastAboveControls(200) }

    @Test fun headerDragCollapsesAndPreservesElapsedParAndSingleSummary() {
        rule.setContent { Review() }
        val expanded = header.fetchSemanticsNode().boundsInRoot.height
        assertSingleSummary()
        header.performTouchInput { swipeUp(durationMillis = 900) }
        rule.waitForIdle()
        val compact = header.fetchSemanticsNode().boundsInRoot.height
        assertTrue("Header drag must shrink summary", compact < expanded)
        assertSingleSummary()
        // Reverse motion while later shots are visible must first reveal earlier rows.
        list.performScrollToNode(hasTestTag("shot_split_review-40"))
        list.performTouchInput { swipe(center, center.copy(y = center.y + height * .15f), 600) }
        assertEquals(compact, header.fetchSemanticsNode().boundsInRoot.height, 1f)
        list.performScrollToIndex(0)
        header.performTouchInput { swipeDown(durationMillis = 900) }
        assertEquals(expanded, header.fetchSemanticsNode().boundsInRoot.height, 1f)
    }

    @Test fun listFlingCollapsesSummary() {
        rule.setContent { Review() }
        val expanded = header.fetchSemanticsNode().boundsInRoot.height
        list.performTouchInput { swipeUp(durationMillis = 100) }
        rule.waitForIdle()
        assertTrue(header.fetchSemanticsNode().boundsInRoot.height < expanded)
        assertSingleSummary()
    }

    @Test fun restoreAndOrdinaryRecompositionRetainReviewPosition() {
        val restoration = StateRestorationTester(rule)
        val recompose = mutableStateOf(0)
        restoration.setContent { recompose.value; Review() }
        header.performTouchInput { swipeUp(durationMillis = 900) }
        assertLastAboveControls(50)
        val compact = header.fetchSemanticsNode().boundsInRoot.height
        rule.runOnIdle { recompose.value++ }
        rule.onNodeWithTag("shot_split_review-50").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag("shot_split_review-50").assertIsDisplayed()
        assertEquals(compact, header.fetchSemanticsNode().boundsInRoot.height, 1f)
        assertSingleSummary()
    }

    @Test fun leavingStoppedBranchAndRemountingStartsExpandedAtBeginning() {
        val mounted = mutableStateOf(true)
        rule.setContent { if (mounted.value) Review() }
        val expanded = header.fetchSemanticsNode().boundsInRoot.height
        header.performTouchInput { swipeUp(durationMillis = 900) }
        assertLastAboveControls(50)
        rule.runOnIdle { mounted.value = false }
        rule.waitForIdle()
        rule.runOnIdle { mounted.value = true }
        assertEquals(expanded, header.fetchSemanticsNode().boundsInRoot.height, 1f)
        rule.onNodeWithTag("review_profile").assertIsDisplayed()
        rule.onNodeWithTag("shot_split_review-50").assertDoesNotExist()
    }

    @Test fun shortRtlLargeTextWindowKeepsPositiveViewportAndLastShotReachable() {
        rule.setContent { Review(width = 320, height = 160, fontScale = 2f, rtl = true, landscape = true) }
        val unclippedViewport = list.getUnclippedBoundsInRoot()
        assertTrue("Short window must keep at least 48dp for scrolling", unclippedViewport.bottom - unclippedViewport.top >= 48.dp)
        val viewport = list.fetchSemanticsNode().boundsInRoot
        val controls = rule.onNodeWithTag("stopped_review_controls").fetchSemanticsNode().boundsInRoot
        assertTrue("Viewport must end before controls", viewport.bottom <= controls.top + 1f)
        val pinnedHeader = header.getUnclippedBoundsInRoot()
        assertTrue("Pinned header/control must not overlap", pinnedHeader.bottom <= rule.onNodeWithTag("stopped_review_controls").getUnclippedBoundsInRoot().top)
        assertSingleSummary()
        assertLastAboveControls(50)
    }

    @Test fun resizeFromTwoPanesRetainsLastShotAnchor() {
        val wide = mutableStateOf(true)
        rule.setContent { Review(width = if (wide.value) 1000 else 400, landscape = wide.value) }
        list.performScrollToNode(hasTestTag("shot_split_review-25"))
        val viewport = list.fetchSemanticsNode().boundsInRoot
        val anchor = rule.onAllNodes(SemanticsMatcher("shot row") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("shot_split_review-") == true
        }).fetchSemanticsNodes().filter { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f && it.boundsInRoot.bottom > viewport.top && it.boundsInRoot.top < viewport.bottom }
            .minBy { it.boundsInRoot.top }.config[SemanticsProperties.TestTag]
        val offset = rule.onNodeWithTag(anchor).getUnclippedBoundsInRoot().top - list.getUnclippedBoundsInRoot().top
        rule.onNodeWithTag(anchor).assertIsDisplayed()
        rule.runOnIdle { wide.value = false }
        val after = rule.onNodeWithTag(anchor).getUnclippedBoundsInRoot().top - list.getUnclippedBoundsInRoot().top
        assertEquals("Anchor=$anchor before=$offset after=$after viewport=$viewport", offset.value, after.value, 1f)
        rule.onNodeWithTag(anchor).assertIsDisplayed()
        assertLastAboveControls(50)
        assertSingleSummary()
    }
}
