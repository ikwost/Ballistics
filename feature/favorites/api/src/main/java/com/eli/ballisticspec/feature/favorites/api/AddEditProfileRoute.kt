package com.eli.ballisticspec.feature.favorites.api
import kotlinx.serialization.Serializable
@Serializable
data class AddEditProfileRoute(val profileId: String? = null)
