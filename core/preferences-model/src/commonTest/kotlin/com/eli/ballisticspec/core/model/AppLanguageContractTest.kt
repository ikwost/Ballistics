package com.eli.ballisticspec.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class AppLanguageContractTest {
    @Serializable
    private data class Settings(val language: AppLanguage = AppLanguage.SYSTEM)

    private val json = Json { encodeDefaults = true }

    @Test
    fun legacyEnglishReadsAndReencodesCanonicalName() {
        val decoded = json.decodeFromString<Settings>("""{"language":"ENGLISH"}""")
        assertEquals(AppLanguage.ENGLISH_US, decoded.language)
        assertEquals("""{"language":"ENGLISH_US"}""", json.encodeToString(decoded))
    }

    @Test
    fun defaultsAndAllSupportedLanguagesRoundTrip() {
        assertEquals(AppLanguage.SYSTEM, json.decodeFromString<Settings>("{}").language)
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromCode("xx"))

        for (language in AppLanguage.entries) {
            assertEquals(language, AppLanguage.fromCode(language.code), language.name)
            assertEquals(language, json.decodeFromString<Settings>(json.encodeToString(Settings(language))).language)
        }
    }

    @Test
    fun regionScriptAndFormerPlatformAliasesRemainDistinct() {
        assertEquals(AppLanguage.ENGLISH_US, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ENGLISH_UK, AppLanguage.fromCode("en_UK"))
        assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.fromCode("zh-Hant"))
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromCode("zh-Hans"))
        assertEquals(AppLanguage.ARABIC_NORTH_LEVANTINE, AppLanguage.fromCode("ar-SY"))
        assertEquals(AppLanguage.ARABIC_SOUTH_LEVANTINE, AppLanguage.fromCode("ar-JO"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("iw"))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("id"))
        assertEquals(AppLanguage.FILIPINO, AppLanguage.fromCode("tl"))
        assertEquals(AppLanguage.NORWEGIAN, AppLanguage.fromCode("nn"))
    }
}
