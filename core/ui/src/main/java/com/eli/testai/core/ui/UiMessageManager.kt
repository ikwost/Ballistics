package com.eli.testai.core.ui

import androidx.annotation.StringRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UserMessage(
    val id: Long,
    val message: String? = null,
    @StringRes val messageResId: Int? = null,
    val formatArgs: List<Any> = emptyList()
)

class UiMessageManager {
    private val _messages = MutableStateFlow<ImmutableList<UserMessage>>(persistentListOf())
    val messages: StateFlow<ImmutableList<UserMessage>> = _messages.asStateFlow()

    fun showMessage(msg: String) {
        val newMsg = UserMessage(id = System.currentTimeMillis(), message = msg)
        _messages.update { (it + newMsg).toImmutableList() }
    }

    fun showMessage(@StringRes resId: Int, vararg args: Any) {
        val newMsg = UserMessage(
            id = System.currentTimeMillis(),
            messageResId = resId,
            formatArgs = args.toList()
        )
        _messages.update { (it + newMsg).toImmutableList() }
    }

    fun onMessageConsumed(id: Long) {
        _messages.update { msgs ->
            msgs.filterNot { it.id == id }.toImmutableList()
        }
    }
}
