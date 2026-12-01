package com.eli.ballisticspec.core.model

/** Returns the decomposed text with combining marks removed. */
fun String.stripDiacritics(): String {
    val normalized = normalizeUnicodeNfd(this)
    return buildString(normalized.length) {
        var index = 0
        while (index < normalized.length) {
            val first = normalized[index++]
            if (first.isHighSurrogate() && index < normalized.length && normalized[index].isLowSurrogate()) {
                val second = normalized[index++]
                val codePoint = 0x10000 + ((first.code - 0xD800) shl 10) + (second.code - 0xDC00)
                if (!isSupplementaryUnicodeMark(codePoint)) {
                    append(first)
                    append(second)
                }
            } else if (first.category !in combiningMarkCategories) {
                append(first)
            }
        }
    }
}

private val combiningMarkCategories = setOf(
    CharCategory.NON_SPACING_MARK,
    CharCategory.COMBINING_SPACING_MARK,
    CharCategory.ENCLOSING_MARK
)

/**
 * Comprehensive list of search keywords for each supported [AppLanguage],
 * covering:
 * 1. Countries associated with the language in English (e.g. "United States", "Spain", "Germany", "Ukraine", "Israel", "Brazil", "France", etc.)
 * 2. Country code letters (ISO 3166-1 alpha-2 and alpha-3, e.g. US, USA, ES, ESP, DE, DEU, UA, UKR, IL, ISR, BR, BRA, FR, FRA, etc.)
 * 3. Language code letters (ISO 639-1 / 639-2, e.g. en, eng, es, spa, de, deu, etc.)
 * 4. Native language and country name synonyms (e.g. España, Deutschland, Brasil, Österreich, Україна, Россия, 日本, 한국, etc.)
 */
val AppLanguage.searchKeywords: List<String>
    get() = when (this) {
        AppLanguage.SYSTEM -> listOf(
            "system", "default", "system default", "auto", "automatic", "device", "device default"
        )
        AppLanguage.ENGLISH_US -> listOf(
            "English", "English (US)", "American English", "en", "eng", "en-us", "us-en",
            "United States", "United States of America", "USA", "America", "US"
        )
        AppLanguage.ENGLISH_UK -> listOf(
            "English", "English (UK)", "British English", "en", "eng", "en-gb", "gb-en", "uk-en",
            "United Kingdom", "UK", "Great Britain", "Britain", "England", "Scotland", "Wales", "Northern Ireland",
            "GB", "GBR"
        )
        AppLanguage.SPANISH -> listOf(
            "Español", "Espanol", "Castellano", "Spanish", "es", "spa", "es-es", "es-mx",
            "España", "Espana", "México", "Mexico", "Spain", "Argentina", "Colombia", "Chile", "Peru",
            "ES", "ESP", "MX", "MEX", "AR", "ARG", "CO", "COL", "CL", "CHL", "PE", "PER"
        )
        AppLanguage.PORTUGUESE -> listOf(
            "Português", "Portugues", "Portuguese", "pt", "por", "pt-br", "pt-pt",
            "Brasil", "Portugal", "Brazil", "Angola", "Mozambique",
            "BR", "BRA", "PT", "PRT", "AO", "AGO", "MZ", "MOZ"
        )
        AppLanguage.FRENCH -> listOf(
            "Français", "Francais", "French", "fr", "fra", "fre", "fr-fr", "fr-ca",
            "France", "Belgique", "Suisse", "Belgium", "Switzerland", "Canada",
            "FR", "FRA", "BE", "BEL", "CH", "CHE", "CA", "CAN"
        )
        AppLanguage.GERMAN -> listOf(
            "Deutsch", "German", "de", "deu", "ger", "de-de", "de-at", "de-ch",
            "Deutschland", "Österreich", "Oesterreich", "Schweiz", "Germany", "Austria", "Switzerland",
            "DE", "DEU", "GER", "AT", "AUT", "CH", "CHE"
        )
        AppLanguage.ITALIAN -> listOf(
            "Italiano", "Italian", "it", "ita", "it-it",
            "Italia", "Italy", "Svizzera", "Switzerland", "San Marino",
            "IT", "ITA", "SM", "SMR", "CH", "CHE"
        )
        AppLanguage.RUSSIAN -> listOf(
            "Русский", "Russian", "russkiy", "russki", "ru", "rus", "ru-ru",
            "Россия", "Беларусь", "Казахстан", "Russia", "Belarus", "Kazakhstan",
            "RU", "RUS", "BY", "BLR", "KZ", "KAZ"
        )
        AppLanguage.JAPANESE -> listOf(
            "日本語", "Japanese", "nihon", "nippon", "nihongo", "ja", "jpn", "ja-jp",
            "日本", "Japan", "JP", "JPN"
        )
        AppLanguage.KOREAN -> listOf(
            "한국어", "Korean", "hanguk", "hangugeo", "hangul", "ko", "kor", "ko-kr",
            "한국", "대한민국", "South Korea", "Korea", "KR", "KOR"
        )
        AppLanguage.CHINESE_SIMPLIFIED -> listOf(
            "简体中文", "中文", "Chinese", "Chinese Simplified", "Mandarin",
            "zhongwen", "hanyu", "putonghua", "zh", "zho", "chi", "zh-cn", "zh-hans",
            "中国", "China", "CN", "CHN", "Singapore", "SG", "SGP"
        )
        AppLanguage.CHINESE_TRADITIONAL -> listOf(
            "繁體中文", "正體中文", "中文", "Chinese", "Chinese Traditional",
            "zh", "zho", "chi", "zh-tw", "zh-hk", "zh-hant",
            "台灣", "臺灣", "香港", "Taiwan", "Hong Kong", "TW", "TWN", "HK", "HKG"
        )
        AppLanguage.ARABIC -> listOf(
            "العربية", "عربي", "فصحى", "Arabic", "Standard Arabic", "Fus'ha", "Fusha", "arabi", "arab", "ar", "ara", "ar-sa", "ar-ae",
            "السعودية", "الإمارات", "مصر", "Saudi Arabia", "United Arab Emirates", "UAE", "Egypt",
            "SA", "SAU", "AE", "ARE", "EG", "EGY"
        )
        AppLanguage.ARABIC_EGYPT -> listOf(
            "العربية (المصرية)", "مصري", "Egyptian Arabic", "Egypt", "Masri", "Cairo",
            "ar-eg", "arz", "EG", "EGY"
        )
        AppLanguage.ARABIC_MAGHREBI -> listOf(
            "العربية (المغاربية)", "دارجة", "الدارجة", "Maghrebi Arabic", "Darija", "Morocco", "Algeria", "Tunisia", "Maghreb",
            "ar-ma", "ar-dz", "ar-tn", "ary", "arq", "MA", "MAR", "DZ", "DZA", "TN", "TUN"
        )
        AppLanguage.ARABIC_NORTH_LEVANTINE -> listOf(
            "العربية (الشامية الشمالية)", "شامي", "North Levantine Arabic", "Levantine", "Shami", "Lebanon", "Syria", "Beirut", "Damascus",
            "ar-lb", "ar-sy", "apc", "LB", "LBN", "SY", "SYR"
        )
        AppLanguage.ARABIC_SOUTH_LEVANTINE -> listOf(
            "العربية (الشامية الجنوبية)", "عربية محكية", "ערבית מדוברת", "ערבית ישראלית",
            "South Levantine Arabic", "Spoken Israeli Arabic", "Israeli Arabic", "Galilee", "Israeli", "Jordan", "Amman",
            "ar-il", "ar-jo", "ajp", "JO", "JOR"
        )
        AppLanguage.ARABIC_MESOPOTAMIAN -> listOf(
            "العربية (العراقية)", "عراقي", "Mesopotamian Arabic", "Iraqi Arabic", "Mesopotamian", "Iraq", "Baghdad",
            "ar-iq", "acm", "IQ", "IRQ"
        )
        AppLanguage.ARABIC_SUDANESE -> listOf(
            "العربية (السودانية)", "سوداني", "Sudanese Arabic", "Sudan", "Khartoum",
            "ar-sd", "apd", "SD", "SDN"
        )
        AppLanguage.HINDI -> listOf(
            "हिन्दी", "हिंदी", "Hindi", "hi", "hin", "hi-in",
            "भारत", "bharat", "hindustan", "India", "IN", "IND"
        )
        AppLanguage.INDONESIAN -> listOf(
            "Bahasa Indonesia", "Indonesian", "bahasa", "indonesia", "in", "id", "ind", "id-id", "in-id",
            "Indonesia", "ID", "IDN", "IN"
        )
        AppLanguage.TURKISH -> listOf(
            "Türkçe", "Turkce", "Turkish", "tr", "tur", "tr-tr",
            "Türkiye", "Turkiye", "Turkey", "TR", "TUR"
        )
        AppLanguage.VIETNAMESE -> listOf(
            "Tiếng Việt", "Tieng Viet", "Vietnamese", "vi", "vie", "vi-vn",
            "Việt Nam", "Viet Nam", "Vietnam", "VN", "VNM"
        )
        AppLanguage.POLISH -> listOf(
            "Polski", "Polish", "polszczyzna", "pl", "pol", "pl-pl",
            "Polska", "Poland", "PL", "POL"
        )
        AppLanguage.UKRAINIAN -> listOf(
            "Українська", "Ukrainian", "ukrayinska", "ukrayina", "uk", "ukr", "uk-ua",
            "Україна", "Ukraine", "UA", "UKR"
        )
        AppLanguage.HEBREW -> listOf(
            "עברית", "Hebrew", "ivrit", "he", "heb", "iw", "he-il",
            "ישראל", "yisrael", "Israel", "IL", "ISR", "HE", "IW"
        )
        AppLanguage.DUTCH -> listOf(
            "Nederlands", "Dutch", "Hollands", "nl", "nld", "dut", "nl-nl", "nl-be",
            "Nederland", "België", "Netherlands", "Holland", "Belgium", "NL", "NLD", "BE", "BEL"
        )
        AppLanguage.THAI -> listOf(
            "ไทย", "ภาษาไทย", "Thai", "th", "tha", "th-th",
            "ประเทศไทย", "เมืองไทย", "Thailand", "TH", "THA"
        )
        AppLanguage.SWEDISH -> listOf(
            "Svenska", "Swedish", "sv", "swe", "sv-se",
            "Sverige", "Sweden", "SE", "SWE"
        )
        AppLanguage.NORWEGIAN -> listOf(
            "Norsk", "Bokmål", "Norwegian", "nb", "no", "nor", "nob", "nb-no", "no-no",
            "Norge", "Norway", "NO", "NOR"
        )
        AppLanguage.DANISH -> listOf(
            "Dansk", "Danish", "da", "dan", "da-dk",
            "Danmark", "Denmark", "DK", "DNK"
        )
        AppLanguage.FINNISH -> listOf(
            "Suomi", "suomen kieli", "Finnish", "fi", "fin", "fi-fi",
            "Suomi", "Finland", "FI", "FIN"
        )
        AppLanguage.CZECH -> listOf(
            "Čeština", "Cestina", "Czech", "cs", "ces", "cze", "cs-cz",
            "Česko", "Cesko", "Czech Republic", "Czechia", "CZ", "CZE"
        )
        AppLanguage.GREEK -> listOf(
            "Ελληνικά", "Ellinika", "Greek", "el", "ell", "gre", "el-gr",
            "Ελλάδα", "Ellada", "Greece", "GR", "GRC"
        )
        AppLanguage.ROMANIAN -> listOf(
            "Română", "Romana", "Romanian", "ro", "ron", "rum", "ro-ro",
            "România", "Romania", "RO", "ROU"
        )
        AppLanguage.HUNGARIAN -> listOf(
            "Magyar", "Hungarian", "hu", "hun", "hu-hu",
            "Magyarország", "Hungary", "HU", "HUN"
        )
        AppLanguage.MALAY -> listOf(
            "Bahasa Melayu", "Malay", "Melayu", "ms", "msa", "may", "ms-my",
            "Malaysia", "MY", "MYS"
        )
        AppLanguage.FILIPINO -> listOf(
            "Filipino", "Tagalog", "Wikang Filipino", "fil", "tl", "tgl", "fil-ph", "tl-ph",
            "Pilipinas", "Philippines", "PH", "PHL"
        )
        AppLanguage.BENGALI -> listOf(
            "বাংলা", "Bangla", "Bengali", "bn", "ben", "bn-bd", "bn-in",
            "বাংলাদেশ", "Bangladesh", "भारत", "India", "BD", "BGD"
        )
        AppLanguage.PERSIAN -> listOf(
            "فارسی", "Persian", "Farsi", "parsi", "fa", "fas", "per", "fa-ir",
            "ایران", "Iran", "IR", "IRN"
        )
        AppLanguage.URDU -> listOf(
            "اردو", "Urdu", "ur", "urd", "ur-pk", "ur-in",
            "پاکستان", "Pakistan", "PK", "PAK", "Hindustan", "India"
        )
        AppLanguage.AFRIKAANS -> listOf(
            "Afrikaans", "af", "afr", "af-za", "af-na",
            "Suid-Afrika", "South Africa", "Namibia", "Namibië", "ZA", "ZAF", "NA", "NAM"
        )
        AppLanguage.SLOVAK -> listOf(
            "Slovenčina", "Slovencina", "Slovak", "sk", "slk", "slo", "sk-sk",
            "Slovensko", "Slovakia", "Slovak Republic", "SK", "SVK"
        )
        AppLanguage.CROATIAN -> listOf(
            "Hrvatski", "Croatian", "hr", "hrv", "cro", "hr-hr",
            "Hrvatska", "Croatia", "HR", "HRV"
        )
        AppLanguage.SERBIAN -> listOf(
            "Српски", "Srpski", "Serbian", "sr", "srp", "ser", "sr-rs",
            "Србија", "Srbija", "Serbia", "RS", "SRB"
        )
        AppLanguage.BULGARIAN -> listOf(
            "Български", "Balgarski", "Bulgarian", "bg", "bul", "bg-bg",
            "България", "Bulgaria", "BG", "BGR"
        )
        AppLanguage.SLOVENIAN -> listOf(
            "Slovenščina", "Slovenscina", "Slovenian", "Slovene", "sl", "slv", "sl-si",
            "Slovenija", "Slovenia", "SI", "SVN"
        )
        AppLanguage.LITHUANIAN -> listOf(
            "Lietuvių", "Lietuviu", "Lithuanian", "lt", "lit", "lt-lt",
            "Lietuva", "Lithuania", "LT", "LTU"
        )
        AppLanguage.LATVIAN -> listOf(
            "Latviešu", "Latviesu", "Latvian", "lv", "lav", "lv-lv",
            "Latvija", "Latvia", "LV", "LVA"
        )
        AppLanguage.ESTONIAN -> listOf(
            "Eesti", "Estonian", "et", "est", "et-ee",
            "Eesti", "Estonia", "EE", "EST"
        )
        AppLanguage.CATALAN -> listOf(
            "Català", "Catala", "Catalan", "ca", "cat", "ca-es", "ca-ad",
            "Catalunya", "Catalonia", "Andorra", "València", "Valencia", "Illes Balears", "Balearic Islands", "Spain", "España",
            "AD", "AND", "ES", "ESP"
        )
        AppLanguage.MARATHI -> listOf(
            "मराठी", "Marathi", "mr", "mar", "mr-in",
            "महाराष्ट्र", "Maharashtra", "Mumbai", "भारत", "India", "IN", "IND"
        )
        AppLanguage.TELUGU -> listOf(
            "తెలుగు", "Telugu", "te", "tel", "te-in",
            "ఆంధ్రప్రదేశ్", "Andhra Pradesh", "తెలంగాణ", "Telangana", "Hyderabad", "भारत", "India", "IN", "IND"
        )
        AppLanguage.TAMIL -> listOf(
            "தமிழ்", "Tamil", "ta", "tam", "ta-in", "ta-lk", "ta-sg", "ta-my",
            "தமிழ்நாடு", "Tamil Nadu", "Sri Lanka", "Singapore", "Malaysia", "भारत", "India", "IN", "IND", "SG", "SGP", "LK", "LKA"
        )
        AppLanguage.GUJARATI -> listOf(
            "ગુજરાતી", "Gujarati", "gu", "guj", "gu-in",
            "ગુજરાત", "Gujarat", "Ahmedabad", "भारत", "India", "IN", "IND"
        )
        AppLanguage.KANNADA -> listOf(
            "ಕನ್ನಡ", "Kannada", "kn", "kan", "kn-in",
            "ಕರ್ನಾಟಕ", "Karnataka", "Bengaluru", "Bangalore", "भारत", "India", "IN", "IND"
        )
        AppLanguage.PUNJABI -> listOf(
            "ਪੰਜਾਬੀ", "Punjabi", "Panjabi", "pa", "pan", "pa-in", "pa-pk",
            "ਪੰਜਾਬ", "Punjab", "भारत", "India", "Pakistan", "IN", "IND", "PK", "PAK"
        )
        AppLanguage.MALAYALAM -> listOf(
            "മലയാളം", "Malayalam", "ml", "mal", "ml-in",
            "കേരളം", "Kerala", "भारत", "India", "IN", "IND"
        )
        AppLanguage.SWAHILI -> listOf(
            "Kiswahili", "Swahili", "sw", "swa", "sw-ke", "sw-tz", "sw-ug",
            "Kenya", "Tanzania", "Uganda", "Rwanda", "KE", "KEN", "TZ", "TZA", "UG", "UGA"
        )
        AppLanguage.KAZAKH -> listOf(
            "Қазақша", "Qazaqsha", "Kazakh", "kk", "kaz", "kk-kz",
            "Қазақстан", "Kazakhstan", "KZ", "KAZ"
        )
        AppLanguage.BURMESE -> listOf(
            "မြန်မာစာ", "Myanmar", "Burmese", "Burma", "my", "mya", "bur", "my-mm",
            "ပြည်ထောင်စု သမ္မတ မြန်မာနိုင်ငံတော်", "MM", "MMR"
        )
        AppLanguage.UZBEK -> listOf(
            "Oʻzbekcha", "O'zbek", "Ozbek", "Uzbek", "uz", "uzb", "uz-uz",
            "Oʻzbekiston", "Uzbekistan", "UZ", "UZB"
        )
        AppLanguage.AMHARIC -> listOf(
            "አማርኛ", "Amharic", "Amarigna", "am", "amh", "am-et",
            "ኢትዮጵያ", "Ethiopia", "ET", "ETH"
        )
        AppLanguage.NEPALI -> listOf(
            "नेपाली", "Nepali", "Nepalese", "ne", "nep", "ne-np",
            "नेपाल", "Nepal", "Kathmandu", "NP", "NPL"
        )
        AppLanguage.SINHALA -> listOf(
            "සිංහල", "Sinhala", "Sinhalese", "si", "sin", "si-lk",
            "ශ්‍රී ලංකා", "Sri Lanka", "LK", "LKA"
        )
        AppLanguage.KHMER -> listOf(
            "ភាសាខ្មែរ", "Khmer", "Cambodian", "km", "khm", "km-kh",
            "កម្ពុជា", "Cambodia", "KH", "KHM"
        )
        AppLanguage.AZERBAIJANI -> listOf(
            "Azərbaycan", "Azerbaijani", "Azeri", "az", "aze", "az-az",
            "Azərbaycan Respublikası", "Azerbaijan", "Baku", "AZ", "AZE"
        )
        AppLanguage.BELARUSIAN -> listOf(
            "Беларуская", "Belarusian", "Belorussian", "Bielarus", "be", "bel", "be-by",
            "Беларусь", "Belarus", "Minsk", "BY", "BLR"
        )
        AppLanguage.GEORGIAN -> listOf(
            "ქართული", "Georgian", "Kartuli", "ka", "kat", "geo", "ka-ge",
            "საქართველო", "Georgia", "Tbilisi", "GE", "GEO"
        )
        AppLanguage.ARMENIAN -> listOf(
            "Հայերեն", "Armenian", "Hayeren", "hy", "hye", "arm", "hy-am",
            "Հայաստան", "Armenia", "Yerevan", "AM", "ARM"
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
