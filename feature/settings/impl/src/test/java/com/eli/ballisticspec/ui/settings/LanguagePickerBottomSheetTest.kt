package com.eli.ballisticspec.ui.settings

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.ui.mapper.nativeName
import com.eli.ballisticspec.ui.settings.components.LanguagePickerBottomSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LanguagePickerBottomSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `language picker displays search field and all languages by default`() {
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = {},
                onDismiss = {}
            )
        }

        // Search field exists
        composeTestRule.onNodeWithTag("language_search_field").assertExists()

        // Languages displayed
        composeTestRule.onNodeWithText(AppLanguage.ENGLISH.nativeName).assertExists()
        composeTestRule.onNodeWithText(AppLanguage.SPANISH.nativeName).assertExists()
    }

    @Test
    fun `search by country in English filters languages`() {
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = {},
                onDismiss = {}
            )
        }

        // Type "Spain"
        composeTestRule.onNodeWithTag("language_search_field").performTextInput("Spain")

        // EspaÃ±ol should be shown, Deutsch should not exist
        composeTestRule.onNodeWithText(AppLanguage.SPANISH.nativeName).assertExists()
        composeTestRule.onNodeWithText(AppLanguage.GERMAN.nativeName).assertDoesNotExist()
    }

    @Test
    fun `search by country code letters filters languages`() {
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = {},
                onDismiss = {}
            )
        }

        // Type "DE" for Germany / German
        composeTestRule.onNodeWithTag("language_search_field").performTextInput("DE")

        composeTestRule.onNode(hasText(AppLanguage.GERMAN.nativeName) and !hasSetTextAction()).assertExists()
        composeTestRule.onNodeWithText(AppLanguage.JAPANESE.nativeName).assertDoesNotExist()
    }

    @Test
    fun `search by native language name filters languages`() {
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = {},
                onDismiss = {}
            )
        }

        // Type "Ð£ÐºÑ€Ð°Ñ—Ð½ÑÑŒÐºÐ°"
        composeTestRule.onNodeWithTag("language_search_field").performTextInput("Ð£ÐºÑ€Ð°Ñ—Ð½ÑÑŒÐºÐ°")

        composeTestRule.onNode(hasText(AppLanguage.UKRAINIAN.nativeName) and !hasSetTextAction()).assertExists()
        composeTestRule.onNodeWithText(AppLanguage.FRENCH.nativeName).assertDoesNotExist()
    }

    @Test
    fun `search with no matching results displays empty message`() {
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = {},
                onDismiss = {}
            )
        }

        composeTestRule.onNodeWithTag("language_search_field").performTextInput("xyz987nothing")

        composeTestRule.onNodeWithText("No matching languages found").assertExists()
    }

    @Test
    fun `selecting language invokes onSelectLanguage callback`() {
        var selected: AppLanguage? = null

        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = { selected = it },
                onDismiss = {}
            )
        }

        composeTestRule.onNodeWithTag("language_search_field").performTextInput("Japan")
        composeTestRule.onNodeWithText(AppLanguage.JAPANESE.nativeName).performClick()

        assertEquals(AppLanguage.JAPANESE, selected)
    }

    @Test
    fun `clearing search restores full language list`() {
        composeTestRule.setContent {
            LanguagePickerBottomSheet(
                currentLanguage = AppLanguage.SYSTEM,
                onSelectLanguage = {},
                onDismiss = {}
            )
        }

        composeTestRule.onNodeWithTag("language_search_field").performTextInput("Israel")
        composeTestRule.onNodeWithText(AppLanguage.HEBREW.nativeName).assertExists()
        composeTestRule.onNodeWithText(AppLanguage.ENGLISH.nativeName).assertDoesNotExist()

        composeTestRule.onNodeWithTag("language_search_field").performTextReplacement("")
        composeTestRule.onNode(hasText(AppLanguage.ENGLISH.nativeName) and !hasSetTextAction()).assertExists()
        composeTestRule.onNode(hasText(AppLanguage.SPANISH.nativeName) and !hasSetTextAction()).assertExists()
    }
}
