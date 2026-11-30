package com.eli.ballisticspec.core.preferences.domain

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class SetAppearancePreferenceUseCaseTest {
    private val initial = AppearancePreferences(theme = AppearanceTheme.PlatformSpecific)
    private val languageChange: AppearancePreferenceChange =
        AppearancePreferenceChange.SelectLanguage(AppLanguage.ENGLISH_US)
    private val themeChange: AppearancePreferenceChange = AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark)

    @Test
    fun languageChangeIsDispatchedOnceAndPreservesPlatformTheme() = runTest {
        val repository = FakeRepository(initial)

        assertEquals(AppearanceMutationResult.Applied, SetAppearancePreferenceUseCase(repository)(languageChange))

        assertEquals(listOf(languageChange), repository.changes)
        assertEquals(initial.copy(language = AppLanguage.ENGLISH_US), repository.appearancePreferences.first())
    }

    @Test
    fun independentFieldChangesSurviveBothTransactions() = runTest {
        val repository = FakeRepository(initial)
        val writeEntered = CompletableDeferred<Unit>()
        val allowThemeCommit = CompletableDeferred<Unit>()
        repository.beforeCommit = { change ->
            if (change == themeChange) {
                writeEntered.complete(Unit)
                allowThemeCommit.await()
            }
        }
        val useCase = SetAppearancePreferenceUseCase(repository)
        val first = async { useCase(themeChange) }
        writeEntered.await()

        assertEquals(AppearanceMutationResult.Applied, useCase(languageChange))
        allowThemeCommit.complete(Unit)
        assertEquals(AppearanceMutationResult.Applied, first.await())

        assertEquals(listOf(themeChange, languageChange), repository.changes)
        assertEquals(
            AppearancePreferences(theme = AppearanceTheme.Dark, language = AppLanguage.ENGLISH_US),
            repository.appearancePreferences.first(),
        )
    }

    @Test
    fun failedMutationKeepsCommittedStateAndAllowsRetry() = runTest {
        val repository = FakeRepository(initial)
        val useCase = SetAppearancePreferenceUseCase(repository)
        repository.writeFailure = IllegalStateException("Store unavailable")

        assertEquals(AppearanceMutationResult.Failed, useCase(themeChange))
        assertEquals(initial, repository.appearancePreferences.first())
        assertEquals(listOf(themeChange), repository.changes)

        repository.writeFailure = null
        assertEquals(AppearanceMutationResult.Applied, useCase(themeChange))
        assertEquals(initial.copy(theme = AppearanceTheme.Dark), repository.appearancePreferences.first())
        assertEquals(listOf(themeChange, themeChange), repository.changes)
    }

    @Test
    fun cancellationEscapesWithoutASecondDispatch() = runTest {
        val repository = FakeRepository(initial)
        val cancelled = CancellationException("Store cancelled")
        repository.writeFailure = cancelled

        assertSame(cancelled, assertFailsWith<CancellationException> {
            SetAppearancePreferenceUseCase(repository)(languageChange)
        })
        assertEquals(listOf(languageChange), repository.changes)
        assertEquals(initial, repository.appearancePreferences.first())
    }

    @Test
    fun cancellationWhileSuspendedBeforeCommitLeavesStoredValueUntouched() = runTest {
        val repository = FakeRepository(initial)
        val entered = CompletableDeferred<Unit>()
        repository.beforeCommit = {
            entered.complete(Unit)
            awaitCancellation()
        }
        val write = async { SetAppearancePreferenceUseCase(repository)(languageChange) }
        entered.await()

        write.cancelAndJoin()

        assertFailsWith<CancellationException> { write.await() }
        assertEquals(listOf(languageChange), repository.changes)
        assertEquals(initial, repository.appearancePreferences.first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun equalChoiceCompletesWithoutAnotherEmission() = runTest {
        val stored = initial.copy(theme = AppearanceTheme.Dark)
        val repository = FakeRepository(stored)
        val emissions = mutableListOf<AppearancePreferences>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.appearancePreferences.collect { emissions += it }
        }

        assertEquals(AppearanceMutationResult.Applied, SetAppearancePreferenceUseCase(repository)(themeChange))

        assertEquals(listOf(themeChange), repository.changes)
        assertEquals(listOf(stored), emissions)
    }

    @Test
    fun observerFailureDoesNotParticipateInMutation() = runTest {
        val repository = FakeRepository(initial)
        repository.readFailure = IllegalStateException("Observer unavailable")

        assertEquals(AppearanceMutationResult.Applied, SetAppearancePreferenceUseCase(repository)(languageChange))
        assertFailsWith<IllegalStateException> { repository.appearancePreferences.first() }

        repository.readFailure = null
        assertEquals(initial.copy(language = AppLanguage.ENGLISH_US), repository.appearancePreferences.first())
    }

    @Test
    fun fatalErrorEscapesWithoutChangingTheRecord() = runTest {
        val repository = FakeRepository(initial)
        val error = AssertionError("Store invariant failed")
        repository.writeFailure = error

        assertSame(error, assertFailsWith<AssertionError> {
            SetAppearancePreferenceUseCase(repository)(themeChange)
        })
        assertEquals(listOf(themeChange), repository.changes)
        assertEquals(initial, repository.appearancePreferences.first())
    }

    private class FakeRepository(initial: AppearancePreferences) : AppearancePreferencesRepository {
        private val stored = MutableStateFlow(initial)
        val changes = mutableListOf<AppearancePreferenceChange>()
        var readFailure: Exception? = null
        var writeFailure: Throwable? = null
        var beforeCommit: suspend (AppearancePreferenceChange) -> Unit = {}

        override val appearancePreferences: Flow<AppearancePreferences> = flow {
            readFailure?.let { throw it }
            emitAll(stored)
        }

        override suspend fun apply(change: AppearancePreferenceChange) {
            changes += change
            beforeCommit(change)
            writeFailure?.let { throw it }
            stored.update { current ->
                when (change) {
                    is AppearancePreferenceChange.SelectLanguage -> current.copy(language = change.language)
                    is AppearancePreferenceChange.SelectTheme -> {
                        val theme = when (change.theme) {
                            ThemeChoice.System -> AppearanceTheme.System
                            ThemeChoice.Light -> AppearanceTheme.Light
                            ThemeChoice.Dark -> AppearanceTheme.Dark
                        }
                        current.copy(theme = theme)
                    }
                }
            }
        }
    }
}
