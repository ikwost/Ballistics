package com.eli.ballisticspec.ui.shottimer

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerSetupBar
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-w2400dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShotTimerSetupOverflowTest {
    @get:Rule val rule = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun mount(width: Int, direction: LayoutDirection, onPar: () -> Unit = {}) {
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.requiredWidth(width.dp)) {
                        ShotTimerSetupBar(
                            operatingMode = TimerOperatingMode.LIVE_FIRE,
                            delayMode = StartDelayMode.FIXED_2S,
                            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                            sensitivityThreshold = 0.15f,
                            echoLockoutMs = 100,
                            parTimeMillis = 1500L,
                            onOpenDrillDialog = {}, onOpenModeDialog = {},
                            onOpenDelayDialog = {}, onOpenEnvDialog = {},
                            onOpenSensitivityDialog = {}, onOpenLockoutDialog = {},
                            onOpenParTimeDialog = onPar
                        )
                    }
                }
            }
        }
    }

    private fun assertNarrowOverflow(direction: LayoutDirection) {
        var parClicks = 0
        mount(320, direction) { parClicks++ }
        rule.onNodeWithTag("shot_timer_setup_overflow").assertIsDisplayed()
        rule.onNodeWithText(context.getString(R.string.shot_timer_chip_par), substring = true)
            .performScrollTo().assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(1, parClicks) }
        rule.onNodeWithText(context.getString(R.string.shot_timer_chip_drill), substring = true)
            .performScrollTo().assertIsDisplayed()
    }

    @Test fun narrowLtrShowsOverflowAndLastChipRemainsActionable() =
        assertNarrowOverflow(LayoutDirection.Ltr)

    @Test fun narrowRtlShowsOverflowAndLastChipRemainsActionable() =
        assertNarrowOverflow(LayoutDirection.Rtl)

    @Test fun wideSetupDoesNotAdvertiseOverflow() {
        mount(2400, LayoutDirection.Ltr)
        rule.onNodeWithTag("shot_timer_setup_overflow").assertDoesNotExist()
        rule.onNodeWithText(context.getString(R.string.shot_timer_chip_drill), substring = true).assertExists()
        rule.onNodeWithText(context.getString(R.string.shot_timer_chip_par), substring = true).assertExists()
    }
}
