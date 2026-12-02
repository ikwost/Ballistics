package com.eli.ballisticspec.core.database

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.locks.ReentrantLock

internal actual val databaseIoDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO

internal actual class DatabaseReentrantLock actual constructor() {
    private val delegate = ReentrantLock()

    actual fun lock() {
        delegate.lock()
    }

    actual fun unlock() {
        delegate.unlock()
    }
}
