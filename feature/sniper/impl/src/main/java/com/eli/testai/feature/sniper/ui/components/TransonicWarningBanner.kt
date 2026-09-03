package com.eli.testai.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.model.TransonicState

/**
 * Visual and haptic warning indicator for the Mach 1.2 to 0.8 transonic transition zone.
 */
@Composable
fun TransonicWarningBanner(
    transonicState: TransonicState,
    mach: Float,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    LaunchedEffect(transonicState) {
        if (transonicState == TransonicState.TRANSONIC) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    val (bgColor, textColor, label) = when (transonicState) {
        TransonicState.SUPERSONIC -> Triple(
            Color(0xFF1B5E20).copy(alpha = 0.2f),
            Color(0xFF81C784),
            "SUPERSONIC · Mach ${"%.2f".format(mach)}"
        )
        TransonicState.TRANSONIC -> Triple(
            Color(0xFFE65100).copy(alpha = 0.35f),
            Color(0xFFFFB74D),
            "TRANSONIC BOUNDARY · Mach ${"%.2f".format(mach)} · Destabilization Risk"
        )
        TransonicState.SUBSONIC -> Triple(
            Color(0xFFB71C1C).copy(alpha = 0.25f),
            Color(0xFFE57373),
            "SUBSONIC · Mach ${"%.2f".format(mach)}"
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (transonicState == TransonicState.TRANSONIC) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
