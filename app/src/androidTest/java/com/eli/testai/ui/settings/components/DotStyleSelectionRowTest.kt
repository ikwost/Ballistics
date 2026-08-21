package com.eli.testai.ui.settings.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.model.CalibrationDotStyle
import com.eli.testai.core.ui.mapper.displayName
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DotStyleSelectionRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dotStyleSelectionRow_displaysTitleAndOptions() {
        val options = CalibrationDotStyle.entries
        if (options.isEmpty()) return
        
        composeTestRule.setContent {
            DotStyleSelectionRow(
                title = "Select Style",
                options = options,
                selectedOption = options.first(),
                onOptionSelected = {}
            )
        }

        composeTestRule.onNodeWithText("Select Style").assertExists()
        composeTestRule.onNodeWithText(options.first().displayName).assertExists()
    }

    @Test
    fun dotStyleSelectionRow_optionClick_triggersCallback() {
        val options = CalibrationDotStyle.entries
        if (options.size < 2) return
        
        var selectedStyle: CalibrationDotStyle? = null
        composeTestRule.setContent {
            DotStyleSelectionRow(
                title = "Select Style",
                options = options,
                selectedOption = options.first(),
                onOptionSelected = { selectedStyle = it }
            )
        }

        composeTestRule.onNodeWithText(options[1].displayName).performClick()
        assert(selectedStyle == options[1])
    }
}
