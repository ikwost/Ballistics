package com.eli.ballisticspec.feature.settings.presentation

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.localization.UiText
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppearanceSettingsPresenter(
    private val repository: AppearancePreferencesRepository,
    private val actionHandler: AppearanceActionHandler,
    screenScope: CoroutineScope
) {
    private val session = Job(screenScope.coroutineContext[Job])
    private val scope = CoroutineScope(screenScope.coroutineContext + session)
    private val events = Channel<Event>(Channel.UNLIMITED)
    private val writes = Channel<AppearancePreferenceChange>(Channel.UNLIMITED)
    private val mutableState = MutableStateFlow(AppearanceUiState())
    val state: StateFlow<AppearanceUiState> = mutableState.asStateFlow()

    init {
        session.invokeOnCompletion {
            events.cancel()
            writes.cancel()
        }
        scope.launch { processEvents() }
        scope.launch {
            for (change in writes) {
                launch {
                    val outcome = actionHandler.handle(change)
                    if (outcome is AppearanceHandleOutcome.Failed) {
                        events.trySend(Event.WriteFailed(outcome.message))
                    }
                }.join()
            }
        }
    }

    fun onAction(action: AppearanceUiAction): Boolean {
        if (!session.isActive) return false
        val content = state.value.content
        when (action) {
            is AppearanceUiAction.SelectTheme, is AppearanceUiAction.SelectLanguage ->
                if (content !is AppearanceUiState.Content.Ready) return false
            AppearanceUiAction.RetryRead ->
                if (content != AppearanceUiState.Content.ReadError) return false
            is AppearanceUiAction.AcknowledgeMessage -> Unit
        }
        return events.trySend(Event.Action(action)).isSuccess
    }

    fun close() {
        session.cancel()
        events.cancel()
        writes.cancel()
    }

    private suspend fun processEvents() {
        var nextMessageId = 1L
        var readGeneration = 0L
        var readJob = observe(readGeneration)

        fun enqueue(text: UiText.Keyed) {
            val current = state.value
            if (current.pendingMessages.none { it.text == text }) {
                mutableState.value = current.copy(
                    pendingMessages = current.pendingMessages + AppearanceUiMessage(nextMessageId++, text)
                )
            }
        }

        for (event in events) {
            when (event) {
                is Event.Observed -> if (event.generation == readGeneration) {
                    mutableState.value = state.value.copy(content = AppearanceUiState.Content.Ready(event.preferences))
                }
                is Event.ReadFailed -> if (event.generation == readGeneration) {
                    mutableState.value = state.value.copy(content = AppearanceUiState.Content.ReadError)
                    enqueue(UiText.Keyed(StringKey.SettingsLoadFailed))
                }
                is Event.WriteFailed -> enqueue(event.message)
                is Event.Action -> when (val action = event.action) {
                    is AppearanceUiAction.SelectTheme -> submit(AppearancePreferenceChange.SelectTheme(action.theme))
                    is AppearanceUiAction.SelectLanguage -> submit(AppearancePreferenceChange.SelectLanguage(action.language))
                    is AppearanceUiAction.AcknowledgeMessage -> {
                        mutableState.value = state.value.copy(
                            pendingMessages = state.value.pendingMessages.filterNot { it.id == action.id }
                        )
                    }
                    AppearanceUiAction.RetryRead -> if (state.value.content == AppearanceUiState.Content.ReadError) {
                        mutableState.value = state.value.copy(content = AppearanceUiState.Content.Loading)
                        readJob.cancelAndJoin()
                        readJob = observe(++readGeneration)
                    }
                }
            }
        }
    }

    private fun submit(change: AppearancePreferenceChange) {
        if (state.value.content is AppearanceUiState.Content.Ready) writes.trySend(change)
    }

    private fun observe(generation: Long): Job = scope.launch {
        try {
            repository.appearancePreferences.collect {
                events.trySend(Event.Observed(generation, it))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            events.trySend(Event.ReadFailed(generation))
        }
    }

    private sealed interface Event {
        data class Action(val action: AppearanceUiAction) : Event
        data class Observed(val generation: Long, val preferences: AppearancePreferences) : Event
        data class ReadFailed(val generation: Long) : Event
        data class WriteFailed(val message: UiText.Keyed) : Event
    }
}
