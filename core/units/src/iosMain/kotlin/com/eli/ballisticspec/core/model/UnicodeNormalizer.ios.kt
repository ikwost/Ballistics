package com.eli.ballisticspec.core.model

import platform.Foundation.NSString
import platform.Foundation.precomposedStringWithCanonicalMapping

@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun normalizeUnicodeNfc(input: String): String =
    (input as NSString).precomposedStringWithCanonicalMapping
