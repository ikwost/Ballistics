package com.eli.ballisticspec.ui.settings.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.ui.mapper.flagEmoji
import com.eli.ballisticspec.core.ui.mapper.nativeName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsAppearanceCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun settingsAppearanceCard_displaysAndHandlesInteractions() {
        var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        var selectedNvColor by mutableStateOf(NightVisionColor.RED)
        var languagePickerOpened = false

        composeTestRule.setContent {
            SettingsAppearanceCard(
                themeMode = themeMode,
                nightVisionColor = selectedNvColor,
                language = AppLanguage.SYSTEM,
                onSelectThemeMode = { themeMode = it },
                onSelectNightVisionColor = { selectedNvColor = it },
                onOpenLanguagePicker = { languagePickerOpened = true }
            )
        }

        composeTestRule.onNodeWithText("Night Vision").assertExists()
        composeTestRule.onNodeWithText("Night Vision Color").assertDoesNotExist()
        composeTestRule.onNodeWithText("Night Vision").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.NIGHT_VISION, themeMode)

        composeTestRule.onNodeWithText("Night Vision Color").assertIsDisplayed()
        composeTestRule.onNodeWithText("Green").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Night Vision Color")
            .performSemanticsAction(SemanticsActions.SetProgress) {
                it(NightVisionColor.entries.indexOf(NightVisionColor.GREEN).toFloat())
            }
        composeTestRule.waitForIdle()
        assertEquals(NightVisionColor.GREEN, selectedNvColor)

        val buttonText = "${AppLanguage.SYSTEM.flagEmoji} ${AppLanguage.SYSTEM.nativeName}"
        composeTestRule.onNodeWithText(buttonText).assertExists()
        composeTestRule.onNodeWithText(buttonText).performClick()

        assertTrue(languagePickerOpened)
    }
}
