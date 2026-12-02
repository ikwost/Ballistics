package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.portableRandomUuid
import kotlinx.collections.immutable.persistentListOf

/**
 * Domain Factory encapsulating rules for multi-group capacity, group labels, and colors.
 */
object ShotGroupDomainFactory {
    const val MAX_SHOT_GROUPS = 5

    val GROUP_COLORS: List<Long> = listOf(
        0xFFE53935L, // Red
        0xFF1E88E5L, // Blue
        0xFF43A047L, // Green
        0xFFFB8C00L, // Orange
        0xFF8E24AAL  // Purple
    )

    fun createInitialGroup(): ShotGroup = ShotGroup(
        id = portableRandomUuid(),
        name = "A",
        colorHex = GROUP_COLORS[0],
        aimPoint = null,
        impacts = persistentListOf()
    )

    fun createNextGroup(existingCount: Int): ShotGroup? {
        if (existingCount >= MAX_SHOT_GROUPS) return null
        return ShotGroup(
            id = portableRandomUuid(),
            name = generateGroupLabel(existingCount),
            colorHex = GROUP_COLORS[existingCount % GROUP_COLORS.size],
            aimPoint = null,
            impacts = persistentListOf()
        )
    }

    fun generateGroupLabel(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            val rem = n % 26
            sb.append(('A' + rem))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }
}
