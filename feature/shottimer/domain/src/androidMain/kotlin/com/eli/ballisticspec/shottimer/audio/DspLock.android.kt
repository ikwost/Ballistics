package com.eli.ballisticspec.shottimer.audio

import java.util.concurrent.locks.ReentrantLock

internal actual class DspReentrantLock {
    private val lock = ReentrantLock()

    actual fun lock() {
        lock.lock()
    }

    actual fun unlock() {
        lock.unlock()
    }
}
