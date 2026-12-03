package com.eli.ballisticspec.ui.shottimer

import android.content.res.Configuration
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.platform.graphics.HardwareRendererCompat
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.ui.ShotTimerScreen
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiState
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/** Native rendering evidence with synthetic stopped data; never starts recording or a service. */
@RunWith(AndroidJUnit4::class)
class ShotTimerStoppedReviewDeviceTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val list get() = rule.onNodeWithTag("stopped_review_list")
    private val header get() = rule.onNodeWithTag("stopped_review_header")
    private val evidence = "${System.currentTimeMillis()}-${UUID.randomUUID()}"
    private var priorDrawingEnabled = false

    @Before fun enableDrawingForEvidence() {
        priorDrawingEnabled = HardwareRendererCompat.isDrawingEnabled()
        Log.i("StoppedReviewEvidence", "priorDrawingEnabled=$priorDrawingEnabled")
        HardwareRendererCompat.setDrawingEnabled(true)
    }

    @After fun restoreDrawingAfterEvidence() {
        HardwareRendererCompat.setDrawingEnabled(priorDrawingEnabled)
    }

    private fun ready(count: Int) = ShotTimerUiState.Ready(
        timerState = TimerState.Stopped(9870L, count, emptyList(), false),
        activeProfile = null, displayRifleName = "AR-15", displayCaliberName = "5.56 NATO",
        isCustomRifle = false, sensitivityThreshold = .8f, echoLockoutMs = 100,
        delayMode = StartDelayMode.RANDOM_1_3S, parTimeMillis = 9000L,
        rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode = TimerOperatingMode.LIVE_FIRE, highVisHud = false,
        splits = (1..count).map { ShotRecord("device-$it", "review", it, it * 200L, if (it == 1) 1100L else 200L) }.toImmutableList(),
        metrics = CalculateShotSplitsUseCase.SplitMetrics(1234L, 1100L, 200L, 200L, 200L)
    )

    @Composable
    private fun Screen(count: Int, shortRtl: Boolean = false) {
        val density = LocalDensity.current
        val configuration = Configuration(LocalConfiguration.current).apply {
            orientation = if (shortRtl) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
            if (shortRtl) screenHeightDp = 320
        }
        CompositionLocalProvider(
            LocalConfiguration provides configuration,
            LocalDensity provides Density(density.density, if (shortRtl) 2f else 1f),
            LocalLayoutDirection provides if (shortRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            BallisticSpecTheme(darkTheme = false) {
                Box(if (shortRtl) Modifier.fillMaxWidth().height(320.dp) else Modifier.fillMaxSize()) {
                    ShotTimerScreen(
                        state = ready(count), liveRmsFlow = MutableStateFlow(0f), onAction = {},
                        onStartClick = {}, onOpenSensClick = {}, showSensDialog = false,
                        onDismissSensDialog = {}, onShareClick = {}, onNavigateBack = {}, onNavigateToHistory = {}
                    )
                }
            }
        }
    }

    private fun screenshot(label: String) {
        rule.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val directory = File(context.cacheDir, "shottimer-review/$evidence").apply { check(mkdirs() || isDirectory) }
        val file = File(directory, "$label.png")
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
        Log.i("StoppedReviewEvidence", file.absolutePath)
    }

    private fun lastShotAboveControls(count: Int) {
        list.performScrollToNode(hasTestTag("shot_split_device-$count"))
        list.performTouchInput { swipeUp() }
        val row = rule.onNodeWithTag("shot_split_device-$count").assertIsDisplayed().getUnclippedBoundsInRoot()
        val controls = rule.onNodeWithTag("stopped_review_controls").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("Last row=$row controls=$controls", row.bottom <= controls.top + 1.dp)
    }

    @Test fun portraitCollapseLastShotAndSaveDismissKeepReviewPosition() {
        rule.setContent { Screen(200) }
        rule.onAllNodesWithTag("stopped_review_summary").assertCountEquals(1)
        rule.onNodeWithTag("stopped_review_summary").assertTextContains("9.87s", substring = true)
        screenshot("portrait-initial")
        val expanded = header.getUnclippedBoundsInRoot()
        header.performTouchInput { swipeUp(durationMillis = 900) }
        val compact = header.getUnclippedBoundsInRoot()
        assertTrue("Header must collapse", compact.bottom - compact.top < expanded.bottom - expanded.top)
        rule.onAllNodesWithTag("stopped_review_summary").assertCountEquals(1)
        rule.onNodeWithTag("stopped_review_summary").assertTextContains("9.87s", substring = true)
        screenshot("portrait-compact")
        lastShotAboveControls(200)
        screenshot("portrait-final-row")
        val beforeDialog = rule.onNodeWithTag("shot_split_device-200").getUnclippedBoundsInRoot()
        rule.onNodeWithContentDescription(context.getString(R.string.btn_save)).performClick()
        rule.onNodeWithText(context.getString(R.string.shot_timer_save_dialog_title)).assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.cancel)).performClick()
        rule.onNodeWithTag("shot_split_device-200").assertIsDisplayed()
        val afterDialog = rule.onNodeWithTag("shot_split_device-200").getUnclippedBoundsInRoot()
        assertEquals(beforeDialog.top.value, afterDialog.top.value, 1f)
    }

    @Test fun boundedShortRtlAtDoubleTextKeepsRowsAboveActualControls() {
        rule.setContent { Screen(50, shortRtl = true) }
        val viewport = list.getUnclippedBoundsInRoot()
        assertTrue("Viewport=$viewport", viewport.bottom - viewport.top >= 48.dp)
        val controls = rule.onNodeWithTag("stopped_review_controls").getUnclippedBoundsInRoot()
        assertTrue("Viewport=$viewport controls=$controls", viewport.bottom <= controls.top + 1.dp)
        screenshot("short-rtl-double-text-initial")
        lastShotAboveControls(50)
        screenshot("short-rtl-double-text-final-row")
    }
}
