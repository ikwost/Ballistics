package com.eli.ballisticspec.core.localization

import kotlin.test.Test
import kotlin.test.assertEquals

class StringKeyContractTest {
    @Test
    fun stableCodesAreUnique() {
        val keys = listOf(
            StringKey.SettingsTitle,
            StringKey.SettingsLoadFailed,
            StringKey.SettingsSaveFailed,
        )

        val codes = keys.map(StringKey::stableCode)
        assertEquals(keys.size, codes.toSet().size)
        assertEquals(
            listOf("settings_title", "err_settings_load_failed", "err_settings_save_failed"),
            codes,
        )
    }

    @Test
    fun keyedTextRetainsTheUnresolvedKey() {
        val text = UiText.Keyed(StringKey.SettingsSaveFailed)

        assertEquals(StringKey.SettingsSaveFailed, text.key)
        assertEquals(UiText.Keyed(StringKey.SettingsSaveFailed), text)
    }
}
