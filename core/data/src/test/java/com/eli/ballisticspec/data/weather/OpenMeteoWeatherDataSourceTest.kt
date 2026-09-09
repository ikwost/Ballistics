package com.eli.ballisticspec.data.weather

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.OpenMeteoWeatherResponse
import com.eli.ballisticspec.core.model.Result
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoWeatherDataSourceTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `deserializes Open-Meteo JSON payload accurately`() {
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
    fun `fetchCurrentAtmosphericData handles invalid or unreachable host gracefully with Result Error`() = runTest {
        val dataSource = OpenMeteoWeatherDataSource()

        val result = dataSource.fetchCurrentAtmosphericData(999.0, 999.0)

        assertTrue(result is Result.Error<*>)
        val error = (result as Result.Error<*>).error
        assertTrue(error is DataError.Network)
    }
}
