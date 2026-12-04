package com.eli.ballisticspec.core.ui

import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType

/**
 * # 📢 `AppSnackbar`: Single Source of Truth (SSOT) Notification Catalog
 *
 * ## 🧠 Guidelines for AI Agents & Developers
 *
 * All user-facing snackbars, banner messages, and transient alerts across the entire application
 * **MUST** be registered here in this catalog under their respective feature namespace.
 *
 * ---
 *
 * ### 1. 🚀 How to Emit a Snackbar from a ViewModel
 * ```kotlin
 * // Inside your ViewModel:
 * messageManager.showMessage(AppSnackbar.Target.CalibrateScaleFirst)
 * messageManager.showMessage(AppSnackbar.Favorites.ProfileSaved(profile.name))
 * messageManager.showMessage(AppSnackbar.Common.ActionFailed(e.localizedMessage ?: "Unknown error"))
 * ```
 *
 * ### 2. ➕ How to Add a New Snackbar
 * 
 * * **Static message (from `R.string`):**
 *   ```kotlin
 *   data object MyNotification : UiSnackbar(
 *       resId = R.string.msg_my_notification,
 *       visualType = SnackbarVisualType.INFO // INFO, SUCCESS, WARNING, or ERROR
 *   ), FeatureNamespace
 *   ```
 *
 * * **Parameterized message (with format args):**
 *   ```kotlin
 *   data class ProfileExported(val filename: String) : UiSnackbar(
 *       resId = R.string.msg_exported_format,
 *       formatArgs = arrayOf(filename),
 *       visualType = SnackbarVisualType.SUCCESS
 *   ), Favorites
 *   ```
 *
 * * **Dynamic string message (e.g. backend/exception details):**
 *   ```kotlin
 *   data class CalculationError(val details: String) : UiSnackbar(
 *       message = details,
 *       visualType = SnackbarVisualType.ERROR
 *   ), Ballistics
 *   ```
 *
 * * **Interactive snackbar with an action button (e.g. Undo, Retry):**
 *   ```kotlin
 *   data class ItemDeleted(val id: Long, val onUndo: () -> Unit) : UiSnackbar(
 *       resId = R.string.msg_item_deleted,
 *       visualType = SnackbarVisualType.INFO,
 *       actionLabelResId = R.string.btn_undo,
 *       duration = SnackbarDuration.Long,
 *       onAction = onUndo
 *   ), FeatureNamespace
 *   ```
 *
 * ---
 *
 * ### 3. 🛡️ Invariants & Rules for AI Agents
 * 1. **String Resources**: All string resources (`R.string.*`) used here **must** live in `:core:common/src/main/res/values/strings.xml` (since `:core:ui` depends on `:core:common`).
 * 2. **Types & Boundaries**: Never import private feature-internal classes into `AppSnackbar.kt`. Dynamic parameters must be Kotlin primitives (`String`, `Int`, `Long`, etc.) or domain models from `:core:model`.
 * 3. **Immutability & Singletons**: Static snackbars must be `data object` subclasses implementing both `UiSnackbar(...)` and their feature sealed interface. Do not assign runtime stateful IDs to snackbar objects—the `UserMessage` envelope in `UiMessageManager` automatically assigns unique queue IDs upon emission.
 * 4. **Visual Types**: Always specify the semantic [SnackbarVisualType]:
 *    - `SUCCESS` $\rightarrow$ Green tactical border with checkmark icon.
 *    - `WARNING` $\rightarrow$ Amber gold border with warning triangle icon.
 *    - `ERROR` $\rightarrow$ Red border with error icon.
 *    - `INFO` $\rightarrow$ Primary accent border with info icon.
 *
 * ---
 *
 * ### 4. 🧪 How to Assert in Unit Tests
 * ```kotlin
 * viewModel.onAction(TargetAnalysisUiAction.SaveSession)
 * testDispatcher.scheduler.advanceUntilIdle()
 * val state = awaitItem() as TargetAnalysisUiState.Success
 * assertEquals(AppSnackbar.Target.SessionSaved, state.userMessages[0].snackbar)
 * ```
 */
sealed interface AppSnackbar {

    sealed interface Sniper : AppSnackbar {
        data object ProfileSaveFailed : UiSnackbar(
            resId = R.string.err_profile_save_failed,
            visualType = SnackbarVisualType.ERROR
        ), Sniper
    }

    // 🎯 Target Analysis Feature
    sealed interface Target : AppSnackbar {
        data object CalibrateScaleFirst : UiSnackbar(
            resId = R.string.msg_calibrate_scale_first,
            visualType = SnackbarVisualType.WARNING
        ), Target

        data object SetAimPointFirst : UiSnackbar(
            resId = R.string.msg_set_aim_point_first,
            visualType = SnackbarVisualType.WARNING
        ), Target

        data object SelectPhotoFirst : UiSnackbar(
            resId = R.string.msg_select_photo_first,
            visualType = SnackbarVisualType.WARNING
        ), Target

        data object SessionSaved : UiSnackbar(
            resId = R.string.msg_session_saved,
            visualType = SnackbarVisualType.SUCCESS
        ), Target

        data object SessionSaveFailed : UiSnackbar(
            resId = R.string.err_saving_session,
            visualType = SnackbarVisualType.ERROR
        ), Target

        data object ScannedSuccessfully : UiSnackbar(
            resId = R.string.msg_scanned_cropped,
            visualType = SnackbarVisualType.SUCCESS
        ), Target

        data object ScannerCropFailed : UiSnackbar(
            resId = R.string.err_scanner_crop_failed,
            visualType = SnackbarVisualType.ERROR
        ), Target

        data object ImageLoadFailed : UiSnackbar(
            resId = R.string.err_target_image_load_failed,
            visualType = SnackbarVisualType.ERROR
        ), Target

        data class DynamicImageLoadFailed(val errorReason: String) : UiSnackbar(
            message = errorReason,
            visualType = SnackbarVisualType.ERROR
        ), Target

        data class DocumentScannerError(val details: String) : UiSnackbar(
            resId = R.string.msg_err_document_scanner,
            formatArgs = arrayOf(details),
            visualType = SnackbarVisualType.ERROR
        ), Target

        data object CameraPermissionRequired : UiSnackbar(
            resId = R.string.camera_permission_required,
            visualType = SnackbarVisualType.WARNING
        ), Target

        data object AdjustmentsCopied : UiSnackbar(
            resId = R.string.msg_adjustments_copied,
            visualType = SnackbarVisualType.SUCCESS
        ), Target
    }

    // 🎯 Ballistics Feature
    sealed interface Ballistics : AppSnackbar {
        data object InvalidCustomDistance : UiSnackbar(
            resId = R.string.err_invalid_custom_distance,
            visualType = SnackbarVisualType.ERROR
        ), Ballistics

        data class TrajectoryFailed(val reason: String) : UiSnackbar(
            message = reason,
            visualType = SnackbarVisualType.ERROR
        ), Ballistics
    }

    // 🎯 Favorites Feature
    sealed interface Favorites : AppSnackbar {
        data object FailedToLoadProfiles : UiSnackbar(
            resId = R.string.err_failed_load_profiles,
            visualType = SnackbarVisualType.ERROR
        ), Favorites

        data object FailedToDeleteProfile : UiSnackbar(
            resId = R.string.err_failed_delete_profile,
            visualType = SnackbarVisualType.ERROR
        ), Favorites

        data class ProfileSaved(val profileName: String) : UiSnackbar(
            resId = R.string.msg_profile_saved,
            formatArgs = arrayOf(profileName),
            visualType = SnackbarVisualType.SUCCESS
        ), Favorites

        data class ProfileApplied(val profileName: String) : UiSnackbar(
            resId = R.string.msg_profile_applied,
            formatArgs = arrayOf(profileName),
            visualType = SnackbarVisualType.SUCCESS
        ), Favorites

        data object CameraPermissionRequired : UiSnackbar(
            resId = R.string.camera_permission_required,
            visualType = SnackbarVisualType.WARNING
        ), Favorites
    }

    // 🎯 Settings Feature
    sealed interface Settings : AppSnackbar {
        data object SaveFailed : UiSnackbar(
            resId = R.string.err_settings_save_failed,
            visualType = SnackbarVisualType.ERROR
        ), Settings

        data object LoadFailed : UiSnackbar(
            resId = R.string.err_settings_load_failed,
            visualType = SnackbarVisualType.ERROR
        ), Settings
    }

    // 🎯 Shot Timer Feature
    sealed interface ShotTimer : AppSnackbar {
        data object SessionSaved : UiSnackbar(
            resId = R.string.shot_timer_save_success,
            visualType = SnackbarVisualType.SUCCESS
        ), ShotTimer

        data object SessionSaveFailed : UiSnackbar(
            resId = R.string.shot_timer_save_error,
            visualType = SnackbarVisualType.ERROR
        ), ShotTimer

        data object SessionDeleted : UiSnackbar(
            resId = R.string.shot_timer_delete_success,
            visualType = SnackbarVisualType.SUCCESS
        ), ShotTimer

        data object SessionDeleteFailed : UiSnackbar(
            resId = R.string.shot_timer_delete_error,
            visualType = SnackbarVisualType.ERROR
        ), ShotTimer

        data object RecordingStartFailed : UiSnackbar(
            resId = R.string.shot_timer_recording_start_failed,
            visualType = SnackbarVisualType.ERROR
        ), ShotTimer

        data object RecordingInterrupted : UiSnackbar(
            resId = R.string.shot_timer_recording_interrupted,
            visualType = SnackbarVisualType.ERROR
        ), ShotTimer

        data object MicPermissionRequired : UiSnackbar(
            resId = R.string.shot_timer_permission_mic_required,
            visualType = SnackbarVisualType.WARNING
        ), ShotTimer

        data object AlarmVolumeWarning : UiSnackbar(
            resId = R.string.shot_timer_alarm_volume_warning,
            visualType = SnackbarVisualType.WARNING
        ), ShotTimer

        data object SpeakerRoutingFallback : UiSnackbar(
            resId = R.string.shot_timer_speaker_routing_fallback,
            visualType = SnackbarVisualType.WARNING
        ), ShotTimer
    }

    // ðŸŒ Common / Global App-Wide
    sealed interface Common : AppSnackbar {
        data class ActionFailed(val reason: String) : UiSnackbar(
            message = reason,
            visualType = SnackbarVisualType.ERROR
        ), Common

        data object CameraPermissionRequired : UiSnackbar(
            resId = R.string.camera_permission_required,
            visualType = SnackbarVisualType.WARNING
        ), Common
    }
}
