package com.eli.ballisticspec.ui.shottimer

import androidx.compose.runtime.saveable.SaverScope
import com.eli.ballisticspec.shottimer.ui.ShotTimerPermissionCoordinator
import com.eli.ballisticspec.shottimer.ui.ShotTimerPermissionCoordinator.Dialog
import com.eli.ballisticspec.shottimer.ui.ShotTimerPermissionCoordinator.Effect
import com.eli.ballisticspec.shottimer.ui.ShotTimerPermissionCoordinator.Purpose
import org.junit.Assert.*
import org.junit.Test

class ShotTimerPermissionCoordinatorTest {
    private val permission = ShotTimerPermissionCoordinator()

    @Test fun initialFalseRationaleRequestsRatherThanOpeningSettings() {
        assertEquals(Effect.Request(true, true), permission.begin(Purpose.Start, false, false, true))
        assertNull(permission.dialog)
    }
    @Test fun microphoneGrantedAndNotificationsAllowedProceeds() {
        assertEquals(Effect.Proceed(Purpose.Start), permission.begin(Purpose.Start, true, false, false))
    }
    @Test fun notificationOnlyDenialStillProceedsWithActualGrant() {
        permission.begin(Purpose.Start, true, false, true)
        assertEquals(Effect.Proceed(Purpose.Start), permission.result(true, false, null))
    }
    @Test fun emptyNotificationResultStillProceedsWithActualGrant() {
        permission.begin(Purpose.Start, true, false, true)
        assertEquals(Effect.Proceed(Purpose.Start), permission.result(true, false, null))
    }
    @Test fun notificationPermissionIsRequestedOnlyOnce() {
        permission.begin(Purpose.Start, true, false, true)
        permission.result(true, false, null)
        assertEquals(Effect.Proceed(Purpose.Start), permission.begin(Purpose.Start, true, false, true))
    }
    @Test fun sensitivityDoesNotSolicitNotifications() {
        assertEquals(Effect.Proceed(Purpose.Sensitivity), permission.begin(Purpose.Sensitivity, true, false, true))
    }
    @Test fun rationaleContinueRequestsAndGrantDispatchesSensitivity() {
        assertEquals(Effect.None, permission.begin(Purpose.Sensitivity, false, true, true))
        assertEquals(Dialog.Rationale, permission.dialog)
        assertEquals(Effect.Request(true, false), permission.continueRationale(false, true))
        assertEquals(Effect.Proceed(Purpose.Sensitivity), permission.result(true, false, true))
    }
    @Test fun rationaleCancellationDiscardsAction() {
        permission.begin(Purpose.Start, false, true, true)
        permission.cancel()
        assertNull(permission.dialog)
        assertEquals(Effect.None, permission.continueRationale(false, true))
        assertEquals(Effect.None, permission.result(true, false, true))
    }
    @Test fun ordinaryDenialOffersRationaleOnNextAction() {
        permission.begin(Purpose.Start, false, false, false)
        assertEquals(Effect.Denied, permission.result(false, true, false))
        assertFalse(permission.deniedWithoutRationale)
        permission.begin(Purpose.Start, false, true, false)
        assertEquals(Dialog.Rationale, permission.dialog)
    }
    @Test fun explicitDenialWithoutRationaleOffersSettings() {
        permission.begin(Purpose.Start, false, false, false)
        assertEquals(Effect.Denied, permission.result(false, false, false))
        assertEquals(Dialog.Settings, permission.dialog)
        assertTrue(permission.deniedWithoutRationale)
    }
    @Test fun emptyMicrophoneResultNeverCreatesSettingsTrap() {
        permission.begin(Purpose.Start, false, false, false)
        assertEquals(Effect.Denied, permission.result(false, false, null))
        assertFalse(permission.deniedWithoutRationale)
        assertEquals(Effect.Request(true, false), permission.begin(Purpose.Start, false, false, false))
    }
    @Test fun mapGrantCannotOverrideActualRevocation() {
        permission.begin(Purpose.Start, false, false, false)
        assertEquals(Effect.Denied, permission.result(false, false, true))
        assertFalse(permission.deniedWithoutRationale)
    }
    @Test fun omittedMapEntryUsesActualGrant() {
        permission.begin(Purpose.Start, false, false, false)
        assertEquals(Effect.Proceed(Purpose.Start), permission.result(true, false, null))
    }
    @Test fun overlappingIntentCannotReplacePendingPurpose() {
        permission.begin(Purpose.Start, false, false, false)
        assertEquals(Effect.None, permission.begin(Purpose.Sensitivity, false, false, false))
        assertEquals(Effect.Proceed(Purpose.Start), permission.result(true, false, true))
        assertEquals(Effect.None, permission.result(true, false, true))
    }
    @Test fun settingsRefreshClearsIntentWithoutDispatch() {
        permission.begin(Purpose.Start, false, false, false)
        permission.result(false, false, false)
        permission.refresh(true)
        assertNull(permission.dialog)
        assertFalse(permission.deniedWithoutRationale)
        assertEquals(Effect.None, permission.result(true, false, true))
        assertEquals(Effect.Proceed(Purpose.Start), permission.begin(Purpose.Start, true, false, false))
    }
    @Test fun recreationKeepsHintsButNeverPendingCapture() {
        permission.begin(Purpose.Start, false, false, true)
        permission.result(false, false, false)
        val scope = object : SaverScope { override fun canBeSaved(value: Any) = true }
        val saved = with(ShotTimerPermissionCoordinator.Saver) { scope.save(permission) }!!
        val restored = ShotTimerPermissionCoordinator.Saver.restore(saved)!!
        assertTrue(restored.deniedWithoutRationale)
        assertTrue(restored.notificationsRequested)
        assertNull(restored.dialog)
        assertEquals(Effect.None, restored.result(true, false, true))
        restored.begin(Purpose.Sensitivity, false, false, false)
        assertEquals(Dialog.Settings, restored.dialog)
    }
    @Test fun recreationDuringRequestDiscardsPendingPurpose() {
        permission.begin(Purpose.Start, false, false, true)
        val scope = object : SaverScope { override fun canBeSaved(value: Any) = true }
        val saved = with(ShotTimerPermissionCoordinator.Saver) { scope.save(permission) }!!
        val restored = ShotTimerPermissionCoordinator.Saver.restore(saved)!!
        assertEquals(Effect.None, restored.result(true, false, true))
        assertEquals(Effect.Proceed(Purpose.Sensitivity), restored.begin(Purpose.Sensitivity, true, false, true))
    }
    @Test fun disposalRejectsLateCallbackAndNewActions() {
        permission.begin(Purpose.Start, false, false, false)
        permission.dispose()
        assertEquals(Effect.None, permission.result(true, false, true))
        assertEquals(Effect.None, permission.begin(Purpose.Start, true, false, false))
    }
    @Test fun grantedFreshActionClearsOldDeniedHint() {
        val restored = ShotTimerPermissionCoordinator(deniedWithoutRationale = true)
        assertEquals(Effect.Proceed(Purpose.Sensitivity), restored.begin(Purpose.Sensitivity, true, false, false))
        assertFalse(restored.deniedWithoutRationale)
        assertEquals(Effect.Request(true, false), restored.begin(Purpose.Sensitivity, false, false, false))
    }
    @Test fun effectRestartReactivatesWithoutRevivingOldIntent() {
        permission.begin(Purpose.Start, false, false, false)
        permission.dispose()
        permission.activate()
        assertEquals(Effect.None, permission.result(true, false, true))
        assertEquals(Effect.Proceed(Purpose.Sensitivity), permission.begin(Purpose.Sensitivity, true, false, false))
    }
}
