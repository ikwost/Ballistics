package com.eli.ballisticspec.core.database

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSRecursiveLock

internal actual val databaseIoDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO

internal actual class DatabaseReentrantLock actual constructor() {
    private val delegate = NSRecursiveLock()

    actual fun lock() {
        delegate.lock()
    }

    actual fun unlock() {
        delegate.unlock()
    }
}
