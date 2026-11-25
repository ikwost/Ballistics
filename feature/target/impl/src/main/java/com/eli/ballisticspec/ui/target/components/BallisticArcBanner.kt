package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalNightVisionActive
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit

/**
 * High-visibility banner shown when the target range differs from the zero distance
 * (e.g., zeroing at 50 yd for a 200 yd zero) confirming that height-over-bore trajectory arc
 * has been compensated in the recommended turret clicks.
 */
@Composable
fun BallisticArcBanner(
    distanceValue: Float,
    zeroDistanceValue: Float,
    distanceUnit: DistanceUnit,
    expectedTrajectoryOffsetInches: Float,
    measurementUnit: MeasurementUnit,
    modifier: Modifier = Modifier
) {
    if (kotlin.math.abs(expectedTrajectoryOffsetInches) < 0.1f) {
        return
    }

    val isNightVision = LocalNightVisionActive.current
    val amberAccent = if (isNightVision) {
        MaterialTheme.colorScheme.tertiary
    } else {
        com.eli.ballisticspec.core.designsystem.ui.theme.BallisticArcBannerAccent
    }
    val containerColor = if (isNightVision) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        com.eli.ballisticspec.core.designsystem.ui.theme.BallisticArcBannerContainer
    }
    val contentColor = if (isNightVision) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        com.eli.ballisticspec.core.designsystem.ui.theme.OnBallisticArcBannerContainer
    }

    val unitSymbol = if (distanceUnit == DistanceUnit.YARDS) "yd" else "m"
    val targetDistText = "${distanceValue.toInt()} $unitSymbol"
    val zeroDistText = "${zeroDistanceValue.toInt()} $unitSymbol"
    val offsetText = if (measurementUnit == MeasurementUnit.INCHES) {
        stringResource(R.string.scale_inches_format, expectedTrajectoryOffsetInches)
    } else {
        stringResource(R.string.scale_cm_format, expectedTrajectoryOffsetInches * 2.54f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(amberAccent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = BallisticIcons.Info,
                    contentDescription = null,
                    tint = amberAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = stringResource(
                        R.string.ballistic_arc_factored_format,
                        targetDistText,
                        zeroDistText,
                        offsetText
                    ),
                    style = com.eli.ballisticspec.core.designsystem.ui.theme.CompactBannerBodyStyle,
                    fontWeight = FontWeight.Medium,
                    color = contentColor
                )
            }
        }
    }
}
