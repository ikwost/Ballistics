package com.eli.ballisticspec.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.ui.util.AppLanguageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLanguageManagerTest {

    @Test
    fun testApplyHebrewLanguageOnApi34() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localeManager = context.getSystemService(LocaleManager::class.java)
        assertNotNull(localeManager)

        AppLanguageManager.applyLanguage(context, AppLanguage.HEBREW)

        assertTrue(AppLanguageManager.isLanguageApplied(context, AppLanguage.HEBREW))
        assertEquals(AppLanguage.HEBREW, AppLanguageManager.getCurrentLanguage(context))

        val appLocales = localeManager.applicationLocales
        assertFalse(appLocales.isEmpty)
        val lang = appLocales[0].language
        assertTrue("Locale should be he or iw, but was $lang", lang == "he" || lang == "iw")
    }

    @Test
    fun testApplySystemLanguageClearsPerAppLocalesOnApi34() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localeManager = context.getSystemService(LocaleManager::class.java)

        // First apply Hebrew
        AppLanguageManager.applyLanguage(context, AppLanguage.HEBREW)
        assertEquals(AppLanguage.HEBREW, AppLanguageManager.getCurrentLanguage(context))

        // Now revert to SYSTEM
        AppLanguageManager.applyLanguage(context, AppLanguage.SYSTEM)
        assertTrue(AppLanguageManager.isLanguageApplied(context, AppLanguage.SYSTEM))
        assertEquals(AppLanguage.SYSTEM, AppLanguageManager.getCurrentLanguage(context))

        val appLocales = localeManager.applicationLocales
        assertTrue(appLocales.isEmpty)
    }

    @Test
    fun testWrapContextAppliesHebrewAndRtl() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wrappedContext = AppLanguageManager.wrapContext(context, AppLanguage.HEBREW)

        val config = wrappedContext.resources.configuration
        val lang = config.locales[0].language
        assertTrue("Wrapped locale should be he or iw, but was $lang", lang == "he" || lang == "iw")
        assertEquals(
            Configuration.SCREENLAYOUT_LAYOUTDIR_RTL,
            config.screenLayout and Configuration.SCREENLAYOUT_LAYOUTDIR_MASK
        )
    }

    @Test
    fun testWrapContextPreservesContextForSystem() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wrappedContext = AppLanguageManager.wrapContext(context, AppLanguage.SYSTEM)

        assertEquals(context, wrappedContext)
    }

    @Test
    fun testApplyEnglishUsAndUkDialectsOnApi34() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localeManager = context.getSystemService(LocaleManager::class.java)

        // Apply US English
        AppLanguageManager.applyLanguage(context, AppLanguage.ENGLISH_US)
        assertTrue(AppLanguageManager.isLanguageApplied(context, AppLanguage.ENGLISH_US))
        assertFalse(AppLanguageManager.isLanguageApplied(context, AppLanguage.ENGLISH_UK))
        assertEquals(AppLanguage.ENGLISH_US, AppLanguageManager.getCurrentLanguage(context))

        // Switch to UK English
        AppLanguageManager.applyLanguage(context, AppLanguage.ENGLISH_UK)
        assertTrue(AppLanguageManager.isLanguageApplied(context, AppLanguage.ENGLISH_UK))
        assertFalse(AppLanguageManager.isLanguageApplied(context, AppLanguage.ENGLISH_US))
        assertEquals(AppLanguage.ENGLISH_UK, AppLanguageManager.getCurrentLanguage(context))
    }

    @Test
    fun testApplyArabicRegionalDialectsOnApi34() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localeManager = context.getSystemService(LocaleManager::class.java)

        // Apply Egyptian Arabic
        AppLanguageManager.applyLanguage(context, AppLanguage.ARABIC_EGYPT)
        assertTrue(AppLanguageManager.isLanguageApplied(context, AppLanguage.ARABIC_EGYPT))
        assertFalse(AppLanguageManager.isLanguageApplied(context, AppLanguage.ARABIC_SOUTH_LEVANTINE))
        assertEquals(AppLanguage.ARABIC_EGYPT, AppLanguageManager.getCurrentLanguage(context))

        // Switch to South Levantine
        AppLanguageManager.applyLanguage(context, AppLanguage.ARABIC_SOUTH_LEVANTINE)
        assertTrue(AppLanguageManager.isLanguageApplied(context, AppLanguage.ARABIC_SOUTH_LEVANTINE))
        assertFalse(AppLanguageManager.isLanguageApplied(context, AppLanguage.ARABIC_EGYPT))
        assertEquals(AppLanguage.ARABIC_SOUTH_LEVANTINE, AppLanguageManager.getCurrentLanguage(context))
    }

    @Test
    @Config(sdk = [30])
    fun testLegacyApi30ConfigurationUpdate() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        AppLanguageManager.applyLanguage(context, AppLanguage.HEBREW)

        val config = context.resources.configuration
        val currentLang = config.locales[0].language
        assertTrue("Config locale should be he or iw, but was $currentLang", currentLang == "he" || currentLang == "iw")
        assertEquals(
            Configuration.SCREENLAYOUT_LAYOUTDIR_RTL,
            config.screenLayout and Configuration.SCREENLAYOUT_LAYOUTDIR_MASK
        )
    }
}
