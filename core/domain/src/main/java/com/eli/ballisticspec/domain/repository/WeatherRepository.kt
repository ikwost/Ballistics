package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result

/**
 * Domain boundary contract for opportunistic online weather fetching.
 */
interface WeatherRepository {
    suspend fun fetchCurrentAtmosphericData(
        latitude: Double,
        longitude: Double
    ): Result<AtmosphericConditions, DataError.Network>
}
