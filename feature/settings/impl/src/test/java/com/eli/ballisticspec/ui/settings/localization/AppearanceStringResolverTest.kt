package com.eli.ballisticspec.ui.settings.localization

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType
import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.ui.AppSnackbar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppearanceStringResolverTest {
    @Test
    fun resolvesBaseAndHebrewMessages() {
        val base = contextFor(Locale.ROOT)
        val hebrew = contextFor(Locale.forLanguageTag("he"))

        val title = AppearanceStringResolver.resolveStringRes(StringKey.SettingsTitle)
        val loadFailed = AppearanceStringResolver.resolveStringRes(StringKey.SettingsLoadFailed)
        val saveFailed = AppearanceStringResolver.resolveStringRes(StringKey.SettingsSaveFailed)

        assertEquals(R.string.settings_title, title)
        assertEquals(R.string.err_settings_load_failed, loadFailed)
        assertEquals(R.string.err_settings_save_failed, saveFailed)

        assertEquals("Settings", base.getString(title))
        assertEquals("An error occurred loading settings", base.getString(loadFailed))
        assertEquals("An error occurred while saving settings", base.getString(saveFailed))
        assertEquals("הגדרות", hebrew.getString(title))
        assertEquals("אירעה שגיאה בטעינת ההגדרות", hebrew.getString(loadFailed))
        assertEquals("אירעה שגיאה בעת שמירת ההגדרות", hebrew.getString(saveFailed))
    }

    @Test
    fun preservesSettingsErrorSnackbars() {
        val loadFailed = AppearanceStringResolver.toSaveErrorSnackbar(StringKey.SettingsLoadFailed)
        val saveFailed = AppearanceStringResolver.toSaveErrorSnackbar(StringKey.SettingsSaveFailed)

        assertSame(AppSnackbar.Settings.LoadFailed, loadFailed)
        assertSame(AppSnackbar.Settings.SaveFailed, saveFailed)
        assertEquals(SnackbarVisualType.ERROR, loadFailed.visualType)
        assertEquals(SnackbarVisualType.ERROR, saveFailed.visualType)
        assertEquals(AppearanceStringResolver.resolveStringRes(StringKey.SettingsLoadFailed), loadFailed.messageResId)
        assertEquals(AppearanceStringResolver.resolveStringRes(StringKey.SettingsSaveFailed), saveFailed.messageResId)
        assertEquals(emptyList<Any>(), loadFailed.formatArgs)
        assertEquals(emptyList<Any>(), saveFailed.formatArgs)
        assertThrows(IllegalStateException::class.java) {
            AppearanceStringResolver.toSaveErrorSnackbar(StringKey.SettingsTitle)
        }
    }

    private fun contextFor(locale: Locale): Context {
        val application = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(application.resources.configuration).apply {
            setLocale(locale)
        }
        return application.createConfigurationContext(configuration)
    }
}
