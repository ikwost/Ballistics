package com.eli.ballisticspec.data.weather

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.OpenMeteoWeatherResponse
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpenMeteoWeatherDataSourceTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun deserializesOpenMeteoJsonPayloadAccurately() {
        val sampleJson = """
            {
                "latitude": 38.8951,
                "longitude": -77.0364,
                "elevation": 18.0,
                "current": {
                    "time": "2026-09-03T04:00",
                    "interval": 900,
                    "temperature_2m": 22.4,
                    "relative_humidity_2m": 58.0,
                    "surface_pressure": 1012.8,
                    "wind_speed_10m": 12.5,
                    "wind_direction_10m": 270.0
                }
            }
        """.trimIndent()

        val response = json.decodeFromString<OpenMeteoWeatherResponse>(sampleJson)

        assertNotNull(response.current)
        val current = response.current!!
        assertEquals(22.4f, current.temperatureCelsius ?: 0f, 0.01f)
        assertEquals(58.0f, current.relativeHumidity ?: 0f, 0.01f)
        assertEquals(1012.8f, current.surfacePressureHpa ?: 0f, 0.01f)
        assertEquals(12.5f, current.windSpeedKmh ?: 0f, 0.01f)
        assertEquals(270.0f, current.windDirectionDegrees ?: 0f, 0.01f)
    }

    @Test
    fun fetchCurrentAtmosphericDataRejectsInvalidCoordinatesWithoutTouchingNetwork() = runTest {
        var calls = 0
        val dispatcher = StandardTestDispatcher(testScheduler)
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    calls++
                    respond("{}", HttpStatusCode.OK)
                }
            }
        }.use { httpClient ->
            val dataSource = OpenMeteoWeatherDataSource(ioDispatcher = dispatcher, httpClient = httpClient)
            val result = dataSource.fetchCurrentAtmosphericData(999.0, 999.0)
            assertEquals(Result.Error(DataError.Network.UNKNOWN), result)
            assertEquals(0, calls)
        }
    }

    @Test
    fun fetchCurrentAtmosphericDataComputesAtmosphereAndFallsBackToIsaDefaults() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val responses = ArrayDeque(
            listOf(
                """{"latitude":31.7683,"longitude":35.2137,"current":{"temperature_2m":22.4,"relative_humidity_2m":58.0,"surface_pressure":1012.8}}""",
                """{"latitude":31.7683,"longitude":35.2137,"current":{}}"""
            )
        )
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    respond(
                        content = responses.removeFirst(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
            }
        }.use { httpClient ->
            val dataSource = OpenMeteoWeatherDataSource(ioDispatcher = dispatcher, httpClient = httpClient)

            val fullResult = dataSource.fetchCurrentAtmosphericData(31.7683, 35.2137)
            assertTrue(fullResult is Result.Success)
            assertEquals(
                SniperBallisticsSolver.computeAtmosphere(
                    stationPressureHpa = 1012.8f,
                    temperatureCelsius = 22.4f,
                    relativeHumidityPercent = 58.0f
                ),
                fullResult.data
            )

            val isaFallbackResult = dataSource.fetchCurrentAtmosphericData(31.7683, 35.2137)
            assertTrue(isaFallbackResult is Result.Success)
            assertEquals(
                SniperBallisticsSolver.computeAtmosphere(
                    stationPressureHpa = 1013.25f,
                    temperatureCelsius = 15.0f,
                    relativeHumidityPercent = 50.0f
                ),
                isaFallbackResult.data
            )
        }
    }

    @Test
    fun fetchCurrentAtmosphericDataMapsServerErrorsMalformedJsonAndTimeouts() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val responses = ArrayDeque(
            listOf(
                HttpStatusCode.ServiceUnavailable to "down",
                HttpStatusCode.OK to "{broken",
                HttpStatusCode.OK to """{"latitude":10.0,"longitude":20.0}"""
            )
        )
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    val (status, body) = responses.removeFirst()
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            }
        }.use { httpClient ->
            val dataSource = OpenMeteoWeatherDataSource(ioDispatcher = dispatcher, httpClient = httpClient)
            repeat(3) {
                assertEquals(
                    Result.Error(DataError.Network.SERVER_ERROR),
                    dataSource.fetchCurrentAtmosphericData(31.7683, 35.2137)
                )
            }
        }

        HttpClient(MockEngine) {
            engine { addHandler { awaitCancellation() } }
            install(HttpTimeout) { requestTimeoutMillis = 50 }
        }.use { timeoutClient ->
            val dataSource = OpenMeteoWeatherDataSource(ioDispatcher = dispatcher, httpClient = timeoutClient)
            assertEquals(
                Result.Error(DataError.Network.TIMEOUT),
                dataSource.fetchCurrentAtmosphericData(31.7683, 35.2137)
            )
        }
    }

    @Test
    fun fetchCurrentAtmosphericDataRethrowsCallerCancellation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val started = CompletableDeferred<Unit>()
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    started.complete(Unit)
                    awaitCancellation()
                }
            }
        }.use { httpClient ->
            val dataSource = OpenMeteoWeatherDataSource(ioDispatcher = dispatcher, httpClient = httpClient)
            var captured: CancellationException? = null
            val job = launch {
                try {
                    dataSource.fetchCurrentAtmosphericData(31.7683, 35.2137)
                } catch (cancelled: CancellationException) {
                    captured = cancelled
                    throw cancelled
                }
            }
            started.await()
            job.cancelAndJoin()
            assertNotNull(captured)
        }
    }
}
