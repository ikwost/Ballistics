package com.eli.ballisticspec.core.model

import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceThemeModelTest {
    @Test
    fun nightVisionIsDisplayOnly() {
        assertEquals(AppearanceTheme.PlatformSpecific, ThemeMode.NIGHT_VISION.toAppearanceTheme())
        assertEquals(listOf(ThemeChoice.System, ThemeChoice.Light, ThemeChoice.Dark), ThemeChoice.entries.toList())
    }
}
