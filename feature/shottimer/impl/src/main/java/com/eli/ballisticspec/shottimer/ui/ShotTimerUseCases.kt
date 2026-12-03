package com.eli.ballisticspec.shottimer.ui

import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Aggregates all Use Cases required by Shot Timer feature ViewModels.
 */
@SingleIn(AppScope::class)
@Inject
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
    val formatShotTimerReport: com.eli.ballisticspec.domain.usecase.FormatShotTimerReportUseCase = com.eli.ballisticspec.domain.usecase.FormatShotTimerReportUseCase()
)
