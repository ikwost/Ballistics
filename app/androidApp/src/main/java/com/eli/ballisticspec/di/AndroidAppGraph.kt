package com.eli.ballisticspec.di

import android.content.Context
import androidx.lifecycle.ViewModel
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.ui.ImageAcquisitionDependenciesProvider
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.di.AndroidDataBindings
import com.eli.ballisticspec.data.di.DatabaseBindings
import com.eli.ballisticspec.data.di.NetworkBindings
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.ApplicationScope
import com.eli.ballisticspec.domain.di.CoroutinesBindings
import com.eli.ballisticspec.domain.di.DefaultDispatcher
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.feature.sniper.ui.StageCountdownClock
import com.eli.ballisticspec.shottimer.service.ShotTimerServiceDependencies
import com.eli.ballisticspec.ui.ballistics.BallisticUseCases
import com.eli.ballisticspec.ui.favorites.AddEditProfileUseCases
import com.eli.ballisticspec.ui.favorites.FavoritesUseCases
import com.eli.ballisticspec.ui.settings.SettingsUseCases
import com.eli.ballisticspec.ui.target.TargetUseCases
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlin.reflect.KClass

/** Implemented by the Android [android.app.Application] to expose the root [AndroidAppContract]. */
interface AndroidAppGraphProvider {
    val appGraph: AndroidAppContract
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class BallisticMetroViewModelFactory(
    public override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    public override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>,
    public override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
) : MetroViewModelFactory()

/** Shared Android application dependency contract implemented by production and test Metro graphs. */
interface AndroidAppContract :
    ViewModelGraph,
    ShotTimerServiceDependencies,
    ImageAcquisitionDependenciesProvider {

    val applicationContext: Context
    val targetDatabase: TargetDatabase
    val targetRepository: TargetRepository
    val userSettingsRepository: UserSettingsRepository
    val appearancePreferencesRepository: AppearancePreferencesRepository
    val activeSessionRepository: ActiveSessionRepository
    val deviceSensorRepository: DeviceSensorRepository
    val weatherRepository: WeatherRepository
    val blePeripheralRepository: BlePeripheralRepository
    override val imageAcquisitionRepository: ImageAcquisitionRepository

    val favoritesUseCases: FavoritesUseCases
    val settingsUseCases: SettingsUseCases
    val ballisticUseCases: BallisticUseCases
    val addEditProfileUseCases: AddEditProfileUseCases
    val targetUseCases: TargetUseCases
    val stageCountdownClock: StageCountdownClock

    val observeActiveCalibrationUseCase: ObserveActiveCalibrationUseCase
    val updateActiveCalibrationUseCase: UpdateActiveCalibrationUseCase
    val resetActiveCalibrationUseCase: ResetActiveCalibrationUseCase
    val calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase
    val simulateWezHitProbabilityUseCase: SimulateWezHitProbabilityUseCase
    val validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase

    @DefaultDispatcher
    val defaultDispatcher: CoroutineDispatcher

    @IoDispatcher
    val ioDispatcher: CoroutineDispatcher

    @ApplicationScope
    val applicationScope: CoroutineScope
}

/** Compile-time Android application Metro dependency graph. */
@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        CoroutinesBindings::class,
        DatabaseBindings::class,
        NetworkBindings::class,
        AndroidDataBindings::class,
    ],
)
interface AndroidAppGraph : AndroidAppContract {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides applicationContext: Context): AndroidAppGraph
    }
}
