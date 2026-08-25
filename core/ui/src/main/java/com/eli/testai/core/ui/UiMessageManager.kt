package com.eli.testai.core.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Type-safe representation of user-facing text, decoupling ViewModels from Android Context.
 */
sealed interface UiText {
    data class DynamicString(val value: String) : UiText
    data class StringResource(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText

    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *args.toTypedArray())
        }
    }

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            stringResource(resId)
        } else {
            stringResource(resId, *args.toTypedArray())
        }
    }
}

/**
 * Immutable, consumable UI message model conforming to Google MAD & Now in Android standards.
 */
data class UserMessage(
    val id: Long = UUID.randomUUID().mostSignificantBits,
    val text: UiText,
    val actionLabel: UiText? = null,
    val duration: SnackbarDuration = SnackbarDuration.Short,
    val onAction: (() -> Unit)? = null
) {
    // Backward-compatible secondary constructor for existing codebase
    constructor(
        id: Long = UUID.randomUUID().mostSignificantBits,
        message: String? = null,
        @StringRes messageResId: Int? = null,
        formatArgs: List<Any> = emptyList()
    ) : this(
        id = id,
        text = when {
            message != null -> UiText.DynamicString(message)
            messageResId != null -> UiText.StringResource(messageResId, formatArgs)
            else -> UiText.DynamicString("")
        }
    )

    val message: String? get() = (text as? UiText.DynamicString)?.value
    val messageResId: Int? get() = (text as? UiText.StringResource)?.resId
    val formatArgs: List<Any> get() = (text as? UiText.StringResource)?.args ?: emptyList()
}

/**
 * Local ViewModel StateHolder managing a queue of consumable user messages.
 * Automatically deduplicates identical messages in the queue to prevent repetitive sequential snackbars.
 */
class UiMessageManager {
    val messages: StateFlow<ImmutableList<UserMessage>>
        field = MutableStateFlow<ImmutableList<UserMessage>>(persistentListOf())

    fun showMessage(msg: String) {
        showMessage(UserMessage(text = UiText.DynamicString(msg)))
    }

    fun showMessage(@StringRes resId: Int, vararg args: Any) {
        showMessage(UserMessage(text = UiText.StringResource(resId, args.toList())))
    }

    fun showMessage(message: UserMessage) {
        messages.update { currentList ->
            if (currentList.any { it.text == message.text }) {
                currentList
            } else {
                (currentList + message).toImmutableList()
            }
        }
    }

    fun onMessageConsumed(id: Long) {
        messages.update { msgs ->
            msgs.filterNot { it.id == id }.toImmutableList()
        }
    }
}

/**
 * Global App-Level Snackbar Manager for application-wide notifications
 * (Navigation drawer actions, background sync, deep-link errors, cross-screen alerts).
 * Automatically deduplicates identical messages in the queue to prevent repetitive sequential snackbars.
 */
class AppSnackbarManager {
    val messages: StateFlow<ImmutableList<UserMessage>>
        field = MutableStateFlow<ImmutableList<UserMessage>>(persistentListOf())

    fun showMessage(msg: String) {
        showMessage(UserMessage(text = UiText.DynamicString(msg)))
    }

    fun showMessage(@StringRes resId: Int, vararg args: Any) {
        showMessage(UserMessage(text = UiText.StringResource(resId, args.toList())))
    }

    fun showMessage(message: UserMessage) {
        messages.update { currentList ->
            if (currentList.any { it.text == message.text }) {
                currentList
            } else {
                (currentList + message).toImmutableList()
            }
        }
    }

    fun onMessageConsumed(id: Long) {
        messages.update { msgs ->
            msgs.filterNot { it.id == id }.toImmutableList()
        }
    }
}

/**
 * Reusable Compose effect observing a message queue, displaying via SnackbarHostState,
 * and dispatching consumption back to the state holder.
 */
@Composable
fun ObserveUserMessages(
    messages: List<UserMessage>,
    snackbarHostState: SnackbarHostState,
    onMessageConsumed: (Long) -> Unit
) {
    val context = LocalContext.current
    if (messages.isNotEmpty()) {
        val current = messages.first()
        LaunchedEffect(current.id, snackbarHostState) {
            val messageText = current.text.asString(context)
            val actionText = current.actionLabel?.asString(context)
            if (messageText.isNotBlank()) {
                val result = snackbarHostState.showSnackbar(
                    message = messageText,
                    actionLabel = actionText,
                    withDismissAction = true,
                    duration = current.duration
                )
                if (result == SnackbarResult.ActionPerformed) {
                    current.onAction?.invoke()
                }
            }
            onMessageConsumed(current.id)
        }
    }
}
