package com.eli.ballisticspec.core.model

import java.text.Normalizer

internal actual fun normalizeUnicodeNfc(input: String): String =
    Normalizer.normalize(input, Normalizer.Form.NFC)
