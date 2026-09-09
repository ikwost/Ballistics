package com.eli.ballisticspec.core.ui

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.json.Json
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

val savedStateJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    encodeDefaults = true
    isLenient = true
}

inline fun <reified T : Any> SavedStateHandle.serializedState(
    key: String,
    crossinline default: () -> T
): ReadWriteProperty<Any?, T> = object : ReadWriteProperty<Any?, T> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T {
        val json = get<String>(key) ?: return default()
        return try {
            savedStateJson.decodeFromString(json)
        } catch (_: Exception) {
            default()
        }
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        set(key, savedStateJson.encodeToString(value))
    }
}
