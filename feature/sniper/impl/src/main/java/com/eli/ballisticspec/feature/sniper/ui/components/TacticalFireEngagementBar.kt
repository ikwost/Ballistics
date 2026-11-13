package com.eli.ballisticspec.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import java.util.Locale

/**
 * Full-width simulation action with a 48 dp minimum height and room for wrapped labels.
 * Primary high-lux trigger button for shot simulation with TOF flight countdown
 * and instant haptic feedback.
 */
@Composable
fun TacticalFireEngagementBar(
    flightTimeSeconds: Float?,
    isSimulatingShot: Boolean,
    onTriggerFire: () -> Unit,
    modifier: Modifier = Modifier,
    isSimulationAvailable: Boolean = flightTimeSeconds != null && flightTimeSeconds.isFinite() && flightTimeSeconds > 0f
) {
    val view = LocalView.current
    val available = isSimulationAvailable && flightTimeSeconds != null && flightTimeSeconds.isFinite() && flightTimeSeconds > 0f
    val tofFormatted = flightTimeSeconds?.let { "${"%.2f".format(Locale.US, it)}s" }

    val containerColor = if (isSimulatingShot) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isSimulatingShot) {
        MaterialTheme.colorScheme.onTertiary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Button(
        enabled = available && !isSimulatingShot,
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onTriggerFire()
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = BallisticIcons.Target,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            val baseLabel = stringResource(R.string.sniper_simulate_shot_cd)
            val tofLabel = if (available) stringResource(R.string.sniper_flight_time_format, tofFormatted.orEmpty())
                else stringResource(R.string.sniper_solution_unavailable)
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            Text(
                text = "$baseLabel ($tofLabel)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = if (fontScale >= 1.5f) 0.2.sp else 1.2.sp
            )
        }
    }
}
