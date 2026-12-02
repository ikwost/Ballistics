package com.eli.ballisticspec.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

actual fun createTransportClient(): HttpClient = HttpClient(Darwin) {
    configureTransportTimeouts()
    engine {
        configureRequest { setTimeoutInterval(REQUEST_TIMEOUT_MILLIS / 1_000.0) }
    }
}
