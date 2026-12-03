package com.eli.ballisticspec.di

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.ui.ImageAcquisitionDependenciesProvider
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.di.AndroidDataBindings
import com.eli.ballisticspec.data.di.DatabaseBindings
import com.eli.ballisticspec.data.di.NetworkBindings
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.ApplicationScope
import com.eli.ballisticspec.domain.di.CoroutinesBindings
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.shottimer.service.ShotTimerServiceDependencies
import com.eli.ballisticspec.shottimer.service.ShotTimerServiceDependenciesProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlin.reflect.KClass

@BindingContainer
internal object OverrideSettingsDataBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideTargetDatabase(applicationContext: Context): TargetDatabase =
        AndroidDataBindings.provideTargetDatabase(applicationContext)

    @SingleIn(AppScope::class)
    @Provides
    fun provideDeviceSensorRepository(applicationContext: Context): DeviceSensorRepository =
        AndroidDataBindings.provideDeviceSensorRepository(applicationContext)

    @SingleIn(AppScope::class)
    @Provides
    fun provideBlePeripheralRepository(
        applicationContext: Context,
        @ApplicationScope applicationScope: CoroutineScope,
    ): BlePeripheralRepository = AndroidDataBindings.provideBlePeripheralRepository(
        applicationContext = applicationContext,
        applicationScope = applicationScope,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideAppearancePreferencesRepository(
        userSettingsRepository: UserSettingsRepository,
    ): AppearancePreferencesRepository =
        AndroidDataBindings.provideAppearancePreferencesRepository(userSettingsRepository)

    @SingleIn(AppScope::class)
    @Provides
    fun provideImageFileRepository(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ImageFileRepository = AndroidDataBindings.provideImageFileRepository(
        applicationContext = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideDocumentScannerEngine(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DocumentScannerEngine = AndroidDataBindings.provideDocumentScannerEngine(
        applicationContext = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @Provides
    fun provideTargetImageFileHelper(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): TargetImageFileHelper = AndroidDataBindings.provideTargetImageFileHelper(
        applicationContext = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @Provides
    fun provideImageAcquisitionRepository(
        imageFileHelper: TargetImageFileHelper,
    ): ImageAcquisitionRepository =
        AndroidDataBindings.provideImageAcquisitionRepository(imageFileHelper)
}

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        CoroutinesBindings::class,
        DatabaseBindings::class,
        NetworkBindings::class,
        OverrideSettingsDataBindings::class,
    ],
)
internal interface OverrideSettingsAndroidAppGraph : AndroidAppContract {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides applicationContext: Context,
            @Provides userSettingsRepository: UserSettingsRepository,
        ): OverrideSettingsAndroidAppGraph
    }
}

internal class OverridingMetroViewModelFactory(
    delegate: BallisticMetroViewModelFactory,
    viewModelOverrides: Map<KClass<out ViewModel>, () -> ViewModel> = emptyMap(),
) : MetroViewModelFactory() {
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel> =
        delegate.viewModelProviders + viewModelOverrides

    // Remove overridden keys so assisted factory lookup does not shadow an explicit ViewModel override.
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory> =
        delegate.assistedFactoryProviders - viewModelOverrides.keys

    override val manualAssistedFactoryProviders: Map<
        KClass<out ManualViewModelAssistedFactory>,
        () -> ManualViewModelAssistedFactory,
        > = delegate.manualAssistedFactoryProviders
}

internal class TestMetroApplication :
    Application(),
    AndroidAppGraphProvider,
    ShotTimerServiceDependenciesProvider,
    ImageAcquisitionDependenciesProvider {

    var customAppGraph: AndroidAppContract? = null
    var customViewModelOverrides: Map<KClass<out ViewModel>, () -> ViewModel> = emptyMap()
    var customShotTimerServiceDependencies: ShotTimerServiceDependencies? = null

    override val appGraph: AndroidAppContract
        get() {
            val base = customAppGraph ?: error("TestMetroApplication.customAppGraph was not initialized")
            if (customViewModelOverrides.isEmpty()) return base
            val factory = OverridingMetroViewModelFactory(
                base.metroViewModelFactory as BallisticMetroViewModelFactory,
                customViewModelOverrides,
            )
            return object : AndroidAppContract by base {
                override val metroViewModelFactory: MetroViewModelFactory = factory
            }
        }

    override val shotTimerServiceDependencies: ShotTimerServiceDependencies
        get() = customShotTimerServiceDependencies ?: appGraph

    override val imageAcquisitionRepository: ImageAcquisitionRepository
        get() = appGraph.imageAcquisitionRepository

    fun reset() {
        customViewModelOverrides = emptyMap()
        customShotTimerServiceDependencies = null
        customAppGraph = null
    }
}
