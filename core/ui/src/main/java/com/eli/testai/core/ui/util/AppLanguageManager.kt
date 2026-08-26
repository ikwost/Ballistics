package com.eli.testai.core.ui.util

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.eli.testai.core.model.AppLanguage
import java.util.Locale

object AppLanguageManager {
    /**
     * Applies the specified [AppLanguage] per-app locale dynamically.
     * Uses [LocaleManager] on Android 13 (Tiramisu) and above, and falls back to
     * configuration locale updates on earlier Android versions.
     */
    fun applyLanguage(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            if (language == AppLanguage.SYSTEM || language.code.isBlank()) {
                localeManager?.applicationLocales = LocaleList.getEmptyLocaleList()
            } else {
                localeManager?.applicationLocales = LocaleList.forLanguageTags(language.code)
            }
        } else {
            val locale = if (language == AppLanguage.SYSTEM || language.code.isBlank()) {
                Locale.getDefault()
            } else {
                Locale.forLanguageTag(language.code)
            }
            Locale.setDefault(locale)
            val resources = context.resources
            val configuration = resources.configuration
            configuration.setLocale(locale)
            @Suppress("DEPRECATION")
            resources.updateConfiguration(configuration, resources.displayMetrics)
        }
    }
}
