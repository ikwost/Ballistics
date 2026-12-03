package com.eli.ballisticspec.data.di

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.WeatherRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [NetworkBindings::class],
)
internal interface TestNetworkGraph {
    val json: Json
    val weatherRepository: WeatherRepository

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides @IoDispatcher ioDispatcher: CoroutineDispatcher,
        ): TestNetworkGraph
    }
}

class NetworkBindingsMetroTest {
    @Serializable
    private data class ProbePayload(val value: Int)

    @Test
    fun networkBindingsProvideSingletonJsonAndLazyWeatherRepository() = runTest {
        val graph = createGraphFactory<TestNetworkGraph.Factory>()
            .create(ioDispatcher = Dispatchers.Unconfined)

        assertSame(graph.json, graph.json)
        assertSame(graph.weatherRepository, graph.weatherRepository)
        assertIs<OpenMeteoWeatherDataSource>(graph.weatherRepository)

        val decoded = graph.json.decodeFromString(
            ProbePayload.serializer(),
            """{"value":42,"ignored":true}""",
        )
        assertEquals(42, decoded.value)

        val invalidCoordinates = graph.weatherRepository.fetchCurrentAtmosphericData(
            latitude = 95.0,
            longitude = 0.0,
        )
        assertEquals(Result.Error(DataError.Network.UNKNOWN), invalidCoordinates)
    }
}
