package com.eli.ballisticspec.domain.usecase

import kotlinx.coroutines.CoroutineDispatcher

internal expect val portableIoDispatcher: CoroutineDispatcher

internal expect class WeakRef<T : Any>(referred: T) {
    fun get(): T?
}

internal expect class DomainReentrantLock() {
    fun lock()
    fun unlock()
}

internal inline fun <R> DomainReentrantLock.withDomainLock(block: () -> R): R {
    lock()
    return try {
        block()
    } finally {
        unlock()
    }
}
