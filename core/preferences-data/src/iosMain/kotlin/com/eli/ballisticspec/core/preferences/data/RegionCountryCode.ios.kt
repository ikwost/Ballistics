package com.eli.ballisticspec.core.preferences.data

import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale

actual fun currentRegionCountryCode(): String = NSLocale.currentLocale.countryCode ?: ""
