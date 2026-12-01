package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.GunTypePreset

/**
 * Domain Use Case to calculate mechanical scope riser height based on firearm platform geometry.
 */
class CalculateRiserSightHeightUseCase {
    operator fun invoke(gunType: GunTypePreset, requestedSightHeightInches: Float): Float {
        val safeHeight = requestedSightHeightInches.coerceAtLeast(0.1f)
        return (safeHeight - gunType.baseSightHeightInches).coerceAtLeast(0.0f)
    }
}
