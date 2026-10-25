package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Owns only follow-up activation and feedback; an already committed write cannot be revoked. */
internal class TruingProfileSaveCoordinator(
    private val scope: CoroutineScope,
    private val repository: TargetRepository?,
    private val messages: AppSnackbarManager,
    private val currentProfile: () -> ShootingProfile?
) {
    private var generation = 0L

    fun invalidate() { generation++ }

    fun apply(profile: ShootingProfile, save: Boolean) {
        val request = ++generation
        if (!save || repository == null) return
        fun isCurrent() = request == generation && currentProfile() == profile
        scope.launch {
            if (!isCurrent()) return@launch
            try {
                val result = repository.saveShootingProfile(profile)
                currentCoroutineContext().ensureActive()
                if (!isCurrent()) return@launch
                when (result) {
                    is Result.Error -> messages.showMessage(AppSnackbar.Sniper.ProfileSaveFailed)
                    is Result.Success -> {
                        repository.setActiveShootingProfile(profile)
                        currentCoroutineContext().ensureActive()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                if (isCurrent()) messages.showMessage(AppSnackbar.Sniper.ProfileSaveFailed)
            }
        }
    }
}
