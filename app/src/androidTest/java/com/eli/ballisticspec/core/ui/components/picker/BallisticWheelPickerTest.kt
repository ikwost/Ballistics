package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BallisticWheelPickerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun ballisticWheelPicker_displaysItems() {
        val items = persistentListOf("100 m", "200 m", "300 m")
        composeTestRule.setContent {
            BallisticWheelPicker(
                items = items,
                initialSelectedIndex = 0
            )
        }

        composeTestRule.onAllNodesWithText("100 m").onFirst().assertExists()
        composeTestRule.onAllNodesWithText("200 m").onFirst().assertExists()
        composeTestRule.onAllNodesWithText("300 m").onFirst().assertExists()
    }

    @Test
    fun ballisticWheelPicker_clickingItem_triggersCallback() {
        val items = persistentListOf("100 m", "200 m", "300 m")
        var clickedIndex = -1
        composeTestRule.setContent {
            BallisticWheelPicker(
                items = items,
                initialSelectedIndex = 0,
                onItemClick = { clickedIndex = it }
            )
        }

        composeTestRule.onAllNodesWithText("200 m").onFirst().performClick()
        assert(clickedIndex == 1)
    }
}



