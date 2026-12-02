package com.eli.ballisticspec.core.preferences.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import okio.BufferedSink
import okio.BufferedSource
import kotlin.text.CharacterCodingException

internal data class StoredAppearanceRecord(
    val theme: AppearanceTheme = AppearanceTheme.System,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val extraMembers: Map<String, JsonElement> = emptyMap()
)

class UnsupportedPreferencesVersionException(val foundVersion: Int) :
    IllegalStateException("Unsupported appearance preferences version: $foundVersion")

internal object AppearancePreferencesSerializer : OkioSerializer<StoredAppearanceRecord> {
    private const val VERSION = 1
    private const val SYSTEM = "system"
    private val knownKeys = setOf("version", "theme", "language")
    private val languagesByCode = AppLanguage.entries.filter { it != AppLanguage.SYSTEM }.associateBy { it.code }
    override val defaultValue = StoredAppearanceRecord()

    override suspend fun readFrom(source: BufferedSource): StoredAppearanceRecord {
        val bytes = source.readByteArray()
        val text = try {
            bytes.decodeToString(throwOnInvalidSequence = true)
        } catch (invalid: CharacterCodingException) {
            throw CorruptionException("Invalid UTF-8 in appearance preferences", invalid)
        }
        val record = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (invalid: SerializationException) {
            throw CorruptionException("Malformed appearance preferences JSON", invalid)
        } ?: throw CorruptionException("Appearance preferences must be a JSON object")

        val version = (record["version"] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
            ?: throw CorruptionException("Missing or invalid appearance preferences version")
        if (version > VERSION) throw UnsupportedPreferencesVersionException(version)
        if (version != VERSION) throw CorruptionException("Invalid appearance preferences version: $version")

        val theme = when (record.requiredString("theme")) {
            SYSTEM -> AppearanceTheme.System
            "light" -> AppearanceTheme.Light
            "dark" -> AppearanceTheme.Dark
            else -> throw CorruptionException("Unknown appearance theme")
        }
        val languageCode = record.requiredString("language")
        val language = if (languageCode == SYSTEM) AppLanguage.SYSTEM else languagesByCode[languageCode]
            ?: throw CorruptionException("Unknown appearance language")
        return StoredAppearanceRecord(theme, language, record.filterKeys { it !in knownKeys })
    }

    override suspend fun writeTo(t: StoredAppearanceRecord, sink: BufferedSink) {
        val themeCode = when (t.theme) {
            AppearanceTheme.System -> SYSTEM
            AppearanceTheme.Light -> "light"
            AppearanceTheme.Dark -> "dark"
            AppearanceTheme.PlatformSpecific -> error("Platform-specific themes cannot be saved to this store")
        }
        val fields = buildMap {
            putAll(t.extraMembers)
            put("version", JsonPrimitive(VERSION))
            put("theme", JsonPrimitive(themeCode))
            put("language", JsonPrimitive(if (t.language == AppLanguage.SYSTEM) SYSTEM else t.language.code))
        }
        sink.writeUtf8(Json.encodeToString(JsonObject.serializer(), JsonObject(fields)))
    }

    private fun JsonObject.requiredString(key: String): String =
        (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?: throw CorruptionException("Missing or invalid appearance preferences field: $key")
}
