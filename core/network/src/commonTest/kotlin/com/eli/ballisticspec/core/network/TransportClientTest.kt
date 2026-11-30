package com.eli.ballisticspec.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

class TransportClientTest {
    @Test
    fun propagatesCallerCancellationToTheMockRequest() = runTest {
        val started = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    started.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        stopped.complete(Unit)
                    }
                }
            }
            configureTransportTimeouts()
        }.use { client ->
            val request = launch { client.get("https://example.invalid/cancellation") }
            started.await()
            request.cancelAndJoin()
            stopped.await()
        }
    }

    @Test
    fun boundsMockRequestsWithTheSharedRequestTimeoutPlugin() = runTest {
        HttpClient(MockEngine) {
            engine { addHandler { awaitCancellation() } }
            configureTransportTimeouts()
        }.use { client ->
            assertFailsWith<HttpRequestTimeoutException> {
                client.get("https://example.invalid/timeout") {
                    // Use the same plugin with a shorter request timeout to keep the test fast.
                    timeout { requestTimeoutMillis = 50 }
                }
            }
        }
    }
}
