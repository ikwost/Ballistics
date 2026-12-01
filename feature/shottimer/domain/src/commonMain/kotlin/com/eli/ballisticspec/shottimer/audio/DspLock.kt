package com.eli.ballisticspec.shottimer.audio

internal expect class DspReentrantLock() {
    fun lock()
    fun unlock()
}

internal inline fun <R> DspReentrantLock.withLock(block: () -> R): R {
    lock()
    return try {
        block()
    } finally {
        unlock()
    }
}
