package com.eli.ballisticspec.shottimer.audio

import platform.Foundation.NSRecursiveLock

internal actual class DspReentrantLock {
    private val lock = NSRecursiveLock()

    actual fun lock() {
        lock.lock()
    }

    actual fun unlock() {
        lock.unlock()
    }
}
