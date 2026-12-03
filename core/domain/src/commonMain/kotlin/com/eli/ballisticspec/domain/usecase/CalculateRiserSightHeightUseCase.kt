package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.GunTypePreset
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to calculate mechanical scope riser height based on firearm platform geometry.
 */
@Inject
class CalculateRiserSightHeightUseCase {
    operator fun invoke(gunType: GunTypePreset, requestedSightHeightInches: Float): Float {
        val safeHeight = requestedSightHeightInches.coerceAtLeast(0.1f)
        return (safeHeight - gunType.baseSightHeightInches).coerceAtLeast(0.0f)
    }
}
