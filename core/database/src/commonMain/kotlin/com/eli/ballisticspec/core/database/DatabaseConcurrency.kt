package com.eli.ballisticspec.core.database

import kotlinx.coroutines.CoroutineDispatcher

internal expect val databaseIoDispatcher: CoroutineDispatcher

internal expect class DatabaseReentrantLock() {
    fun lock()
    fun unlock()
}

internal inline fun <R> DatabaseReentrantLock.withDatabaseLock(block: () -> R): R {
    lock()
    return try {
        block()
    } finally {
        unlock()
    }
}
