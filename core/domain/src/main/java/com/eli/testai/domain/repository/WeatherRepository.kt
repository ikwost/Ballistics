package com.eli.testai.domain.repository

import com.eli.testai.core.model.AtmosphericConditions
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result

/**
 * Domain boundary contract for opportunistic online weather fetching.
 */
interface WeatherRepository {
    suspend fun fetchCurrentAtmosphericData(
        latitude: Double,
        longitude: Double
    ): Result<AtmosphericConditions, DataError.Network>
}
