package com.eli.ballisticspec

import android.app.Application
import com.eli.ballisticspec.core.ui.ImageAcquisitionDependenciesProvider
import com.eli.ballisticspec.di.AndroidAppGraph
import com.eli.ballisticspec.di.AndroidAppGraphProvider
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.shottimer.service.ShotTimerServiceDependencies
import com.eli.ballisticspec.shottimer.service.ShotTimerServiceDependenciesProvider
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BallisticSpecApplication :
    Application(),
    AndroidAppGraphProvider,
    ShotTimerServiceDependenciesProvider,
    ImageAcquisitionDependenciesProvider {

    override val appGraph: AndroidAppGraph by lazy {
        createGraphFactory<AndroidAppGraph.Factory>().create(this)
    }

    override val shotTimerServiceDependencies: ShotTimerServiceDependencies
        get() = appGraph

    override val imageAcquisitionRepository: ImageAcquisitionRepository
        get() = appGraph.imageAcquisitionRepository

    override fun onCreate() {
        super.onCreate()
        warmUpAppAsync(appGraph)
    }

    private fun warmUpAppAsync(graph: AndroidAppGraph) {
        CoroutineScope(SupervisorJob() + graph.defaultDispatcher).launch {
            try {
                // 1. Pre-warm database & persistent repositories off the UI thread
                graph.targetDatabase
                graph.targetRepository
                graph.userSettingsRepository

                // 2. Pre-warm domain use-cases
                graph.favoritesUseCases
                graph.settingsUseCases
                graph.ballisticUseCases
                graph.addEditProfileUseCases
                graph.targetUseCases

                // 3. Pre-load UI bytecode classes to trigger ART bytecode verification in background
                val classNames = listOf(
                    "com.eli.ballisticspec.ui.ballistics.BallisticTableScreenKt",
                    "com.eli.ballisticspec.ui.favorites.FavoritesScreenKt",
                    "com.eli.ballisticspec.ui.favorites.AddProfileScreenKt",
                    "com.eli.ballisticspec.ui.settings.SettingsScreenKt",
                    "com.eli.ballisticspec.core.ui.components.grid.BallisticDataGridKt",
                    "com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChartKt",
                )
                for (className in classNames) {
                    try {
                        Class.forName(className)
                    } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {}
        }
    }
}
