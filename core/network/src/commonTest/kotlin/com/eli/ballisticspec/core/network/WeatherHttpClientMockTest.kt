package com.eli.ballisticspec.core.network

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeatherHttpClientMockTest {
    @Test
    fun decodesSyntheticWeatherJsonAndIgnoresUnknownFields() = runTest {
        var capturedPath = ""
        var capturedLat = ""
        var capturedLon = ""
        var capturedCurrent = ""
        var capturedAccept = ""

        val engine = MockEngine { request ->
            capturedPath = request.url.encodedPath
            capturedLat = request.url.parameters["latitude"].orEmpty()
            capturedLon = request.url.parameters["longitude"].orEmpty()
            capturedCurrent = request.url.parameters["current"].orEmpty()
            capturedAccept = request.headers[HttpHeaders.Accept].orEmpty()
            respond(
                content = """
                    {
                      "latitude": 52.52,
                      "longitude": 13.41,
                      "elevation": 38.0,
                      "source_tag": "synthetic-fixture",
                      "current": {
                        "time": "2026-10-01T12:00",
                        "interval": 900,
                        "temperature_2m": 18.5,
                        "relative_humidity_2m": 62.0,
                        "surface_pressure": 1009.4,
                        "wind_speed_10m": 14.2,
                        "wind_direction_10m": null
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        HttpClient(engine) {
            configureTransportTimeouts()
        }.use { httpClient ->
            val client = WeatherHttpClient(httpClient)
            val result = client.fetchCurrentWeather(latitude = 52.52, longitude = 13.41)

            assertEquals("/v1/forecast", capturedPath)
            assertEquals("52.52", capturedLat)
            assertEquals("13.41", capturedLon)
            assertEquals(
                "temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m",
                capturedCurrent
            )
            assertEquals("application/json", capturedAccept)

            val success = assertIs<Result.Success<CurrentWeatherSnapshotDto>>(result)
            assertEquals(18.5f, success.data.temperatureCelsius ?: 0f, 0.001f)
            assertEquals(62.0f, success.data.relativeHumidity ?: 0f, 0.001f)
            assertEquals(1009.4f, success.data.surfacePressureHpa ?: 0f, 0.001f)
            assertEquals(14.2f, success.data.windSpeedKmh ?: 0f, 0.001f)
            assertNull(success.data.windDirectionDegrees)
        }
    }

    @Test
    fun mapsInvalidCoordinatesHttpErrorsMalformedJsonMissingCurrentAndTimeouts() = runTest {
        var networkCalls = 0
        val invalidCoordClient = WeatherHttpClient(
            HttpClient(MockEngine) {
                engine {
                    addHandler {
                        networkCalls++
                        respond("{}", HttpStatusCode.OK)
                    }
                }
            }
        )
        listOf(
            999.0 to 10.0,
            Double.NaN to 10.0,
            -90.1 to 0.0,
            0.0 to 180.1
        ).forEach { (lat, lon) ->
            val result = invalidCoordClient.fetchCurrentWeather(lat, lon)
            assertEquals(Result.Error(DataError.Network.UNKNOWN), result)
        }
        assertEquals(0, networkCalls)

        val responses = ArrayDeque(
            listOf(
                HttpStatusCode.ServiceUnavailable to "unavailable",
                HttpStatusCode.NotFound to "missing",
                HttpStatusCode.OK to "{truncated",
                HttpStatusCode.OK to """{"latitude":10.0,"longitude":20.0}"""
            )
        )
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    val (status, body) = responses.removeFirst()
                    respond(
                        content = body,
                        status = status,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
            }
        }.use { httpClient ->
            val client = WeatherHttpClient(httpClient)
            repeat(4) {
                assertEquals(
                    Result.Error(DataError.Network.SERVER_ERROR),
                    client.fetchCurrentWeather(10.0, 20.0)
                )
            }
        }

        HttpClient(MockEngine) {
            engine { addHandler { awaitCancellation() } }
            install(HttpTimeout) {
                requestTimeoutMillis = 50
            }
        }.use { timeoutHttpClient ->
            val timeoutClient = WeatherHttpClient(timeoutHttpClient)
            assertEquals(
                Result.Error(DataError.Network.TIMEOUT),
                timeoutClient.fetchCurrentWeather(10.0, 20.0)
            )
        }
    }

    @Test
    fun rethrowsCallerCancellationWithoutMappingToNetworkError() = runTest {
        val started = CompletableDeferred<Unit>()
        val handlerCancelled = CompletableDeferred<Unit>()
        var returnedOutcome = false

        HttpClient(MockEngine) {
            engine {
                addHandler {
                    started.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        handlerCancelled.complete(Unit)
                    }
                }
            }
            configureTransportTimeouts()
        }.use { httpClient ->
            val client = WeatherHttpClient(httpClient)
            var capturedCancellation: CancellationException? = null
            val job = launch {
                try {
                    client.fetchCurrentWeather(40.0, -75.0)
                    returnedOutcome = true
                } catch (cancelled: CancellationException) {
                    capturedCancellation = cancelled
                    throw cancelled
                }
            }
            started.await()
            job.cancelAndJoin()
            handlerCancelled.await()
            assertTrue(!returnedOutcome)
            assertTrue(capturedCancellation != null)
        }
    }
}
