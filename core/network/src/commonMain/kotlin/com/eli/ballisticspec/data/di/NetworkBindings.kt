package com.eli.ballisticspec.data.di

import com.eli.ballisticspec.core.network.WeatherHttpClient
import com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.WeatherRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.json.Json

@BindingContainer
object NetworkBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideJson(): Json = WeatherHttpClient.defaultJson

    @SingleIn(AppScope::class)
    @Provides
    fun provideWeatherRepository(
        json: Json,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): WeatherRepository = OpenMeteoWeatherDataSource(
        json = json,
        ioDispatcher = ioDispatcher,
    )
}
