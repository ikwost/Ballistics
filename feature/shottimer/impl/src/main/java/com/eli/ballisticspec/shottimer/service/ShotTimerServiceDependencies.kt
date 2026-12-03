package com.eli.ballisticspec.shottimer.service

import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase

/** Application-owned dependencies required by [ShotTimerService]. */
interface ShotTimerServiceDependencies {
    val appSnackbarManager: AppSnackbarManager
    val shotTimerRepository: ShotTimerRepository
    val calculateShotSplitsUseCase: CalculateShotSplitsUseCase
}

/** Implemented by the Android Application class to expose [ShotTimerServiceDependencies]. */
interface ShotTimerServiceDependenciesProvider {
    val shotTimerServiceDependencies: ShotTimerServiceDependencies
}
