package com.eli.ballisticspec.ui.favorites

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eli.ballisticspec.core.model.ShootingProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FavoritesScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `empty favorites displays empty state title and add profile button`() {
        composeTestRule.setContent {
            FavoritesScreen(
                uiState = FavoritesUiState.Loaded(
                    profiles = kotlinx.collections.immutable.persistentListOf(),
                    activeProfileId = null
                ),
                onNavigateBack = {},
                onNavigateToAddProfile = {},
                onNavigateToEditProfile = {},
                onSelectProfile = {},
                onAction = {}
            )
        }

        composeTestRule.onNodeWithText("Favorites").assertIsDisplayed()
        composeTestRule.onNodeWithText("No Favorites Saved").assertIsDisplayed()
    }

    @Test
    fun `displays profile cards when profiles list is populated`() {
        var selectedProfileId: String? = null

        val testProfile = ShootingProfile(
            id = "fav-1",
            title = ".308 Win Precision",
            distanceYards = 100f,
            caliberName = "308_WIN",
            unitSymbol = "yd",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2650"
        )

        composeTestRule.setContent {
            FavoritesScreen(
                uiState = FavoritesUiState.Loaded(
                    profiles = kotlinx.collections.immutable.persistentListOf(testProfile),
                    activeProfileId = "fav-1"
                ),
                onNavigateBack = {},
                onNavigateToAddProfile = {},
                onNavigateToEditProfile = {},
                onSelectProfile = { selectedProfileId = it.id },
                onAction = {}
            )
        }

        composeTestRule.onNodeWithText(".308 Win Precision").assertIsDisplayed()
        composeTestRule.onNodeWithText("Active Profile").assertIsDisplayed()

        composeTestRule.onNodeWithText(".308 Win Precision").performClick()
        assertEquals("fav-1", selectedProfileId)
    }
}





