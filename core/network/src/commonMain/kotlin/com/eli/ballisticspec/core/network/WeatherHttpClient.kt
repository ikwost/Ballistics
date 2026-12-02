package com.eli.ballisticspec.core.network

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import io.ktor.client.HttpClient
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
data class WeatherForecastPayload(
    val latitude: Double,
    val longitude: Double,
    val elevation: Double? = null,
    val current: CurrentWeatherSnapshotDto? = null
)

@Serializable
data class CurrentWeatherSnapshotDto(
    @SerialName("temperature_2m")
    val temperatureCelsius: Float? = null,
    @SerialName("relative_humidity_2m")
    val relativeHumidity: Float? = null,
    @SerialName("surface_pressure")
    val surfacePressureHpa: Float? = null,
    @SerialName("wind_speed_10m")
    val windSpeedKmh: Float? = null,
    @SerialName("wind_direction_10m")
    val windDirectionDegrees: Float? = null
)

internal expect fun classifyPlatformTransportError(throwable: Throwable): DataError.Network?

fun classifyTransportError(throwable: Throwable): DataError.Network = when (throwable) {
    is HttpRequestTimeoutException,
    is ConnectTimeoutException,
    is SocketTimeoutException -> DataError.Network.TIMEOUT
    is SerializationException -> DataError.Network.SERVER_ERROR
    else -> classifyPlatformTransportError(throwable) ?: DataError.Network.UNKNOWN
}

/**
 * Pure KMP HTTP/JSON weather client returning raw decoded meteorology DTOs and typed network errors.
 */
class WeatherHttpClient(
    private val httpClient: HttpClient,
    private val baseUrl: String = DEFAULT_FORECAST_URL,
    private val json: Json = defaultJson
) {
    suspend fun fetchCurrentWeather(
        latitude: Double,
        longitude: Double
    ): Result<CurrentWeatherSnapshotDto, DataError.Network> {
        if (!latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            return Result.Error(DataError.Network.UNKNOWN)
        }

        return try {
            val response = httpClient.get(baseUrl) {
                parameter("latitude", latitude)
                parameter("longitude", longitude)
                parameter(
                    "current",
                    "temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,wind_direction_10m"
                )
                header(HttpHeaders.Accept, "application/json")
            }
            if (!response.status.isSuccess()) {
                return Result.Error(DataError.Network.SERVER_ERROR)
            }
            val payload = json.decodeFromString<WeatherForecastPayload>(response.bodyAsText())
            val current = payload.current ?: return Result.Error(DataError.Network.SERVER_ERROR)
            Result.Success(current)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            Result.Error(classifyTransportError(failure))
        }
    }

    companion object {
        const val DEFAULT_FORECAST_URL = "https://api.open-meteo.com/v1/forecast"

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}
