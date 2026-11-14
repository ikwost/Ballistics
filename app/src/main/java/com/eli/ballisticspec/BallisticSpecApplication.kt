package com.eli.ballisticspec

import android.app.Application
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.ui.ballistics.BallisticUseCases
import com.eli.ballisticspec.ui.favorites.AddEditProfileUseCases
import com.eli.ballisticspec.ui.favorites.FavoritesUseCases
import com.eli.ballisticspec.ui.settings.SettingsUseCases
import com.eli.ballisticspec.ui.target.TargetUseCases
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named

class BallisticSpecApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            val koinApp = startKoin {
                androidContext(this@BallisticSpecApplication)
                modules(appModule)
            }
            warmUpAppAsync(koinApp.koin)
        }
    }

    private fun warmUpAppAsync(koin: org.koin.core.Koin) {
        val defaultDispatcher = koin.getOrNull<CoroutineDispatcher>(named("DefaultDispatcher"))
            ?: Dispatchers.Default
        CoroutineScope(SupervisorJob() + defaultDispatcher).launch {
            try {
                // 1. Pre-warm database & persistent repositories off the UI thread
                koin.get<TargetDatabase>()
                koin.get<TargetRepository>()
                koin.get<UserSettingsRepository>()

                // 2. Pre-warm domain use-cases
                koin.get<FavoritesUseCases>()
                koin.get<SettingsUseCases>()
                koin.get<BallisticUseCases>()
                koin.get<AddEditProfileUseCases>()
                koin.get<TargetUseCases>()

                // 3. Pre-load UI bytecode classes to trigger ART bytecode verification in background
                val classNames = listOf(
                    "com.eli.ballisticspec.ui.ballistics.BallisticTableScreenKt",
                    "com.eli.ballisticspec.ui.favorites.FavoritesScreenKt",
                    "com.eli.ballisticspec.ui.favorites.AddProfileScreenKt",
                    "com.eli.ballisticspec.ui.settings.SettingsScreenKt",
                    "com.eli.ballisticspec.core.ui.components.grid.BallisticDataGridKt",
                    "com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChartKt"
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

