package com.eli.ballisticspec.ui.target.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.eli.ballisticspec.core.ui.components.turret.BallisticTurretDialTile

enum class TurretDirection {
    UP,
    DOWN,
    RIGHT,
    LEFT,
    NONE
}

/**
 * Tactical scope turret dial tile presenting elevation or windage corrections.
 * Designed with physical optic dial aesthetics: knurled rim accents, large high-contrast numbers,
 * dynamic rotational guidance (CCW/CW), and interactive tap-to-confirm with haptic feedback.
 * Delegates rendering to the shared presentation composite [BallisticTurretDialTile].
 */
@Composable
fun TurretDialTile(
    title: String,
    subtitle: String,
    clicks: Int,
    direction: TurretDirection,
    directionLabel: String,
    rotationalGuide: String,
    subtensionText: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isConfirmed: Boolean = false,
    isClockwise: Boolean? = null,
    onToggleConfirm: () -> Unit = {}
) {
    val directionIcon: ImageVector? = when (direction) {
        TurretDirection.UP -> Icons.Default.ArrowUpward
        TurretDirection.DOWN -> Icons.Default.ArrowDownward
        TurretDirection.RIGHT -> Icons.Filled.ArrowForward
        TurretDirection.LEFT -> Icons.Filled.ArrowBack
        TurretDirection.NONE -> null
    }

    BallisticTurretDialTile(
        title = title,
        subtitle = subtitle,
        clicks = clicks,
        directionIcon = directionIcon,
        directionLabel = directionLabel,
        rotationalGuide = rotationalGuide,
        subtensionText = subtensionText,
        accentColor = accentColor,
        modifier = modifier,
        isConfirmed = isConfirmed,
        isClockwise = isClockwise,
        onToggleConfirm = onToggleConfirm
    )
}
