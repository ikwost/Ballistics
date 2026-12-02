package com.eli.ballisticspec.core.model

import java.text.Normalizer

internal actual fun normalizeUnicodeNfd(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)

internal actual fun isSupplementaryUnicodeMark(codePoint: Int): Boolean =
    when (Character.getType(codePoint)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }
