package com.eli.ballisticspec.core.network

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal actual val networkIoDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO
