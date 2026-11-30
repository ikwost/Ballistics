package com.eli.ballisticspec.core.model

/** Profile keys use canonical Unicode normalization and ROOT lowercase, not full case folding. */
object ProfileTitlePolicy {
    const val MAX_LENGTH = 50
    fun isValid(title: String): Boolean = title.length <= MAX_LENGTH && title.trim().isNotEmpty()
    fun key(title: String): String = normalizeUnicodeNfc(normalizeUnicodeNfc(title.trim()).lowercase())
}
