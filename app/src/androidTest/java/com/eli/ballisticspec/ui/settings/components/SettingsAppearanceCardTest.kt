package com.eli.ballisticspec.ui.settings.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.ui.mapper.flagEmoji
import com.eli.ballisticspec.core.ui.mapper.nativeName
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsAppearanceCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun settingsAppearanceCard_displaysAndHandlesInteractions() {
        var selectedTheme: ThemeMode? = null
        var languagePickerOpened = false

        composeTestRule.setContent {
            SettingsAppearanceCard(
                themeMode = ThemeMode.SYSTEM,
                language = AppLanguage.SYSTEM,
                onSelectThemeMode = { selectedTheme = it },
                onOpenLanguagePicker = { languagePickerOpened = true }
            )
        }
        
        val buttonText = "${AppLanguage.SYSTEM.flagEmoji} ${AppLanguage.SYSTEM.nativeName}"
        composeTestRule.onNodeWithText(buttonText).assertExists()
        composeTestRule.onNodeWithText(buttonText).performClick()
        
        assert(languagePickerOpened)
    }
}
