package com.eli.ballisticspec.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
enum class AppLanguage(val code: String) {
    SYSTEM(""),
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("ENGLISH")
    ENGLISH_US("en-US"),
    ENGLISH_UK("en-GB"),
    SPANISH("es"),
    PORTUGUESE("pt"),
    FRENCH("fr"),
    GERMAN("de"),
    ITALIAN("it"),
    RUSSIAN("ru"),
    JAPANESE("ja"),
    KOREAN("ko"),
    CHINESE_SIMPLIFIED("zh-CN"),
    CHINESE_TRADITIONAL("zh-TW"),
    ARABIC("ar"),
    ARABIC_EGYPT("ar-EG"),
    ARABIC_MAGHREBI("ar-MA"),
    ARABIC_NORTH_LEVANTINE("ar-LB"),
    ARABIC_SOUTH_LEVANTINE("ar-IL"),
    ARABIC_MESOPOTAMIAN("ar-IQ"),
    ARABIC_SUDANESE("ar-SD"),
    HINDI("hi"),
    INDONESIAN("in"),
    TURKISH("tr"),
    VIETNAMESE("vi"),
    POLISH("pl"),
    UKRAINIAN("uk"),
    HEBREW("he"),
    DUTCH("nl"),
    THAI("th"),
    SWEDISH("sv"),
    NORWEGIAN("nb"),
    DANISH("da"),
    FINNISH("fi"),
    CZECH("cs"),
    GREEK("el"),
    ROMANIAN("ro"),
    HUNGARIAN("hu"),
    MALAY("ms"),
    FILIPINO("fil"),
    BENGALI("bn"),
    PERSIAN("fa"),
    URDU("ur"),
    AFRIKAANS("af"),
    SLOVAK("sk"),
    CROATIAN("hr"),
    SERBIAN("sr"),
    BULGARIAN("bg"),
    SLOVENIAN("sl"),
    LITHUANIAN("lt"),
    LATVIAN("lv"),
    ESTONIAN("et"),
    CATALAN("ca"),
    MARATHI("mr"),
    TELUGU("te"),
    TAMIL("ta"),
    GUJARATI("gu"),
    KANNADA("kn"),
    PUNJABI("pa"),
    MALAYALAM("ml"),
    SWAHILI("sw"),
    KAZAKH("kk"),
    BURMESE("my"),
    UZBEK("uz"),
    AMHARIC("am"),
    NEPALI("ne"),
    SINHALA("si"),
    KHMER("km"),
    AZERBAIJANI("az"),
    BELARUSIAN("be"),
    GEORGIAN("ka"),
    ARMENIAN("hy");

    companion object {
        @Deprecated("Use ENGLISH_US or ENGLISH_UK", ReplaceWith("AppLanguage.ENGLISH_US"))
        val ENGLISH get() = ENGLISH_US

        fun fromCode(code: String): AppLanguage {
            val normalized = code.trim().replace('_', '-').lowercase()
            val base = normalized.substringBefore("-")

            val exact = entries.firstOrNull { it.code.isNotBlank() && it.code.equals(normalized, ignoreCase = true) }
            if (exact != null) return exact

            when {
                normalized.startsWith("en-gb") || normalized.startsWith("en-uk") -> return ENGLISH_UK
                normalized.startsWith("en") -> return ENGLISH_US
                normalized.startsWith("zh-tw") || normalized.startsWith("zh-hk") || normalized.startsWith("zh-mo") || normalized.contains("hant") -> return CHINESE_TRADITIONAL
                normalized.startsWith("zh") -> return CHINESE_SIMPLIFIED
                normalized.startsWith("ar-eg") || base == "arz" -> return ARABIC_EGYPT
                normalized.startsWith("ar-ma") || normalized.startsWith("ar-dz") || normalized.startsWith("ar-tn") || base == "ary" || base == "arq" || base == "aeb" -> return ARABIC_MAGHREBI
                normalized.startsWith("ar-lb") || normalized.startsWith("ar-sy") || base == "apc" -> return ARABIC_NORTH_LEVANTINE
                normalized.startsWith("ar-il") || normalized.startsWith("ar-jo") || base == "ajp" -> return ARABIC_SOUTH_LEVANTINE
                normalized.startsWith("ar-iq") || base == "acm" -> return ARABIC_MESOPOTAMIAN
                normalized.startsWith("ar-sd") || base == "apd" -> return ARABIC_SUDANESE
                base == "iw" || base == "he" -> return HEBREW
                base == "in" || base == "id" -> return INDONESIAN
                base == "fil" || base == "tl" -> return FILIPINO
                base == "nb" || base == "nn" || base == "no" -> return NORWEGIAN
            }

            return entries.firstOrNull {
                it.code.isNotBlank() && it.code.equals(base, ignoreCase = true)
            } ?: SYSTEM
        }
    }
}
