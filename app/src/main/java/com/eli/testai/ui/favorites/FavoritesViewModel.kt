package com.eli.testai.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getFavoritesUseCase: GetFavoritesUseCase,
    private val saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase,
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase,
    private val deleteFavoriteProfileUseCase: DeleteFavoriteProfileUseCase
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = combine<List<ShootingProfile>, ShootingProfile?, FavoritesUiState>(
        getFavoritesUseCase.getProfiles(),
        getFavoritesUseCase.activeProfile
    ) { profiles, activeProfile ->
        FavoritesUiState.Success(
            profiles = profiles,
            activeProfileId = activeProfile?.id
        )
    }
    .onStart { emit(FavoritesUiState.Loading) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState.Loading
    )

    fun selectProfile(profile: ShootingProfile) {
        viewModelScope.launch {
            selectActiveProfileUseCase(profile)
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            deleteFavoriteProfileUseCase(id)
        }
    }

    suspend fun saveProfile(input: ProfileInput): Result<Unit, ProfileSaveError> {
        return saveFavoriteProfileUseCase(input)
    }
}
