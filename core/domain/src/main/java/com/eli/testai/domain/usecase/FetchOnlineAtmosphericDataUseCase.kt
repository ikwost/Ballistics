package com.eli.testai.domain.usecase

import com.eli.testai.core.model.AtmosphericConditions
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.domain.repository.WeatherRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Opportunistically fetches current atmospheric conditions via WeatherRepository.
 */
class FetchOnlineAtmosphericDataUseCase(
    private val weatherRepository: WeatherRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend operator fun invoke(
        latitude: Double,
        longitude: Double
    ): Result<AtmosphericConditions, DataError.Network> = withContext(ioDispatcher) {
        weatherRepository.fetchCurrentAtmosphericData(latitude, longitude)
    }
}
