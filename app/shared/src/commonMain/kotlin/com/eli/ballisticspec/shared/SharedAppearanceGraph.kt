package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory

/** Shared appearance entry point assembled by Metro across platforms. */
interface SharedAppearanceEntryPoint {
    val repository: AppearancePreferencesRepository
    val setAppearancePreference: SetAppearancePreferenceUseCase
}

@BindingContainer
internal object SharedAppearanceBindings {
    @Provides
    fun provideSetAppearancePreferenceUseCase(
        repository: AppearancePreferencesRepository,
    ): SetAppearancePreferenceUseCase = SetAppearancePreferenceUseCase(repository)
}

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [SharedAppearanceBindings::class],
)
internal interface SharedAppearanceGraph : SharedAppearanceEntryPoint {
    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides repository: AppearancePreferencesRepository,
        ): SharedAppearanceGraph
    }
}

/** Creates a Metro-backed appearance entry point over a caller-supplied repository. */
fun createSharedAppearanceEntryPoint(
    repository: AppearancePreferencesRepository,
): SharedAppearanceEntryPoint =
    createGraphFactory<SharedAppearanceGraph.Factory>().create(repository)
