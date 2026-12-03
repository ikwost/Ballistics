package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.preferences.data.UserSettingsAppearancePreferencesAdapter
import com.eli.ballisticspec.core.preferences.data.createIosUserSettingsRepository
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin

@BindingContainer
internal object IosAppearanceBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideIosUserSettingsRepository(
        ownerScope: CoroutineScope,
    ): UserSettingsRepository = createIosUserSettingsRepository(ownerScope)

    @SingleIn(AppScope::class)
    @Provides
    fun provideAppearancePreferencesRepository(
        userSettingsRepository: UserSettingsRepository,
    ): AppearancePreferencesRepository =
        UserSettingsAppearancePreferencesAdapter(userSettingsRepository)
}

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        SharedAppearanceBindings::class,
        IosAppearanceBindings::class,
    ],
)
internal interface IosAppearanceGraph : SharedAppearanceEntryPoint {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides ownerScope: CoroutineScope): IosAppearanceGraph
    }
}

/** The iOS app owns one instance for its settings lifetime. */
class IosAppearanceSettings : SharedAppearanceEntryPoint {
    private val storeJob = SupervisorJob()
    private val graph: IosAppearanceGraph =
        createGraphFactory<IosAppearanceGraph.Factory>()
            .create(CoroutineScope(storeJob + Dispatchers.Default))

    override val repository: AppearancePreferencesRepository = graph.repository

    override val setAppearancePreference: SetAppearancePreferenceUseCase =
        graph.setAppearancePreference

    /** Releases the settings file before the app opens a replacement instance. */
    suspend fun close() {
        storeJob.cancelAndJoin()
    }
}
