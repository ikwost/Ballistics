package com.eli.testai.domain.usecase

import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.UserSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/**
 * Encapsulated domain model combining user settings, active shooting profile,
 * and profile availability for the Target Analysis workflow.
 */
data class TargetAnalysisDomainData(
    val activeProfile: ShootingProfile? = null,
    val userSettings: UserSettings = UserSettings(),
    val hasSavedProfiles: Boolean = false
)

/**
 * Composite UseCase combining multiple domain streams into a single cohesive domain flow.
 * Combines [ObserveActiveProfileUseCase], [ObserveUserSettingsUseCase], and [GetShootingProfilesUseCase].
 */
class ObserveTargetAnalysisDomainDataUseCase(
    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase,
    private val observeUserSettingsUseCase: ObserveUserSettingsUseCase,
    private val getShootingProfilesUseCase: GetShootingProfilesUseCase,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    operator fun invoke(): Flow<TargetAnalysisDomainData> {
        return combine(
            observeActiveProfileUseCase(),
            observeUserSettingsUseCase(),
            getShootingProfilesUseCase()
        ) { activeProfile, settings, profiles ->
            TargetAnalysisDomainData(
                activeProfile = activeProfile,
                userSettings = settings,
                hasSavedProfiles = profiles.isNotEmpty()
            )
        }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
    }
}
