package com.eli.ballisticspec.core.model

import platform.Foundation.NSDate
import platform.Foundation.NSUUID
import platform.Foundation.timeIntervalSince1970

actual fun portableCurrentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun portableRandomUuid(): String = NSUUID().UUIDString.lowercase()
