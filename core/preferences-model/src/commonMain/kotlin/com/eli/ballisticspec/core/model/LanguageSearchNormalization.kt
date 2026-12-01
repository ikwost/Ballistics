package com.eli.ballisticspec.core.model

internal expect fun normalizeUnicodeNfd(value: String): String

internal expect fun isSupplementaryUnicodeMark(codePoint: Int): Boolean
