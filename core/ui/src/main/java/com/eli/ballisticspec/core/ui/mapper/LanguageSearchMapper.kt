package com.eli.ballisticspec.core.ui.mapper

import com.eli.ballisticspec.core.model.AppLanguage
import java.text.Normalizer

/**
 * Returns a normalized string with all diacritics / accent marks removed.
 */
fun String.stripDiacritics(): String {
    val normalized = Normalizer.normalize(this, Normalizer.Form.NFD)
    return normalized.replace("\\p{M}+".toRegex(), "")
}

/**
 * Comprehensive list of search keywords for each supported [AppLanguage],
 * covering:
 * 1. Countries associated with the language in English (e.g. "United States", "Spain", "Germany", "Ukraine", "Israel", "Brazil", "France", etc.)
 * 2. Country code letters (ISO 3166-1 alpha-2 and alpha-3, e.g. US, USA, ES, ESP, DE, DEU, UA, UKR, IL, ISR, BR, BRA, FR, FRA, etc.)
 * 3. Language code letters (ISO 639-1 / 639-2, e.g. en, eng, es, spa, de, deu, etc.)
 * 4. Native language and country name synonyms (e.g. EspaÃ±a, Deutschland, Brasil, Ã–sterreich, Ð£ÐºÑ€Ð°Ñ—Ð½Ð°, Ð Ð¾ÑÑÐ¸Ñ, æ—¥æœ¬, í•œêµ­, etc.)
 */
val AppLanguage.searchKeywords: List<String>
    get() = when (this) {
        AppLanguage.SYSTEM -> listOf(
            "system", "default", "system default", "auto", "automatic", "device", "device default"
        )
        AppLanguage.ENGLISH -> listOf(
            // English language names & codes
            "English", "en", "eng",
            // Countries in English
            "United States", "United States of America", "USA", "America", "US",
            "United Kingdom", "UK", "Great Britain", "Britain", "England", "Scotland", "Wales", "Northern Ireland",
            "Canada", "Australia", "New Zealand", "Ireland", "South Africa", "Singapore",
            // Country codes
            "US", "USA", "GB", "GBR", "UK", "CA", "CAN", "AU", "AUS", "NZ", "NZL", "IE", "IRL", "ZA", "ZAF", "SG", "SGP"
        )
        AppLanguage.SPANISH -> listOf(
            // Native names & language codes
            "EspaÃ±ol", "Espanol", "Castellano", "Spanish", "es", "spa", "es-es", "es-mx",
            // Native country names
            "EspaÃ±a", "Espana", "MÃ©xico", "Mexico",
            // Countries in English
            "Spain", "Mexico", "Argentina", "Colombia", "Chile", "Peru", "Venezuela",
            "Ecuador", "Guatemala", "Cuba", "Dominican Republic", "Bolivia", "Honduras",
            "Paraguay", "El Salvador", "Nicaragua", "Costa Rica", "Panama", "Uruguay", "Puerto Rico",
            // Country codes
            "ES", "ESP", "MX", "MEX", "AR", "ARG", "CO", "COL", "CL", "CHL", "PE", "PER",
            "VE", "VEN", "EC", "ECU", "GT", "GTM", "CU", "CUB", "DO", "DOM", "BO", "BOL",
            "HN", "HND", "PY", "PRY", "SV", "SLV", "NI", "NIC", "CR", "CRI", "PA", "PAN",
            "UY", "URY", "PR", "PRI"
        )
        AppLanguage.PORTUGUESE -> listOf(
            // Native names & language codes
            "PortuguÃªs", "Portugues", "Portuguese", "pt", "por", "pt-br", "pt-pt",
            // Native country names
            "Brasil", "Portugal",
            // Countries in English
            "Brazil", "Portugal", "Angola", "Mozambique", "Cape Verde", "Guinea-Bissau",
            // Country codes
            "BR", "BRA", "PT", "PRT", "AO", "AGO", "MZ", "MOZ", "CV", "CPV", "GW", "GNB"
        )
        AppLanguage.FRENCH -> listOf(
            // Native names & language codes
            "FranÃ§ais", "Francais", "French", "fr", "fra", "fre", "fr-fr", "fr-ca",
            // Native country names
            "France", "Belgique", "Suisse",
            // Countries in English
            "France", "Canada", "Belgium", "Switzerland", "Monaco", "Senegal", "Ivory Coast",
            "Cote d'Ivoire", "Cameroon", "Madagascar", "Haiti", "Luxembourg", "Congo",
            // Country codes
            "FR", "FRA", "BE", "BEL", "CH", "CHE", "MC", "MCO", "SN", "SEN", "CI", "CIV",
            "CM", "CMR", "MG", "MDG", "HT", "HTI", "LU", "LUX"
        )
        AppLanguage.GERMAN -> listOf(
            // Native names & language codes
            "Deutsch", "German", "de", "deu", "ger", "de-de", "de-at", "de-ch",
            // Native country names
            "Deutschland", "Ã–sterreich", "Oesterreich", "Schweiz",
            // Countries in English
            "Germany", "Austria", "Switzerland", "Liechtenstein", "Luxembourg",
            // Country codes
            "DE", "DEU", "GER", "AT", "AUT", "CH", "CHE", "LI", "LIE", "LU", "LUX"
        )
        AppLanguage.ITALIAN -> listOf(
            // Native names & language codes
            "Italiano", "Italian", "it", "ita", "it-it",
            // Native country names
            "Italia", "Svizzera",
            // Countries in English
            "Italy", "Switzerland", "San Marino", "Vatican", "Vatican City",
            // Country codes
            "IT", "ITA", "SM", "SMR", "VA", "VAT", "CH", "CHE"
        )
        AppLanguage.RUSSIAN -> listOf(
            // Native names & language codes
            "Ð ÑƒÑÑÐºÐ¸Ð¹", "Russian", "russkiy", "russki", "ru", "rus", "ru-ru",
            // Native country names
            "Ð Ð¾ÑÑÐ¸Ñ", "Ð‘ÐµÐ»Ð°Ñ€ÑƒÑÑŒ", "ÐšÐ°Ð·Ð°Ñ…ÑÑ‚Ð°Ð½",
            // Countries in English
            "Russia", "Russian Federation", "Belarus", "Kazakhstan", "Kyrgyzstan",
            // Country codes
            "RU", "RUS", "BY", "BLR", "KZ", "KAZ", "KG", "KGZ"
        )
        AppLanguage.JAPANESE -> listOf(
            // Native names & language codes
            "æ—¥æœ¬èªž", "Japanese", "nihon", "nippon", "nihongo", "ja", "jpn", "ja-jp",
            // Native country names
            "æ—¥æœ¬",
            // Countries in English
            "Japan",
            // Country codes
            "JP", "JPN"
        )
        AppLanguage.KOREAN -> listOf(
            // Native names & language codes
            "í•œêµ­ì–´", "Korean", "hanguk", "hangugeo", "hangul", "ko", "kor", "ko-kr",
            // Native country names
            "í•œêµ­", "ëŒ€í•œë¯¼êµ­",
            // Countries in English
            "South Korea", "Korea", "Republic of Korea", "North Korea",
            // Country codes
            "KR", "KOR", "KP", "PRK"
        )
        AppLanguage.CHINESE_SIMPLIFIED -> listOf(
            // Native names & language codes
            "ç®€ä½“ä¸­æ–‡", "ä¸­æ–‡", "Chinese", "Chinese Simplified", "Mandarin",
            "zhongwen", "hanyu", "putonghua", "zh", "zho", "chi", "zh-cn", "zh-hans",
            // Native country names
            "ä¸­å›½", "æ–°åŠ å¡",
            // Countries in English
            "China", "People's Republic of China", "Singapore", "Taiwan", "Hong Kong",
            // Country codes
            "CN", "CHN", "SG", "SGP", "TW", "TWN", "HK", "HKG"
        )
        AppLanguage.ARABIC -> listOf(
            // Native names & language codes
            "Ø§Ù„Ø¹Ø±Ø¨ÙŠØ©", "Ø¹Ø±Ø¨ÙŠ", "Arabic", "arabi", "arab", "ar", "ara", "ar-sa", "ar-ae",
            // Native country names
            "Ø§Ù„Ø³Ø¹ÙˆØ¯ÙŠØ©", "Ø§Ù„Ø¥Ù…Ø§Ø±Ø§Øª", "Ù…ØµØ±",
            // Countries in English
            "Saudi Arabia", "United Arab Emirates", "UAE", "Egypt", "Iraq", "Morocco",
            "Algeria", "Jordan", "Kuwait", "Qatar", "Oman", "Bahrain", "Lebanon",
            "Tunisia", "Libya", "Sudan", "Yemen", "Syria", "Palestine",
            // Country codes
            "SA", "SAU", "AE", "ARE", "EG", "EGY", "IQ", "IRQ", "MA", "MAR", "DZ", "DZA",
            "JO", "JOR", "KW", "KWT", "QA", "QAT", "OM", "OMN", "BH", "BHR", "LB", "LBN",
            "TN", "TUN", "LY", "LBY", "SD", "SDN", "YE", "YEM", "SY", "SYR", "PS", "PSE"
        )
        AppLanguage.HINDI -> listOf(
            // Native names & language codes
            "à¤¹à¤¿à¤¨à¥à¤¦à¥€", "à¤¹à¤¿à¤‚à¤¦à¥€", "Hindi", "hindi", "hi", "hin", "hi-in",
            // Native country names
            "à¤­à¤¾à¤°à¤¤", "bharat", "hindustan",
            // Countries in English
            "India",
            // Country codes
            "IN", "IND"
        )
        AppLanguage.INDONESIAN -> listOf(
            // Native names & language codes
            "Bahasa Indonesia", "Indonesian", "bahasa", "indonesia", "in", "id", "ind", "id-id", "in-id",
            // Native country names
            "Indonesia",
            // Countries in English
            "Indonesia",
            // Country codes
            "ID", "IDN", "IN"
        )
        AppLanguage.TURKISH -> listOf(
            // Native names & language codes
            "TÃ¼rkÃ§e", "Turkce", "Turkish", "tr", "tur", "tr-tr",
            // Native country names
            "TÃ¼rkiye", "Turkiye",
            // Countries in English
            "Turkey", "Turkiye", "Cyprus", "Northern Cyprus", "Azerbaijan",
            // Country codes
            "TR", "TUR", "CY", "CYP", "AZ", "AZE"
        )
        AppLanguage.VIETNAMESE -> listOf(
            // Native names & language codes
            "Tiáº¿ng Viá»‡t", "Tieng Viet", "Vietnamese", "vi", "vie", "vi-vn",
            // Native country names
            "Viá»‡t Nam", "Viet Nam",
            // Countries in English
            "Vietnam", "Viet Nam",
            // Country codes
            "VN", "VNM", "VI"
        )
        AppLanguage.POLISH -> listOf(
            // Native names & language codes
            "Polski", "Polish", "polszczyzna", "pl", "pol", "pl-pl",
            // Native country names
            "Polska",
            // Countries in English
            "Poland",
            // Country codes
            "PL", "POL"
        )
        AppLanguage.UKRAINIAN -> listOf(
            // Native names & language codes
            "Ð£ÐºÑ€Ð°Ñ—Ð½ÑÑŒÐºÐ°", "Ukrainian", "ukrayinska", "ukrayina", "uk", "ukr", "uk-ua",
            // Native country names
            "Ð£ÐºÑ€Ð°Ñ—Ð½Ð°",
            // Countries in English
            "Ukraine",
            // Country codes
            "UA", "UKR", "UK"
        )
        AppLanguage.HEBREW -> listOf(
            // Native names & language codes
            "×¢×‘×¨×™×ª", "Hebrew", "ivrit", "he", "heb", "iw", "he-il",
            // Native country names
            "×™×©×¨××œ", "yisrael",
            // Countries in English
            "Israel",
            // Country codes
            "IL", "ISR", "HE", "IW"
        )
    }

/**
 * Calculates a search relevance score for [AppLanguage] based on [query].
 * Higher scores represent closer / higher-priority matches.
 * Returns 0 if there is no match.
 */
fun AppLanguage.searchRelevance(query: String): Int {
    val clean = query.trim()
    if (clean.isEmpty()) return 0

    val qLower = clean.lowercase()
    val qNorm = qLower.stripDiacritics()

    var maxScore = 0

    // Direct code matching
    if (code.isNotEmpty()) {
        if (code.equals(qLower, ignoreCase = true)) {
            maxScore = maxOf(maxScore, 1000)
        } else if (code.startsWith(qLower, ignoreCase = true)) {
            maxScore = maxOf(maxScore, 650)
        }
    }

    // Display name (English)
    val dispLower = displayName.lowercase()
    val dispNorm = dispLower.stripDiacritics()
    if (dispLower == qLower || dispNorm == qNorm) {
        maxScore = maxOf(maxScore, 950)
    } else if (dispLower.startsWith(qLower) || dispNorm.startsWith(qNorm)) {
        maxScore = maxOf(maxScore, 700)
    } else if (dispLower.split(" ", "-", "/").any { it.startsWith(qLower) || it.stripDiacritics().startsWith(qNorm) }) {
        maxScore = maxOf(maxScore, 500)
    } else if (dispLower.contains(qLower) || dispNorm.contains(qNorm)) {
        maxScore = maxOf(maxScore, 200)
    }

    // Native name
    val natLower = nativeName.lowercase()
    val natNorm = natLower.stripDiacritics()
    if (natLower == qLower || natNorm == qNorm) {
        maxScore = maxOf(maxScore, 950)
    } else if (natLower.startsWith(qLower) || natNorm.startsWith(qNorm)) {
        maxScore = maxOf(maxScore, 700)
    } else if (natLower.split(" ", "-", "/").any { it.startsWith(qLower) || it.stripDiacritics().startsWith(qNorm) }) {
        maxScore = maxOf(maxScore, 500)
    } else if (natLower.contains(qLower) || natNorm.contains(qNorm)) {
        maxScore = maxOf(maxScore, 200)
    }

    // Keywords (countries in English, country codes, synonyms)
    for (keyword in searchKeywords) {
        val kwLower = keyword.lowercase()
        val kwNorm = kwLower.stripDiacritics()

        val isShortCode = kwLower.length <= 3

        if (kwLower == qLower || kwNorm == qNorm) {
            maxScore = maxOf(maxScore, if (isShortCode) 900 else 850)
        } else if (kwLower.startsWith(qLower) || kwNorm.startsWith(qNorm)) {
            maxScore = maxOf(maxScore, if (isShortCode) 600 else 550)
        } else if (kwLower.split(" ", "-", "/", "'").any { it.startsWith(qLower) || it.stripDiacritics().startsWith(qNorm) }) {
            maxScore = maxOf(maxScore, 400)
        } else if (kwLower.contains(qLower) || kwNorm.contains(qNorm)) {
            maxScore = maxOf(maxScore, 100)
        }
    }

    return maxScore
}

/**
 * Returns true if this [AppLanguage] matches the search [query].
 */
fun AppLanguage.matchesLanguageSearch(query: String): Boolean {
    if (query.trim().isEmpty()) return true
    return searchRelevance(query) > 0
}
