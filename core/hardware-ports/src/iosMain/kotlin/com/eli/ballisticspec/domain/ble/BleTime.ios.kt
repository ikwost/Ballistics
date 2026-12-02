package com.eli.ballisticspec.domain.ble

import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

internal actual fun currentBleTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
