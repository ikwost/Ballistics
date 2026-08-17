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
class EndToEndUserFlowTest {

    @Test
    fun `deep link navigation resolves destination routes correctly`() {
        // Deep link to Ballistic Table
        val ballisticIntent = Intent(Intent.ACTION_VIEW, Uri.parse("testai://ballistics"))
        assertEquals(AppDestinations.BALLISTIC_TABLE, AppDestinations.fromIntent(ballisticIntent))

        // Default intent falls back to TARGET_ANALYSIS
        val defaultIntent = Intent()
        assertEquals(AppDestinations.TARGET_ANALYSIS, AppDestinations.fromIntent(defaultIntent))
    }
}

