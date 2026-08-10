package com.eli.testai.ui.favorites

import com.eli.testai.data.entity.TargetAnalysisEntity

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data class Success(
        val profiles: List<TargetAnalysisEntity>,
        val activeProfileId: String? = null
    ) : FavoritesUiState
    data class Error(val message: String) : FavoritesUiState
}
