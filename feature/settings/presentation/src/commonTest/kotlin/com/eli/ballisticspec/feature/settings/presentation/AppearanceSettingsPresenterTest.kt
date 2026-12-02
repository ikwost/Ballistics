package com.eli.ballisticspec.feature.settings.presentation

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceSettingsPresenterTest {
    @Test
    fun writeFailureKeepsCommittedSelection() = runTest {
        val repository = SettingsPort()
        val presenter = repository.presenter(backgroundScope)
        assertFalse(presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark)))
        runCurrent()

        repository.writeFailure = IllegalStateException("write failed")
        repeat(2) { assertTrue(presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark))) }
        runCurrent()

        assertEquals(AppearancePreferences(), presenter.committed())
        assertEquals(2, repository.attempts.size)
        assertEquals(StringKey.SettingsSaveFailed, presenter.state.value.pendingMessages.single().text.key)
    }

    @Test
    fun retryReadDoesNotRepeatWrite() = runTest {
        val repository = SettingsPort()
        val presenter = repository.presenter(backgroundScope)
        runCurrent()
        assertTrue(presenter.onAction(AppearanceUiAction.SelectLanguage(AppLanguage.HEBREW)))
        runCurrent()
        repository.readFailure.value = IllegalStateException("read failed")
        runCurrent()
        assertEquals(AppearanceUiState.Content.ReadError, presenter.state.value.content)
        assertFalse(presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark)))
        assertEquals(StringKey.SettingsLoadFailed, presenter.state.value.pendingMessages.single().text.key)

        repository.readFailure.value = null
        assertTrue(presenter.onAction(AppearanceUiAction.RetryRead))
        runCurrent()

        assertEquals(AppLanguage.HEBREW, presenter.committed().language)
        assertEquals(2, repository.reads)
        assertEquals(listOf<AppearancePreferenceChange>(AppearancePreferenceChange.SelectLanguage(AppLanguage.HEBREW)), repository.attempts)
    }

    @Test
    fun staleAcknowledgementKeepsNextMessage() = runTest {
        val repository = SettingsPort()
        val presenter = repository.presenter(backgroundScope)
        runCurrent()
        repository.writeFailure = IllegalStateException("write failed")
        presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark))
        runCurrent()
        val first = presenter.state.value.pendingMessages.single()

        repository.readFailure.value = IllegalStateException("read failed")
        runCurrent()
        val next = presenter.state.value.pendingMessages.last()
        assertEquals(listOf(StringKey.SettingsSaveFailed, StringKey.SettingsLoadFailed),
            presenter.state.value.pendingMessages.map { it.text.key })
        assertNotEquals(first.id, next.id)
        repeat(2) { presenter.onAction(AppearanceUiAction.AcknowledgeMessage(first.id)) }
        runCurrent()

        assertEquals(listOf(next), presenter.state.value.pendingMessages)
    }

    @Test
    fun equalAndRapidSelectionsRunInAcceptedOrderWithoutOptimisticState() = runTest {
        val repository = SettingsPort()
        val presenter = repository.presenter(backgroundScope)
        runCurrent()
        val blockedWrite = CompletableDeferred<Unit>()
        repository.beforeCommit = blockedWrite

        presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.System))
        presenter.onAction(AppearanceUiAction.SelectLanguage(AppLanguage.HEBREW))
        presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark))
        runCurrent()
        assertEquals(listOf<AppearancePreferenceChange>(AppearancePreferenceChange.SelectTheme(ThemeChoice.System)), repository.attempts)
        assertEquals(AppearancePreferences(), presenter.committed())

        blockedWrite.complete(Unit)
        runCurrent()

        assertEquals(listOf(
            AppearancePreferenceChange.SelectTheme(ThemeChoice.System),
            AppearancePreferenceChange.SelectLanguage(AppLanguage.HEBREW),
            AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark)
        ), repository.attempts)
        assertEquals(AppearancePreferences(AppearanceTheme.Dark, AppLanguage.HEBREW), presenter.committed())
        assertTrue(presenter.state.value.pendingMessages.isEmpty())
    }

    @Test
    fun closeCancelsInFlightAndQueuedWritesAndReopenReadsTheStore() = runTest {
        val repository = SettingsPort()
        val presenter = repository.presenter(backgroundScope)
        runCurrent()
        repository.afterCommit = CompletableDeferred()
        presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark))
        presenter.onAction(AppearanceUiAction.SelectLanguage(AppLanguage.HEBREW))
        runCurrent()

        presenter.close()
        assertFalse(presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Light)))
        runCurrent()
        assertEquals(1, repository.cancelledWrites)
        assertEquals(listOf<AppearancePreferenceChange>(AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark)), repository.attempts)
        assertTrue(presenter.state.value.pendingMessages.isEmpty())

        val reopened = repository.presenter(backgroundScope)
        runCurrent()
        assertEquals(AppearancePreferences(theme = AppearanceTheme.Dark), reopened.committed())
        assertTrue(reopened.state.value.pendingMessages.isEmpty())
    }

    @Test
    fun cancellationBeforeCommitDoesNotQueueAnErrorOrBlockTheNextWrite() = runTest {
        val repository = SettingsPort()
        val presenter = repository.presenter(backgroundScope)
        runCurrent()
        repository.writeFailure = CancellationException("cancelled")
        presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Dark))
        runCurrent()
        assertEquals(AppearancePreferences(), presenter.committed())
        assertTrue(presenter.state.value.pendingMessages.isEmpty())

        repository.writeFailure = null
        presenter.onAction(AppearanceUiAction.SelectTheme(ThemeChoice.Light))
        runCurrent()
        assertEquals(AppearanceTheme.Light, presenter.committed().theme)
        assertEquals(2, repository.attempts.size)
    }

    private fun AppearanceSettingsPresenter.committed(): AppearancePreferences =
        assertIs<AppearanceUiState.Content.Ready>(state.value.content).preferences

    private class SettingsPort : AppearancePreferencesRepository {
        private val stored = MutableStateFlow(AppearancePreferences())
        val readFailure = MutableStateFlow<Exception?>(null)
        var writeFailure: Exception? = null
        var beforeCommit: CompletableDeferred<Unit>? = null
        var afterCommit: CompletableDeferred<Unit>? = null
        var reads = 0
        var cancelledWrites = 0
        val attempts = mutableListOf<AppearancePreferenceChange>()

        override val appearancePreferences: Flow<AppearancePreferences> = flow {
            reads++
            emitAll(combine(stored, readFailure) { preferences, failure ->
                if (failure != null) throw failure
                preferences
            })
        }

        override suspend fun apply(change: AppearancePreferenceChange) {
            attempts += change
            try {
                beforeCommit?.await()
                writeFailure?.let { throw it }
                stored.value = when (change) {
                    is AppearancePreferenceChange.SelectLanguage -> stored.value.copy(language = change.language)
                    is AppearancePreferenceChange.SelectTheme -> stored.value.copy(theme = when (change.theme) {
                        ThemeChoice.System -> AppearanceTheme.System
                        ThemeChoice.Light -> AppearanceTheme.Light
                        ThemeChoice.Dark -> AppearanceTheme.Dark
                    })
                }
                afterCommit?.await()
            } catch (cancelled: CancellationException) {
                cancelledWrites++
                throw cancelled
            }
        }

        fun presenter(scope: CoroutineScope) = AppearanceSettingsPresenter(
            this, AppearanceActionHandler(SetAppearancePreferenceUseCase(this)), scope
        )
    }
}
