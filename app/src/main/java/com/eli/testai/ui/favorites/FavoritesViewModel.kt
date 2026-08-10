package com.eli.testai.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: TargetRepository
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = combine(
        repository.getTargetAnalyses(),
        repository.activeProfile
    ) { profiles: List<TargetAnalysisEntity>, activeProfile: TargetAnalysisEntity? ->
        FavoritesUiState.Success(
            profiles = profiles,
            activeProfileId = activeProfile?.id
        ) as FavoritesUiState
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState.Loading
    )

    fun selectProfile(profile: TargetAnalysisEntity) {
        viewModelScope.launch {
            repository.setActiveProfile(profile)
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            repository.deleteTargetAnalysis(id)
        }
    }

    /**
     * Saves or updates a target profile using encapsulated [ProfileInput].
     * Enforces non-empty and case-insensitive unique profile name validation.
     * Automatically sets new/edited profiles as active upon saving.
     */
    suspend fun saveProfile(input: ProfileInput): Result<Unit, ProfileSaveError> {
        val trimmedTitle = input.title.trim()
        if (trimmedTitle.isBlank()) {
            return Result.Error(ProfileSaveError.EmptyTitle)
        }

        val existingProfiles = repository.getTargetAnalyses().first()

        // Check case-insensitive uniqueness (exclude self if editing existing profile)
        val duplicateExists = existingProfiles.any { existing ->
            existing.id != input.id && existing.title.equals(trimmedTitle, ignoreCase = true)
        }

        if (duplicateExists) {
            return Result.Error(ProfileSaveError.DuplicateTitle)
        }

        val entity = TargetAnalysisEntity(
            id = input.id ?: UUID.randomUUID().toString(),
            title = trimmedTitle,
            distanceYards = input.distanceYards,
            caliberName = input.caliberName,
            unitSymbol = input.unitSymbol,
            turretIncrementName = input.turretIncrementName,
            rifleName = input.rifleName.ifBlank { trimmedTitle },
            bulletGrain = input.bulletGrain,
            velocityFps = input.velocityFps,
            groupCount = 0,
            totalShotCount = 0,
            extremeSpreadInches = 0f,
            extremeSpreadMOA = 0f,
            extremeSpreadMIL = 0f,
            timestampEpochMillis = System.currentTimeMillis(),
            gunTypeName = input.gunTypeName,
            riserHeightInches = input.riserHeightInches,
            zeroDistanceYards = input.zeroDistanceYards,
            ballisticCoefficient = input.ballisticCoefficient,
            notes = input.notes,
            imageUri = input.imageUri,
            isActive = true
        )

        val saveResult = repository.saveTargetAnalysis(entity)
        return when (saveResult) {
            is Result.Success -> {
                repository.setActiveProfile(entity)
                Result.Success(Unit)
            }
            is Result.Error -> Result.Error(ProfileSaveError.DatabaseError)
        }
    }
}
