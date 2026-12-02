package com.eli.ballisticspec.core.network

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.test.runTest
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertEquals

class WeatherHttpClientAndroidErrorTest {
    @Test
    fun mapsAndroidSocketTimeoutAndUnknownHostExceptions() = runTest {
        val failures = ArrayDeque<Throwable>(
            listOf(
                SocketTimeoutException("read timed out"),
                UnknownHostException("offline.invalid"),
                ConnectException("connection refused"),
                IllegalStateException("unexpected failure")
            )
        )

        HttpClient(MockEngine) {
            engine {
                addHandler {
                    throw failures.removeFirst()
                }
            }
        }.use { httpClient ->
            val client = WeatherHttpClient(httpClient)
            assertEquals(Result.Error(DataError.Network.TIMEOUT), client.fetchCurrentWeather(45.0, 10.0))
            assertEquals(Result.Error(DataError.Network.NO_INTERNET), client.fetchCurrentWeather(45.0, 10.0))
            assertEquals(Result.Error(DataError.Network.NO_INTERNET), client.fetchCurrentWeather(45.0, 10.0))
            assertEquals(Result.Error(DataError.Network.UNKNOWN), client.fetchCurrentWeather(45.0, 10.0))
        }
    }
}
