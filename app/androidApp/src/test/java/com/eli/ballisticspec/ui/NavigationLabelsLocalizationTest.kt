package com.eli.ballisticspec.ui

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.ui.ballistics.components.BallisticTableHeader
import com.eli.ballisticspec.ui.components.navigation.AppNavigationDrawer
import com.eli.ballisticspec.ui.navigation.AppDestinations
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationLabelsLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    @Test fun actualDrawerTranslatedDestinationFooterAndCallback() {
        val routes = mutableListOf<Any>()
        rule.setContent { MaterialTheme {
            val drawer = remember { DrawerState(DrawerValue.Open) }
            AppNavigationDrawer(drawer, AppDestinations.TargetAnalysis,
                onNavigateToRoute = routes::add, onTakeCameraPhoto = {}, onPickGalleryPhoto = {},
                onLaunchMlKitScanner = {}, onClearTargetImage = {}, onResetCalibration = {}) {}
        } }
        val label = context.getString(R.string.menu_sniper_mode)
        rule.onNodeWithText(label).assertExists().performClick()
        rule.runOnIdle { assertEquals(listOf(AppDestinations.SniperMode), routes) }
    }
    @Test fun actualDrawerFooterKeepsVersionAndBrand() {
        rule.setContent { MaterialTheme {
            AppNavigationDrawer(remember { DrawerState(DrawerValue.Open) }, AppDestinations.BallisticTable,
                onNavigateToRoute = {}, onTakeCameraPhoto = {}, onPickGalleryPhoto = {},
                onLaunchMlKitScanner = {}, onClearTargetImage = {}, onResetCalibration = {}) {}
        } }
        rule.onNodeWithText(context.getString(R.string.drawer_footer_format, "1.0.0")).assertExists()
    }
    @Test @Config(sdk = [34], qualifiers = "he-w400dp-h1400dp")
    fun actualHeaderTranslatedAccessibilityKeepsAllCallbacks() {
        var sniper = 0; var back = 0; var share = 0
        rule.setContent { MaterialTheme { BallisticTableHeader({ back++ }, { share++ },
            onNavigateToSniperMode = { sniper++ }) } }
        rule.onNodeWithContentDescription(context.getString(R.string.menu_sniper_mode)).performClick()
        rule.onNodeWithContentDescription(context.getString(R.string.share_table)).performClick()
        rule.runOnIdle { assertEquals(1, sniper); assertEquals(1, share); assertEquals(0, back) }
    }
}
