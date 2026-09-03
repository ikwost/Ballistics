package com.eli.testai.shottimer.ui

import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import com.eli.testai.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.testai.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.testai.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.testai.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase

/**
 * Aggregates all Use Cases required by Shot Timer feature ViewModels.
 */
data class ShotTimerUseCases(
    val saveSession: SaveShotTimerSessionUseCase,
    val saveDraft: SaveShotTimerDraftUseCase,
    val clearDraft: ClearShotTimerDraftUseCase,
    val observeLatestDraft: ObserveLatestShotTimerDraftUseCase,
    val calculateShotSplits: CalculateShotSplitsUseCase,
    val selectActiveProfile: SelectActiveProfileUseCase,
    val getShootingProfiles: GetShootingProfilesUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val observeSessions: ObserveShotTimerSessionsUseCase,
    val deleteSession: DeleteShotTimerSessionUseCase,
    val formatShotTimerReport: com.eli.testai.domain.usecase.FormatShotTimerReportUseCase = com.eli.testai.domain.usecase.FormatShotTimerReportUseCase()
)
