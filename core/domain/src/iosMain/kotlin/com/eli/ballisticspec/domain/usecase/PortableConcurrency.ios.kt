package com.eli.ballisticspec.domain.usecase

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSRecursiveLock

internal actual val portableIoDispatcher: CoroutineDispatcher
    get() = Dispatchers.IO

@OptIn(ExperimentalNativeApi::class)
internal actual class WeakRef<T : Any> actual constructor(referred: T) {
    private val ref = WeakReference(referred)

    actual fun get(): T? = ref.get()
}

internal actual class DomainReentrantLock actual constructor() {
    private val lock = NSRecursiveLock()

    actual fun lock() {
        lock.lock()
    }

    actual fun unlock() {
        lock.unlock()
    }
}
