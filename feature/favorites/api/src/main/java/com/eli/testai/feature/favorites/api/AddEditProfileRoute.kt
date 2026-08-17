package com.eli.testai.feature.favorites.api
import kotlinx.serialization.Serializable
@Serializable
data class AddEditProfileRoute(val profileId: String? = null)
