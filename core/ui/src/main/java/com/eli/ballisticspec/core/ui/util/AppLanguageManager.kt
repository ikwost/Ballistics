package com.eli.ballisticspec.core.ui.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.eli.ballisticspec.core.model.AppLanguage
import java.util.Locale

object AppLanguageManager {
    /**
     * Applies the specified [AppLanguage] per-app locale dynamically.
     * Uses [LocaleManager] on Android 13 (Tiramisu) and above, and falls back to
     * configuration locale updates on earlier Android versions.
     */
    fun applyLanguage(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
            val currentLocales = localeManager.applicationLocales
            val currentTag = if (currentLocales.isEmpty) "" else currentLocales[0].toLanguageTag()
            val targetTag = if (language == AppLanguage.SYSTEM) "" else language.code

            if (isSameLanguage(currentTag, targetTag)) {
                return
            }

            if (targetTag.isBlank()) {
                localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
            } else {
                localeManager.applicationLocales = LocaleList.forLanguageTags(targetTag)
            }
        } else {
            val currentLocale = context.resources.configuration.locales.get(0)
            val targetLocale = if (language == AppLanguage.SYSTEM || language.code.isBlank()) {
                Locale.getDefault()
            } else {
                Locale.forLanguageTag(language.code)
            }

            if (currentLocale != null && isSameLanguage(currentLocale.toLanguageTag(), targetLocale.toLanguageTag())) {
                return
            }

            Locale.setDefault(targetLocale)
            val resources = context.resources
            val configuration = resources.configuration
            configuration.setLocale(targetLocale)
            configuration.setLayoutDirection(targetLocale)
            @Suppress("DEPRECATION")
            resources.updateConfiguration(configuration, resources.displayMetrics)

            (context as? Activity)?.recreate()
        }
    }

    /**
     * Checks whether the given [AppLanguage] matches the currently active app locale.
     */
    fun isLanguageApplied(context: Context, language: AppLanguage): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val locales = localeManager?.applicationLocales
            val currentTag = if (locales == null || locales.isEmpty) "" else locales[0].toLanguageTag()
            val targetTag = if (language == AppLanguage.SYSTEM) "" else language.code
            return isSameLanguage(currentTag, targetTag)
        } else {
            val currentLocale = context.resources.configuration.locales.get(0)
            val targetLocale = if (language == AppLanguage.SYSTEM || language.code.isBlank()) {
                Locale.getDefault()
            } else {
                Locale.forLanguageTag(language.code)
            }
            return currentLocale != null && isSameLanguage(currentLocale.toLanguageTag(), targetLocale.toLanguageTag())
        }
    }

    /**
     * Returns the current [AppLanguage] as configured on the device/application.
     */
    fun getCurrentLanguage(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val locales = localeManager?.applicationLocales
            if (locales != null && !locales.isEmpty) {
                return AppLanguage.fromCode(locales[0].toLanguageTag())
            }
        } else {
            val currentLocale = context.resources.configuration.locales.get(0)
            if (currentLocale != null && currentLocale.toLanguageTag().isNotBlank()) {
                return AppLanguage.fromCode(currentLocale.toLanguageTag())
            }
        }
        return AppLanguage.SYSTEM
    }

    /**
     * Wraps a [Context] with the given [AppLanguage] configuration.
     * Useful for attachBaseContext on API levels < 33.
     */
    fun wrapContext(context: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM || language.code.isBlank()) {
            return context
        }
        val locale = Locale.forLanguageTag(language.code)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    private fun isSameLanguage(tag1: String, tag2: String): Boolean {
        if (tag1.equals(tag2, ignoreCase = true)) return true
        val norm1 = normalizeLanguageCode(tag1)
        val norm2 = normalizeLanguageCode(tag2)
        if (norm1.isBlank() || norm2.isBlank()) return false
        if (norm1.equals(norm2, ignoreCase = true)) return true

        val base1 = norm1.substringBefore("-")
        val base2 = norm2.substringBefore("-")

        // Languages with distinct regional variants supported by the app must NOT match on base alone:
        val hasRegionalDistinction = base1 in listOf("en", "zh", "ar") || base2 in listOf("en", "zh", "ar")
        if (hasRegionalDistinction) {
            return false
        }

        return base1.equals(base2, ignoreCase = true)
    }

    private fun normalizeLanguageCode(code: String): String {
        val c = code.trim().replace('_', '-').lowercase()
        if (c.isBlank()) return ""
        val parts = c.split("-")
        val base = when (parts[0]) {
            "iw" -> "he"
            "id" -> "in"
            "tl" -> "fil"
            "no" -> "nb"
            else -> parts[0]
        }
        return if (parts.size > 1) {
            "$base-${parts[1]}"
        } else {
            base
        }
    }
}
