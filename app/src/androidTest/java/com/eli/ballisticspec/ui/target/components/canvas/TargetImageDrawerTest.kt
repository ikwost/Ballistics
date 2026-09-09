package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetImageDrawerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun targetImageDrawer_rendersWithoutCrashing() {
        // Create a dummy image bitmap for testing
        val dummyBitmap = ImageBitmap(100, 100)

        composeTestRule.setContent {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawTargetImage(targetBitmap = dummyBitmap)
            }
        }

        // Wait for idle to verify no crash occurs during layout/draw phase
        composeTestRule.waitForIdle()
    }
}
