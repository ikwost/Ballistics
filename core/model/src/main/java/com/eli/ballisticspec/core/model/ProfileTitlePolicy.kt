package com.eli.ballisticspec.core.model

import java.text.Normalizer
import java.util.Locale

/** Profile keys use canonical Unicode normalization and ROOT lowercase, not full case folding. */
object ProfileTitlePolicy {
    const val MAX_LENGTH = 50
    fun isValid(title: String): Boolean = title.length <= MAX_LENGTH && title.trim().isNotEmpty()
    fun key(title: String): String = Normalizer.normalize(
        Normalizer.normalize(title.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT),
        Normalizer.Form.NFC
    )
}
