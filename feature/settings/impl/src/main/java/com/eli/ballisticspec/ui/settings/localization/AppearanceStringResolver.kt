package com.eli.ballisticspec.ui.settings.localization

import androidx.annotation.StringRes
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiSnackbar

internal object AppearanceStringResolver {
    @StringRes
    fun resolveStringRes(key: StringKey): Int = when (key) {
        StringKey.SettingsTitle -> R.string.settings_title
        StringKey.SettingsLoadFailed -> R.string.err_settings_load_failed
        StringKey.SettingsSaveFailed -> R.string.err_settings_save_failed
    }

    fun toSaveErrorSnackbar(key: StringKey): UiSnackbar = when (key) {
        StringKey.SettingsLoadFailed -> AppSnackbar.Settings.LoadFailed
        StringKey.SettingsSaveFailed -> AppSnackbar.Settings.SaveFailed
        StringKey.SettingsTitle -> error("Settings title is not an error message")
    }
}
