package com.eli.ballisticspec.ui.favorites.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.ui.favorites.FavoritesScreen
import com.eli.ballisticspec.ui.favorites.FavoritesUiState
import kotlinx.collections.immutable.persistentListOf

@Composable
private fun FavoritesStatePreview(state: FavoritesUiState, dark: Boolean = false) {
    BallisticPreviewEnvironment(darkTheme = dark) {
        FavoritesScreen(state, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Favorites - loading", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesLoadingPreview() = FavoritesStatePreview(FavoritesUiState.Loading)

@Preview(name = "Favorites - error", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesErrorPreview() = FavoritesStatePreview(FavoritesUiState.Error(stringResource(R.string.err_failed_load_profiles)))

@Preview(name = "Favorites - populated inactive", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun FavoritesInactivePreview() = FavoritesStatePreview(
    FavoritesPreviewFixtures.populated.copy(activeProfileId = null, appliedProfile = null)
)

@Preview(name = "Favorites - German large text", widthDp = 360, heightDp = 800, locale = "de", fontScale = 1.3f)
@Composable
private fun FavoritesGermanPreview() = FavoritesStatePreview(
    FavoritesPreviewFixtures.populated.copy(profiles = persistentListOf(FavoritesPreviewFixtures.profile.copy(
        title = "Präzisionsgewehr für Langstreckenwettkämpfe – Trainingslaborierung", rifleName = "Repetierbüchse mit verstellbarer Schaftkappe"
    )))
)

@Preview(name = "Favorites - Arabic dark", widthDp = 360, heightDp = 800, locale = "ar")
@Composable
private fun FavoritesArabicPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FavoritesStatePreview(FavoritesPreviewFixtures.populated, dark = true)
    }
}
