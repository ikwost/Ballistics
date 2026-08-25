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
import com.eli.testai.core.designsystem.ui.components.BallisticSnackbarVisuals
import com.eli.testai.core.designsystem.ui.components.SnackbarVisualType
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
 * Pure, immutable descriptor representing a domain or UI notification/snackbar.
 * Feature modules define sealed hierarchies inheriting from this open base class.
 */
open class UiSnackbar(
    open val text: UiText,
    open val visualType: SnackbarVisualType = SnackbarVisualType.INFO,
    open val actionLabel: UiText? = null,
    open val duration: SnackbarDuration = SnackbarDuration.Short,
    open val onAction: (() -> Unit)? = null
) {
    constructor(
        @StringRes resId: Int,
        vararg formatArgs: Any,
        visualType: SnackbarVisualType = SnackbarVisualType.INFO,
        actionLabel: UiText? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        onAction: (() -> Unit)? = null
    ) : this(
        text = UiText.StringResource(resId, formatArgs.toList()),
        visualType = visualType,
        actionLabel = actionLabel,
        duration = duration,
        onAction = onAction
    )

    constructor(
        message: String,
        visualType: SnackbarVisualType = SnackbarVisualType.INFO,
        actionLabel: UiText? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        onAction: (() -> Unit)? = null
    ) : this(
        text = UiText.DynamicString(message),
        visualType = visualType,
        actionLabel = actionLabel,
        duration = duration,
        onAction = onAction
    )

    val message: String? get() = (text as? UiText.DynamicString)?.value
    val messageResId: Int? get() = (text as? UiText.StringResource)?.resId
    val formatArgs: List<Any> get() = (text as? UiText.StringResource)?.args ?: emptyList()

    // Generic standard subtypes for one-off / ad-hoc emissions
    data class Info(
        override val text: UiText,
        override val actionLabel: UiText? = null,
        override val duration: SnackbarDuration = SnackbarDuration.Short,
        override val onAction: (() -> Unit)? = null
    ) : UiSnackbar(text, SnackbarVisualType.INFO, actionLabel, duration, onAction) {
        constructor(@StringRes resId: Int, vararg args: Any) : this(UiText.StringResource(resId, args.toList()))
        constructor(message: String) : this(UiText.DynamicString(message))
    }

    data class Success(
        override val text: UiText,
        override val actionLabel: UiText? = null,
        override val duration: SnackbarDuration = SnackbarDuration.Short,
        override val onAction: (() -> Unit)? = null
    ) : UiSnackbar(text, SnackbarVisualType.SUCCESS, actionLabel, duration, onAction) {
        constructor(@StringRes resId: Int, vararg args: Any) : this(UiText.StringResource(resId, args.toList()))
        constructor(message: String) : this(UiText.DynamicString(message))
    }

    data class Warning(
        override val text: UiText,
        override val actionLabel: UiText? = null,
        override val duration: SnackbarDuration = SnackbarDuration.Short,
        override val onAction: (() -> Unit)? = null
    ) : UiSnackbar(text, SnackbarVisualType.WARNING, actionLabel, duration, onAction) {
        constructor(@StringRes resId: Int, vararg args: Any) : this(UiText.StringResource(resId, args.toList()))
        constructor(message: String) : this(UiText.DynamicString(message))
    }

    data class Error(
        override val text: UiText,
        override val actionLabel: UiText? = null,
        override val duration: SnackbarDuration = SnackbarDuration.Short,
        override val onAction: (() -> Unit)? = null
    ) : UiSnackbar(text, SnackbarVisualType.ERROR, actionLabel, duration, onAction) {
        constructor(@StringRes resId: Int, vararg args: Any) : this(UiText.StringResource(resId, args.toList()))
        constructor(message: String) : this(UiText.DynamicString(message))
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UiSnackbar) return false
        return text == other.text && visualType == other.visualType && actionLabel == other.actionLabel && duration == other.duration
    }

    override fun hashCode(): Int {
        var result = text.hashCode()
        result = 31 * result + visualType.hashCode()
        result = 31 * result + (actionLabel?.hashCode() ?: 0)
        result = 31 * result + duration.hashCode()
        return result
    }
}

/**
 * Immutable, consumable UI message envelope managing queue state and unique ID.
 */
data class UserMessage(
    val id: Long = UUID.randomUUID().mostSignificantBits,
    val snackbar: UiSnackbar
) {
    // Primary convenience constructor
    constructor(
        id: Long = UUID.randomUUID().mostSignificantBits,
        text: UiText,
        visualType: SnackbarVisualType = SnackbarVisualType.INFO,
        actionLabel: UiText? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        onAction: (() -> Unit)? = null
    ) : this(
        id = id,
        snackbar = UiSnackbar(
            text = text,
            visualType = visualType,
            actionLabel = actionLabel,
            duration = duration,
            onAction = onAction
        )
    )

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

    val text: UiText get() = snackbar.text
    val visualType: SnackbarVisualType get() = snackbar.visualType
    val actionLabel: UiText? get() = snackbar.actionLabel
    val duration: SnackbarDuration get() = snackbar.duration
    val onAction: (() -> Unit)? get() = snackbar.onAction
    val message: String? get() = snackbar.message
    val messageResId: Int? get() = snackbar.messageResId
    val formatArgs: List<Any> get() = snackbar.formatArgs
}

/**
 * Local ViewModel StateHolder managing a queue of consumable user messages.
 * Automatically deduplicates identical messages in the queue to prevent repetitive sequential snackbars.
 */
class UiMessageManager {
    val messages: StateFlow<ImmutableList<UserMessage>>
        field = MutableStateFlow<ImmutableList<UserMessage>>(persistentListOf())

    fun showMessage(snackbar: UiSnackbar) {
        showMessage(UserMessage(snackbar = snackbar))
    }

    fun showMessage(msg: String, visualType: SnackbarVisualType = SnackbarVisualType.INFO) {
        showMessage(UiSnackbar(message = msg, visualType = visualType))
    }

    fun showMessage(@StringRes resId: Int, vararg args: Any) {
        showMessage(UiSnackbar(resId = resId, formatArgs = args))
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

    fun showMessage(snackbar: UiSnackbar) {
        showMessage(UserMessage(snackbar = snackbar))
    }

    fun showMessage(msg: String, visualType: SnackbarVisualType = SnackbarVisualType.INFO) {
        showMessage(UiSnackbar(message = msg, visualType = visualType))
    }

    fun showMessage(@StringRes resId: Int, vararg args: Any) {
        showMessage(UiSnackbar(resId = resId, formatArgs = args))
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
                val visuals = BallisticSnackbarVisuals(
                    message = messageText,
                    actionLabel = actionText,
                    withDismissAction = true,
                    duration = current.duration,
                    visualType = current.visualType
                )
                val result = snackbarHostState.showSnackbar(visuals)
                if (result == SnackbarResult.ActionPerformed) {
                    current.onAction?.invoke()
                }
            }
            onMessageConsumed(current.id)
        }
    }
}
