package com.eli.testai.core.ui.components.picker

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BallisticWheelPickerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun ballisticWheelPicker_displaysItems() {
        val items = listOf("100 m", "200 m", "300 m")
        composeTestRule.setContent {
            BallisticWheelPicker(
                items = items,
                initialSelectedIndex = 0
            )
        }

        composeTestRule.onNodeWithText("100 m").assertExists()
        composeTestRule.onNodeWithText("200 m").assertExists()
        composeTestRule.onNodeWithText("300 m").assertExists()
    }

    @Test
    fun ballisticWheelPicker_clickingItem_triggersCallback() {
        val items = listOf("100 m", "200 m", "300 m")
        var clickedIndex = -1
        composeTestRule.setContent {
            BallisticWheelPicker(
                items = items,
                initialSelectedIndex = 0,
                onItemClick = { clickedIndex = it }
            )
        }

        composeTestRule.onNodeWithText("200 m").performClick()
        assert(clickedIndex == 1)
    }
}
