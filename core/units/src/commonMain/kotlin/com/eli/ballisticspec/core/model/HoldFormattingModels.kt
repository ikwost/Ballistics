package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class HoldIndicatorStyle {
    ARROWS,
    LETTERS,
    PLUS_MINUS;

    companion object {
        fun fromValue(value: String): HoldIndicatorStyle {
            val normalized = value.trim().uppercase()
            return entries.firstOrNull { it.name == normalized } ?: ARROWS
        }
    }
}

@Serializable
enum class HoldPrecision {
    PRECISE,
    ROUNDED;

    companion object {
        fun fromValue(value: String): HoldPrecision {
            val normalized = value.trim().uppercase()
            return entries.firstOrNull { it.name == normalized } ?: PRECISE
        }
    }
}
