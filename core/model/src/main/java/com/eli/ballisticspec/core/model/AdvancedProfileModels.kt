package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TwistDirection(val sign: Int) {
    RIGHT_HAND(1),
    LEFT_HAND(-1);

    companion object {
        fun fromValue(value: String): TwistDirection {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("LEFT") || normalized == "LH") LEFT_HAND else RIGHT_HAND
        }
    }
}

@Serializable
enum class VerticalDirection {
    UP,
    DOWN;

    companion object {
        fun fromValue(value: String): VerticalDirection {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("DOWN") || normalized == "D") DOWN else UP
        }

        fun fromSymbol(symbol: String): VerticalDirection? {
            val normalized = symbol.trim().uppercase()
            return when (normalized) {
                "UP", "U" -> UP
                "DOWN", "D" -> DOWN
                else -> null
            }
        }
    }
}

val VerticalDirection.symbol: String
    get() = name

@Serializable
enum class HorizontalDirection {
    RIGHT,
    LEFT;

    companion object {
        fun fromValue(value: String): HorizontalDirection {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("LEFT") || normalized == "L") LEFT else RIGHT
        }

        fun fromSymbol(symbol: String): HorizontalDirection? {
            val normalized = symbol.trim().uppercase()
            return when (normalized) {
                "R", "RIGHT" -> RIGHT
                "L", "LEFT" -> LEFT
                else -> null
            }
        }
    }
}

val HorizontalDirection.symbol: String
    get() = if (this == HorizontalDirection.RIGHT) "R" else "L"

@Serializable
enum class WindReferenceMode {
    DIRECTION_OF_FIRE,
    COMPASS_NORTH,
    CLOCK_FACE;

    companion object {
        fun fromValue(value: String): WindReferenceMode {
            val normalized = value.trim().uppercase()
            return entries.firstOrNull { it.name == normalized } ?: DIRECTION_OF_FIRE
        }
    }
}

@Serializable
enum class TargetDesignationMode {
    ALPHA,
    NUMERIC;

    companion object {
        fun fromValue(value: String): TargetDesignationMode {
            val normalized = value.trim().uppercase()
            return entries.firstOrNull { it.name == normalized } ?: ALPHA
        }
    }
}

@Serializable
enum class BulletWeightUnit(val symbol: String) {
    GRAINS("gr"),
    GRAMS("g");

    companion object {
        fun fromValue(value: String): BulletWeightUnit {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("GRAM") || normalized == "G") GRAMS else GRAINS
        }
    }
}

@Serializable
enum class AltitudeUnit(val symbol: String) {
    FEET("ft"),
    METERS("m");

    companion object {
        fun fromValue(value: String): AltitudeUnit {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("M") || normalized.contains("METER")) METERS else FEET
        }
    }
}

@Serializable
enum class BulletDimensionUnit(val symbol: String) {
    INCHES("in"),
    MILLIMETERS("mm");

    companion object {
        fun fromValue(value: String): BulletDimensionUnit {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("MM") || normalized.contains("MILLI")) MILLIMETERS else INCHES
        }
    }
}

@Serializable
data class MvTempNode(
    val temperatureCelsius: Float,
    val velocityFps: Float
)

@Serializable
enum class StabilityClassification {
    OPTIMAL,
    MARGINAL,
    UNSTABLE
}
