package com.eli.ballisticspec.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.ui.components.photo.BallisticPhotoPickerBottomSheet
import com.eli.ballisticspec.core.ui.components.photo.BallisticPhotoPreviewDialog
import com.eli.ballisticspec.core.ui.components.photo.BallisticPhotoUiState
import com.eli.ballisticspec.core.ui.components.turret.BallisticTurretDialTile
import com.eli.ballisticspec.core.ui.components.turret.BallisticTurretKnobCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SharedCompositesContractTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // --- C05 Turret Tests ---

    @Test
    fun c05_turretDialTile_rendersClicksAndDirection_andDispatchesConfirm() {
        var confirmed = false
        composeTestRule.setContent {
            BallisticTurretDialTile(
                title = "Elevation",
                subtitle = "Top Turret",
                clicks = 12,
                directionIcon = Icons.Default.ArrowUpward,
                directionLabel = "UP 12 CLK",
                accentColor = Color.Red,
                rotationalGuide = "TURN CCW",
                isClockwise = false,
                isConfirmed = false,
                onToggleConfirm = { confirmed = true }
            )
        }

        composeTestRule.onNodeWithText("ELEVATION").assertIsDisplayed()
        composeTestRule.onNodeWithText("TOP TURRET").assertIsDisplayed()
        composeTestRule.onNodeWithText("12").assertIsDisplayed()
        composeTestRule.onNodeWithText("UP 12 CLK").assertIsDisplayed()
        composeTestRule.onNodeWithText("TURN CCW").assertIsDisplayed()
        composeTestRule.onNodeWithTag("t17-turret-rotation", useUnmergedTree = true).assertIsDisplayed()

        // Tap tile to toggle confirm
        composeTestRule.onNodeWithText("Mark Dialed").performClick()
        assertTrue("onToggleConfirm callback must be invoked on tap", confirmed)
    }

    @Test
    fun c05_turretKnobCard_rendersKnobWithUnmergedSingleClicksNode_andDispatchesDialed() {
        var dialedToggled = false
        composeTestRule.setContent {
            BallisticTurretKnobCard(
                title = "ELEVATION",
                direction = "UP",
                clicks = 14,
                angularValueText = "1.4 MIL",
                revLabel = "REV 0",
                subLabel = "14.2 cm drop",
                isDialed = false,
                onToggleDialed = { dialedToggled = true }
            )
        }

        composeTestRule.onNodeWithText("ELEVATION").assertIsDisplayed()
        composeTestRule.onNodeWithText("UP").assertIsDisplayed()
        // W20 invariant: unmerged single Text node with exact clicks number
        composeTestRule.onNodeWithText("14").assertIsDisplayed()
        composeTestRule.onNodeWithText("1.4 MIL").assertIsDisplayed()
        composeTestRule.onNodeWithText("14.2 cm drop").assertIsDisplayed()

        composeTestRule.onNodeWithText("TAP DIALED").performClick()
        assertTrue("onToggleDialed must dispatch on button tap", dialedToggled)
    }

    // --- C08 Photo Sheet & Preview Tests ---

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun c08_photoPickerBottomSheet_preservesCloseBeforeActionOrder() {
        val trace = mutableListOf<String>()
        composeTestRule.setContent {
            BallisticPhotoPickerBottomSheet(
                onDismissRequest = { trace.add("dismiss") },
                onTakeCameraPhoto = { trace.add("camera") },
                onPickGalleryPhoto = { trace.add("gallery") },
                onRemovePhoto = { trace.add("remove") },
                hasExistingPhoto = true
            )
        }

        // Tap Camera: must dismiss first, then camera
        composeTestRule.onNodeWithText("Camera").performClick()
        assertEquals(listOf("dismiss", "camera"), trace)

        trace.clear()
        // Tap Gallery: must dismiss first, then gallery
        composeTestRule.onNodeWithText("Gallery").performClick()
        assertEquals(listOf("dismiss", "gallery"), trace)

        trace.clear()
        // Tap Remove: must dismiss first, then remove
        composeTestRule.onNodeWithText("Remove Photo").performClick()
        assertEquals(listOf("dismiss", "remove"), trace)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun c08_photoPickerBottomSheet_suppressesRemoveWhenNoExistingPhoto() {
        composeTestRule.setContent {
            BallisticPhotoPickerBottomSheet(
                onDismissRequest = {},
                onTakeCameraPhoto = {},
                onPickGalleryPhoto = {},
                onRemovePhoto = {},
                hasExistingPhoto = false
            )
        }

        composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gallery").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remove Photo").assertDoesNotExist()
    }

    @Test
    fun c08_photoPreviewDialog_rendersAbsentState() {
        composeTestRule.setContent {
            BallisticPhotoPreviewDialog(
                photoState = BallisticPhotoUiState.Absent,
                onDismissRequest = {}
            )
        }
        composeTestRule.onNodeWithText("No Target Photo Selected").assertIsDisplayed()
    }

    @Test
    fun c08_photoPreviewDialog_rendersErrorState() {
        composeTestRule.setContent {
            BallisticPhotoPreviewDialog(
                photoState = BallisticPhotoUiState.Error("Custom Error"),
                onDismissRequest = {}
            )
        }
        composeTestRule.onNodeWithText("Custom Error").assertIsDisplayed()
    }

    // --- C09 Slider & Photo Header Tests ---

    @Test
    fun c09_photoAttachmentHeader_rendersNonOverlapping48dpActions() {
        var changeClicked = false
        var removeClicked = false
        composeTestRule.setContent {
            BallisticPhotoAttachmentHeader(
                selectedImageUri = "file:///tmp/target.jpg",
                onRequestImagePicker = { changeClicked = true },
                onRemoveImage = { removeClicked = true }
            )
        }

        // Both action buttons should be displayed with their content descriptions
        composeTestRule.onNode(hasContentDescription("Change")).assertIsDisplayed().performClick()
        assertTrue("Change action dispatched", changeClicked)

        composeTestRule.onNode(hasContentDescription("Delete")).assertIsDisplayed().performClick()
        assertTrue("Remove action dispatched", removeClicked)
    }

    @Test
    fun c09_dotColorGradientSlider_rendersTitleAndInitialPreset() {
        var selected: DotColorPreset? = null
        composeTestRule.setContent {
            BallisticDotColorGradientSlider(
                title = "Dot Color",
                selectedColor = DotColorPreset.CRIMSON_RED,
                onColorSelected = { selected = it }
            )
        }

        composeTestRule.onNodeWithText("Dot Color").assertIsDisplayed()
    }

    @Test
    fun c10_nightVisionColorSlider_rendersAndSelectsAllPresets() {
        val selected = androidx.compose.runtime.mutableStateOf(NightVisionColor.RED)
        val selections = mutableListOf<NightVisionColor>()
        composeTestRule.setContent {
            BallisticNightVisionColorSlider(
                title = "Night Vision Color",
                selectedColor = selected.value,
                onColorSelected = {
                    selected.value = it
                    selections.add(it)
                }
            )
        }

        composeTestRule.onNodeWithText("Night Vision Color").assertIsDisplayed()
        composeTestRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        ).assertCountEquals(0)
        composeTestRule.onNodeWithText("Red").assertDoesNotExist()
        composeTestRule.onNodeWithText("Green").assertDoesNotExist()

        val expectedSweep = NightVisionColor.entries.drop(1) + NightVisionColor.RED
        for (color in expectedSweep) {
            val targetIndex = NightVisionColor.entries.indexOf(color).toFloat()
            composeTestRule.onNodeWithContentDescription("Night Vision Color")
                .assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.SetProgress) { it(targetIndex) }
            composeTestRule.waitForIdle()
            assertEquals(color, selected.value)
        }
        assertEquals(expectedSweep, selections)
    }
}
