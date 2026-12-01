package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.WeatherRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Opportunistically fetches current atmospheric conditions via WeatherRepository.
 */
class FetchOnlineAtmosphericDataUseCase(
    private val weatherRepository: WeatherRepository,
    private val ioDispatcher: CoroutineDispatcher = portableIoDispatcher
) {
    suspend operator fun invoke(
        latitude: Double,
        longitude: Double
    ): Result<AtmosphericConditions, DataError.Network> = withContext(ioDispatcher) {
        weatherRepository.fetchCurrentAtmosphericData(latitude, longitude)
    }
}
