package com.eli.ballisticspec.core.model

import platform.Foundation.NSCharacterSet
import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCanonicalMapping

@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun normalizeUnicodeNfd(value: String): String =
    (value as NSString).decomposedStringWithCanonicalMapping

internal actual fun isSupplementaryUnicodeMark(codePoint: Int): Boolean =
    NSCharacterSet.nonBaseCharacterSet.longCharacterIsMember(codePoint.toUInt())
