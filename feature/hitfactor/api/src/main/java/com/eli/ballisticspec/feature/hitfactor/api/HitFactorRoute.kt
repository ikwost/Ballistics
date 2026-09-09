package com.eli.ballisticspec.feature.hitfactor.api

import kotlinx.serialization.Serializable

@Serializable
data class HitFactorRoute(
    val initialTimeSeconds: Double = 0.0,
    val initialShotsCount: Int = 0,
    val sessionId: String? = null
)
