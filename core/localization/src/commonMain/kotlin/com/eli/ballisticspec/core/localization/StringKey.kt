package com.eli.ballisticspec.core.localization

sealed interface StringKey {
    val stableCode: String

    data object SettingsTitle : StringKey {
        override val stableCode: String = "settings_title"
    }

    data object SettingsLoadFailed : StringKey {
        override val stableCode: String = "err_settings_load_failed"
    }

    data object SettingsSaveFailed : StringKey {
        override val stableCode: String = "err_settings_save_failed"
    }
}
