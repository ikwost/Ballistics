package com.eli.ballisticspec.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout

internal const val REQUEST_TIMEOUT_MILLIS = 8_000L

/** Returns a platform HTTP client whose lifetime is owned by its caller. */
expect fun createTransportClient(): HttpClient

internal fun HttpClientConfig<*>.configureTransportTimeouts() {
    install(HttpTimeout) {
        requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
        connectTimeoutMillis = 4_000
        socketTimeoutMillis = 4_000
    }
}
