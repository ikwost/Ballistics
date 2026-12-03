package com.eli.ballisticspec.data.weather

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.network.WeatherHttpClient
import com.eli.ballisticspec.core.network.createTransportClient
import com.eli.ballisticspec.core.network.networkIoDispatcher
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * WeatherRepository implementation using the free, keyless Open-Meteo REST API over Ktor.
 */
class OpenMeteoWeatherDataSource(
    private val json: Json = WeatherHttpClient.defaultJson,
    private val ioDispatcher: CoroutineDispatcher = networkIoDispatcher,
    private val baseUrl: String = WeatherHttpClient.DEFAULT_FORECAST_URL,
    private val httpClient: HttpClient? = null
) : WeatherRepository {

    // Lazy creation preserves zero network/client activity when Metro resolves this singleton.
    private val lazyTransportClient: Lazy<HttpClient> = lazy { createTransportClient() }

    override suspend fun fetchCurrentAtmosphericData(
        latitude: Double,
        longitude: Double
    ): Result<AtmosphericConditions, DataError.Network> = withContext(ioDispatcher) {
        if (!latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            return@withContext Result.Error(DataError.Network.UNKNOWN)
        }

        val client = WeatherHttpClient(
            httpClient = httpClient ?: lazyTransportClient.value,
            baseUrl = baseUrl,
            json = json
        )
        when (val response = client.fetchCurrentWeather(latitude, longitude)) {
            is Result.Error -> Result.Error(response.error)
            is Result.Success -> {
                val current = response.data
                val p = current.surfacePressureHpa ?: 1013.25f
                val t = current.temperatureCelsius ?: 15.0f
                val h = current.relativeHumidity ?: 50.0f
                val atmosphere = SniperBallisticsSolver.computeAtmosphere(
                    stationPressureHpa = p,
                    temperatureCelsius = t,
                    relativeHumidityPercent = h
                )
                Result.Success(atmosphere)
            }
        }
    }
}
