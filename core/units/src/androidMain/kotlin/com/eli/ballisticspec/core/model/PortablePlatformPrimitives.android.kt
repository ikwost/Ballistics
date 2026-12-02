package com.eli.ballisticspec.core.model

import java.util.UUID

actual fun portableCurrentTimeMillis(): Long = System.currentTimeMillis()

actual fun portableRandomUuid(): String = UUID.randomUUID().toString()
