package com.eli.ballisticspec.core.localization

sealed interface UiText {
    data class Keyed(val key: StringKey) : UiText
}
