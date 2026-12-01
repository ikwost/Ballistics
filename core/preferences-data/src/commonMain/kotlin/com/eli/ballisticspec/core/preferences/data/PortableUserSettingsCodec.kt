package com.eli.ballisticspec.core.preferences.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

object PortableUserSettingsCodec {
    val settingsJson: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        isLenient = true
    }

    fun defaultUserSettings(regionCountryCode: String = currentRegionCountryCode()): UserSettings {
        val isMetric = regionCountryCode.uppercase() !in setOf("US", "LR", "MM")
        return UserSettings(
            unitSystem = if (isMetric) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL,
            scaleUnit = if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES,
            distanceUnit = if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS,
            turretIncrement = if (isMetric) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER,
            velocityUnit = if (isMetric) VelocityUnit.METERS_PER_SECOND else VelocityUnit.FEET_PER_SECOND
        )
    }

    fun decode(payload: String): UserSettings =
        settingsJson.decodeFromString(UserSettings.serializer(), payload)

    fun encode(settings: UserSettings): String =
        settingsJson.encodeToString(UserSettings.serializer(), settings)
}

object PortableUserSettingsSerializer : OkioSerializer<UserSettings> {
    override val defaultValue: UserSettings
        get() = PortableUserSettingsCodec.defaultUserSettings()

    override suspend fun readFrom(source: BufferedSource): UserSettings = try {
        PortableUserSettingsCodec.decode(source.readUtf8())
    } catch (e: Exception) {
        throw CorruptionException("Cannot read UserSettings payload from disk", e)
    }

    override suspend fun writeTo(t: UserSettings, sink: BufferedSink) {
        sink.writeUtf8(PortableUserSettingsCodec.encode(t))
    }
}
