package com.eli.testai.core.designsystem.ui.navigation

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppScreenNavigationTest {

    @Test
    fun `fromIntent with null intent returns TARGET_ANALYSIS route`() {
        val route = AppDestinations.fromIntent(null)
        assertEquals(AppDestinations.TARGET_ANALYSIS, route)
    }

    @Test
    fun `fromIntent with empty intent returns TARGET_ANALYSIS route`() {
        val intent = Intent()
        val route = AppDestinations.fromIntent(intent)
        assertEquals(AppDestinations.TARGET_ANALYSIS, route)
    }

    @Test
    fun `fromIntent with ballistics deep link returns BALLISTIC_TABLE route`() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("testai://ballistics"))
        val route = AppDestinations.fromIntent(intent)
        assertEquals(AppDestinations.BALLISTIC_TABLE, route)
    }

    @Test
    fun `fromIntent with unknown deep link defaults to TARGET_ANALYSIS route`() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("testai://home"))
        val route = AppDestinations.fromIntent(intent)
        assertEquals(AppDestinations.TARGET_ANALYSIS, route)
    }
}

