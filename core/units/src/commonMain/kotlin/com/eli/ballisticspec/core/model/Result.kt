package com.eli.ballisticspec.core.model

sealed interface Result<out D, out E> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Error<out E>(val error: E) : Result<Nothing, E>
}

inline fun <D, E, R> Result<D, E>.map(transform: (D) -> R): Result<R, E> {
    return when (this) {
        is Result.Success -> Result.Success(transform(data))
        is Result.Error -> this
    }
}

fun <D, E> Result<D, E>.getOrNull(): D? {
    return when (this) {
        is Result.Success -> data
        is Result.Error -> null
    }
}
