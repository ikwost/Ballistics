package com.eli.ballisticspec.domain.usecase

import java.lang.ref.WeakReference
import java.util.concurrent.locks.ReentrantLock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val portableIoDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO

internal actual class WeakRef<T : Any> actual constructor(referred: T) {
    private val ref = WeakReference(referred)

    actual fun get(): T? = ref.get()
}

internal actual class DomainReentrantLock actual constructor() {
    private val lock = ReentrantLock()

    actual fun lock() {
        lock.lock()
    }

    actual fun unlock() {
        lock.unlock()
    }
}
