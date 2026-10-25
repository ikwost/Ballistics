package com.eli.ballisticspec.shottimer.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue

/** Route-local request ownership. Saved hints never restore an intent to capture audio. */
class ShotTimerPermissionCoordinator(
    var deniedWithoutRationale: Boolean = false,
    var notificationsRequested: Boolean = false
) {
    enum class Purpose { Start, Sensitivity }
    enum class Dialog { Rationale, Settings }
    sealed interface Effect {
        data object None : Effect
        data class Request(val microphone: Boolean, val notifications: Boolean) : Effect
        data class Proceed(val purpose: Purpose) : Effect
        data object Denied : Effect
    }

    var dialog by mutableStateOf<Dialog?>(null)
        private set
    private var pending: Purpose? = null
    private var requesting = false
    private var requestedMicrophone = false
    private var active = true

    fun begin(purpose: Purpose, granted: Boolean, rationale: Boolean, notificationsNeeded: Boolean): Effect {
        if (!active || pending != null) return Effect.None
        pending = purpose
        if (granted) deniedWithoutRationale = false
        if (!granted) {
            if (rationale) {
                dialog = Dialog.Rationale
                return Effect.None
            }
            if (deniedWithoutRationale) {
                dialog = Dialog.Settings
                return Effect.None
            }
        }
        return requestOrProceed(granted, notificationsNeeded)
    }

    fun continueRationale(granted: Boolean, notificationsNeeded: Boolean): Effect {
        if (dialog != Dialog.Rationale || pending == null || !active) return Effect.None
        dialog = null
        return requestOrProceed(granted, notificationsNeeded)
    }

    private fun requestOrProceed(granted: Boolean, notificationsNeeded: Boolean): Effect {
        val notifications = pending == Purpose.Start && notificationsNeeded && !notificationsRequested
        if (granted && !notifications) return consume()
        requestedMicrophone = !granted
        requesting = true
        if (notifications) notificationsRequested = true
        return Effect.Request(!granted, notifications)
    }

    /** [microphoneResult] is only a request hint; [granted] is the actual Android grant. */
    fun result(granted: Boolean, rationale: Boolean, microphoneResult: Boolean?): Effect {
        if (!active || !requesting || pending == null) return Effect.None
        requesting = false
        if (granted) {
            deniedWithoutRationale = false
            return consume()
        }
        if (requestedMicrophone && microphoneResult == false) {
            deniedWithoutRationale = !rationale
            if (!rationale) dialog = Dialog.Settings
        }
        if (dialog == null) pending = null
        return Effect.Denied
    }

    private fun consume(): Effect {
        val purpose = pending ?: return Effect.None
        cancel()
        return Effect.Proceed(purpose)
    }

    fun cancel() { pending = null; requesting = false; dialog = null }
    fun refresh(granted: Boolean) { cancel(); if (granted) deniedWithoutRationale = false }
    fun activate() { active = true }
    fun dispose() { cancel(); active = false }

    companion object {
        val Saver = listSaver<ShotTimerPermissionCoordinator, Boolean>(
            save = { listOf(it.deniedWithoutRationale, it.notificationsRequested) },
            restore = { ShotTimerPermissionCoordinator(it[0], it[1]) }
        )
    }
}
