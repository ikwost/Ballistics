package com.eli.ballisticspec.core.preferences.data

import java.util.Locale

actual fun currentRegionCountryCode(): String = Locale.getDefault().country
