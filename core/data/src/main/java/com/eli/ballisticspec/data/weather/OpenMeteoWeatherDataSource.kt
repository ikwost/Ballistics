package com.eli.ballisticspec.data.weather

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.OpenMeteoWeatherResponse
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * WeatherRepository implementation using the free, keyless Open-Meteo REST API.
 */
class OpenMeteoWeatherDataSource(
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : WeatherRepository {

    override suspend fun fetchCurrentAtmosphericData(
        latitude: Double,
        longitude: Double
    ): Result<AtmosphericConditions, DataError.Network> = withContext(ioDispatcher) {
        if (!latitude.isFinite() || !longitude.isFinite() || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            return@withContext Result.Error(DataError.Network.UNKNOWN)
        }
        val urlString = "https://api.open-meteo.com/v1/forecast?" +
                "latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m"

        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "BallisticSpec-Android/1.0")
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext Result.Error(DataError.Network.SERVER_ERROR)
            }

            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            val responseText = reader.use { it.readText() }

            val response = json.decodeFromString<OpenMeteoWeatherResponse>(responseText)
            val current = response.current ?: return@withContext Result.Error(DataError.Network.SERVER_ERROR)

            val p = current.surfacePressureHpa ?: 1013.25f
            val t = current.temperatureCelsius ?: 15.0f
            val h = current.relativeHumidity ?: 50.0f

            val atmosphere = SniperBallisticsSolver.computeAtmosphere(
                stationPressureHpa = p,
                temperatureCelsius = t,
                relativeHumidityPercent = h
            )

            Result.Success(atmosphere)
        } catch (_: SocketTimeoutException) {
            Result.Error(DataError.Network.TIMEOUT)
        } catch (_: UnknownHostException) {
            Result.Error(DataError.Network.NO_INTERNET)
        } catch (_: Exception) {
            Result.Error(DataError.Network.UNKNOWN)
        } finally {
            connection?.disconnect()
        }
    }
}
