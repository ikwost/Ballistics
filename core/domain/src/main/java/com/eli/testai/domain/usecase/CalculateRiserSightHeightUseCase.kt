package com.eli.testai.domain.usecase

import com.eli.testai.core.model.GunTypePreset

/**
 * Domain Use Case to calculate mechanical scope riser height based on firearm platform geometry.
 */
class CalculateRiserSightHeightUseCase {
    operator fun invoke(gunType: GunTypePreset, requestedSightHeightInches: Float): Float {
        val safeHeight = requestedSightHeightInches.coerceAtLeast(0.1f)
        return (safeHeight - gunType.baseSightHeightInches).coerceAtLeast(0.0f)
    }
}
