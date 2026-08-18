package com.eli.testai.core.ui

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.json.Json
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

inline fun <reified T : Any> SavedStateHandle.serializedState(
    key: String,
    crossinline default: () -> T
): ReadWriteProperty<Any?, T> = object : ReadWriteProperty<Any?, T> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T {
        val json = get<String>(key) ?: return default()
        return try {
            Json.decodeFromString(json)
        } catch (_: Exception) {
            default()
        }
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        set(key, Json.encodeToString(value))
    }
}
