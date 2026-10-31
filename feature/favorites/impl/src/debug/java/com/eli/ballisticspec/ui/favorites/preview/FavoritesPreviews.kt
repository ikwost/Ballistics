package com.eli.ballisticspec.ui.favorites.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.ui.favorites.FavoritesScreen
import com.eli.ballisticspec.ui.favorites.FavoritesUiState
import kotlinx.collections.immutable.persistentListOf

internal object FavoritesPreviewFixtures {
    val profile = ShootingProfile(
        id = "preview-profile-1", title = "Precision rifle", distanceYards = 100f,
        caliberName = ".308 Winchester", unitSymbol = "in",
        turretIncrementName = TurretIncrement.MOA_QUARTER.name,
        rifleName = "Preview rifle", bulletGrain = "175", velocityFps = "2600",
        imageUri = null, timestampEpochMillis = 1704067200000L
    )
    val empty = FavoritesUiState.Loaded()
    val populated = FavoritesUiState.Loaded(
        profiles = persistentListOf(profile), activeProfileId = profile.id, appliedProfile = profile
    )
}

@Composable
private fun FavoritesPreview(state: FavoritesUiState, dark: Boolean = false) {
    BallisticPreviewEnvironment(darkTheme = dark) {
        FavoritesScreen(
            uiState = state, onNavigateBack = {}, onNavigateToAddProfile = {},
            onNavigateToEditProfile = {}, onSelectProfile = {}, onAction = {}
        )
    }
}

@Preview(name = "Favorites - empty", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesEmptyPreview() = FavoritesPreview(FavoritesPreviewFixtures.empty)

@Preview(name = "Favorites - active dark", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesPopulatedPreview() = FavoritesPreview(FavoritesPreviewFixtures.populated, dark = true)

@Preview(name = "Favorites - refresh", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesRefreshingPreview() = FavoritesPreview(FavoritesPreviewFixtures.populated.copy(isRefreshing = true))

@Preview(name = "Favorites - delete retry", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesDeleteRetryPreview() = FavoritesPreview(
    FavoritesPreviewFixtures.populated.copy(deleteRetryProfileId = FavoritesPreviewFixtures.profile.id)
)
