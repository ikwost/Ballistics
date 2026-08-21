package com.eli.testai.ui.settings.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.model.AppLanguage
import com.eli.testai.core.ui.mapper.nativeName
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguagePickerBottomSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun languagePicker_displaysLanguagesAndHandlesClick() {
        var selectedLanguage: AppLanguage? = null
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = { selectedLanguage = it },
                onDismiss = {}
            )
        }

        val firstLang = AppLanguage.entries.first()
        composeTestRule.onNodeWithText(firstLang.nativeName).assertExists()
        composeTestRule.onNodeWithText(firstLang.nativeName).performClick()
        assert(selectedLanguage == firstLang)
    }
}
