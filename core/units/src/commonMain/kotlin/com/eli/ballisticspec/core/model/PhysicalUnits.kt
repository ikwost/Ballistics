package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

/**
 * Supported measurement units for scale reference length
 */
@Serializable
enum class MeasurementUnit(val symbol: String) {
    INCHES("in"),
    CENTIMETERS("cm");

    companion object {
        fun fromValue(value: String): MeasurementUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized == "CM" || normalized == "CENTIMETERS" || normalized.contains("CENTI") -> CENTIMETERS
                else -> INCHES
            }
        }
    }
}

@Serializable
enum class DistanceUnit(val symbol: String) {
    YARDS("yd"),
    METERS("m");

    companion object {
        fun fromValue(value: String): DistanceUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized == "M" || normalized == "METERS" || normalized.contains("METER") -> METERS
                else -> YARDS
            }
        }
    }
}

@Serializable
enum class TemperatureUnit(val symbol: String) {
    FAHRENHEIT("°F"),
    CELSIUS("°C");

    companion object {
        fun fromValue(value: String): TemperatureUnit {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("C") || normalized.contains("CELSIUS")) CELSIUS else FAHRENHEIT
        }
    }
}

@Serializable
enum class PressureUnit(val symbol: String) {
    INCHES_OF_MERCURY("inHg"),
    HECTOPASCALS("hPa"),
    MILLIMETERS_OF_MERCURY("mmHg"),
    POUNDS_PER_SQUARE_INCH("psi");

    companion object {
        fun fromValue(value: String): PressureUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized.contains("HPA") || normalized.contains("MBAR") -> HECTOPASCALS
                normalized.contains("MMHG") -> MILLIMETERS_OF_MERCURY
                normalized.contains("PSI") -> POUNDS_PER_SQUARE_INCH
                else -> INCHES_OF_MERCURY
            }
        }
    }
}

@Serializable
enum class WindSpeedUnit(val symbol: String) {
    MILES_PER_HOUR("mph"),
    METERS_PER_SECOND("m/s"),
    KNOTS("kn"),
    KILOMETERS_PER_HOUR("km/h");

    companion object {
        fun fromValue(value: String): WindSpeedUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized.contains("M/S") || normalized.contains("MPS") -> METERS_PER_SECOND
                normalized.contains("KN") -> KNOTS
                normalized.contains("KM/H") || normalized.contains("KMH") -> KILOMETERS_PER_HOUR
                else -> MILES_PER_HOUR
            }
        }
    }
}

@Serializable
enum class EnergyUnit(val symbol: String) {
    FOOT_POUNDS("ft·lb"),
    JOULES("J");

    companion object {
        fun fromValue(value: String): EnergyUnit {
            val normalized = value.trim().uppercase()
            return if (normalized.contains("J") || normalized.contains("JOULE")) JOULES else FOOT_POUNDS
        }
    }
}

@Serializable
enum class VelocityUnit(val symbol: String) {
    FEET_PER_SECOND("fps"),
    METERS_PER_SECOND("m/s");

    companion object {
        fun fromValue(value: String): VelocityUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized.contains("M/S") || normalized.contains("MPS") || normalized.contains("MET") -> METERS_PER_SECOND
                else -> FEET_PER_SECOND
            }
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
