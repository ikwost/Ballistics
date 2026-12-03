package com.eli.ballisticspec

import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Aggregates all Use Cases required by [MainActivityViewModel].
 */
@SingleIn(AppScope::class)
@Inject
data class MainActivityUseCases(
    val observeUserSettings: ObserveUserSettingsUseCase
)
