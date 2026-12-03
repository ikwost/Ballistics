package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry
import com.eli.ballisticspec.core.ui.components.BallisticPhotoAttachmentHeader
import com.eli.ballisticspec.core.common.R
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticProfilePhotoHeaderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun profilePhotoHeader_noImage_displaysAddPicture() {
        var pickerRequested = false

        composeTestRule.setContent {
            BallisticPhotoAttachmentHeader(
                selectedImageUri = null,
                onRequestImagePicker = { pickerRequested = true },
                onRemoveImage = {}
            )
        }
        
        // Since it's null, we shouldn't see an image but a surface that's clickable.
        // We'll perform a click on the only clickable element, which is the surface.
        composeTestRule.onNode(androidx.compose.ui.test.hasClickAction()).performClick()
        
        assertTrue(pickerRequested)
    }

    @Test
    fun profilePhotoHeader_withImage_displaysImageAndEditButton() {
        var pickerRequested = false

        composeTestRule.setContent {
            BallisticPhotoAttachmentHeader(
                selectedImageUri = "https://example.com/image.jpg",
                onRequestImagePicker = { pickerRequested = true },
                onRemoveImage = {}
            )
        }

        // The edit button surface is clickable.
        val changeLabel = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.btn_change)
        composeTestRule.onNodeWithContentDescription(changeLabel).performClick()
        
        assertTrue(pickerRequested)
    }
}
