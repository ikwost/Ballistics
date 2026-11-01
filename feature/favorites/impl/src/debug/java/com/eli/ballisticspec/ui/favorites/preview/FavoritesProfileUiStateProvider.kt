package com.eli.ballisticspec.ui.favorites.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState

class FavoritesProfileUiStateProvider : PreviewParameterProvider<AddEditProfileUiState> {
    override val values: Sequence<AddEditProfileUiState> = sequenceOf(
        // S1: Clean Populated Form
        ProfileFormPreviewFixtures.complete,
        // S2: Blank Initial Form (Empty Inputs)
        ProfileFormPreviewFixtures.blank,
        // S3: Validation Errors Highlighted
        ProfileFormPreviewFixtures.validation,
        // S4: Unsaved Changes Dirty State with Discard Dialog
        ProfileFormPreviewFixtures.discard,
        // S5: Complex Precision Zeroing
        ProfileFormPreviewFixtures.precision
    )
}
