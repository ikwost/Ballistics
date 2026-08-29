package com.eli.testai

import android.app.Application
import com.eli.testai.data.database.TargetDatabase
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository
import com.eli.testai.ui.ballistics.BallisticUseCases
import com.eli.testai.ui.favorites.AddEditProfileUseCases
import com.eli.testai.ui.favorites.FavoritesUseCases
import com.eli.testai.ui.settings.SettingsUseCases
import com.eli.testai.ui.target.TargetUseCases
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class TestAiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            val koinApp = startKoin {
                androidContext(this@TestAiApplication)
                modules(appModule)
            }
            warmUpAppAsync(koinApp.koin)
        }
    }

    private fun warmUpAppAsync(koin: org.koin.core.Koin) {
        CoroutineScope(Dispatchers.Default).launch {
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
                    "com.eli.testai.ui.ballistics.BallisticTableScreenKt",
                    "com.eli.testai.ui.favorites.FavoritesScreenKt",
                    "com.eli.testai.ui.favorites.AddProfileScreenKt",
                    "com.eli.testai.ui.settings.SettingsScreenKt",
                    "com.eli.testai.core.ui.components.grid.BallisticDataGridKt",
                    "com.eli.testai.core.ui.components.chart.BallisticTrajectoryChartKt"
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

