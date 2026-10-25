package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MultiGroupTabBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun multiGroupTabBar_renders_group_chips_and_add_button() {
        val groups = listOf(
            ShotGroup(id = "1", name = "A", colorHex = 0xFFFF0000, aimPoint = null, impacts = persistentListOf(BulletImpact("i1", PointF(0f, 0f)))),
            ShotGroup(id = "2", name = "B", colorHex = 0xFF00FF00, aimPoint = null, impacts = persistentListOf())
        )

        composeTestRule.setContent {
            BallisticSpecTheme {
                MultiGroupTabBar(
                    groups = groups,
                    activeGroupIndex = 0,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Group A (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Group B").assertIsDisplayed()
        composeTestRule.onNodeWithText("+ Add Group").assertIsDisplayed()
    }

    @Test
    fun multiGroupTabBar_click_group_chip_emits_SelectGroup_action() {
        val groups = listOf(
            ShotGroup(id = "1", name = "A", colorHex = 0xFFFF0000, aimPoint = null, impacts = persistentListOf()),
            ShotGroup(id = "2", name = "B", colorHex = 0xFF00FF00, aimPoint = null, impacts = persistentListOf())
        )
        var actionEmitted: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            BallisticSpecTheme {
                MultiGroupTabBar(
                    groups = groups,
                    activeGroupIndex = 0,
                    onAction = { actionEmitted = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Group B").performClick()
        assertEquals(TargetAnalysisUiAction.SelectGroup(1), actionEmitted)
    }

    @Test
    fun multiGroupTabBar_click_AddGroup_emits_AddGroup_action() {
        val groups = listOf(
            ShotGroup(id = "1", name = "A", colorHex = 0xFFFF0000, aimPoint = null, impacts = persistentListOf())
        )
        var actionEmitted: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            BallisticSpecTheme {
                MultiGroupTabBar(
                    groups = groups,
                    activeGroupIndex = 0,
                    onAction = { actionEmitted = it }
                )
            }
        }

        composeTestRule.onNodeWithText("+ Add Group").performClick()
        assertEquals(TargetAnalysisUiAction.AddGroup, actionEmitted)
    }
}



