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
import com.eli.ballisticspec.core.model.MeasurementUnit

/**
 * Intelligent digital shooting coach diagnostic banner analyzing shot group geometry
 * (horizontal vs. vertical dispersion stringing) to offer actionable shooter guidance.
 */
@Composable
fun DigitalCoachBanner(
    horizontalSpreadInches: Float,
    verticalSpreadInches: Float,
    unit: MeasurementUnit,
    shotCount: Int,
    modifier: Modifier = Modifier
) {
    if (shotCount < 3 || (horizontalSpreadInches <= 0.01f && verticalSpreadInches <= 0.01f)) {
        return
    }

    val isVerticalStringing = verticalSpreadInches > 1.6f * horizontalSpreadInches.coerceAtLeast(0.01f)
    val isHorizontalStringing = horizontalSpreadInches > 1.6f * verticalSpreadInches.coerceAtLeast(0.01f)

    val isNightVision = LocalNightVisionActive.current
    val accentColor = if (isNightVision) {
        when {
            isVerticalStringing -> MaterialTheme.colorScheme.tertiary
            isHorizontalStringing -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        }
    } else {
        when {
            isVerticalStringing -> Color(0xFFFFB74D) // Tactical Amber
            isHorizontalStringing -> Color(0xFF64B5F6) // Tactical Blue
            else -> Color(0xFF81C784) // Balanced Green
        }
    }

    val hText = if (unit == MeasurementUnit.INCHES) {
        stringResource(R.string.scale_inches_format, horizontalSpreadInches)
    } else {
        stringResource(R.string.scale_cm_format, horizontalSpreadInches * 2.54f)
    }

    val vText = if (unit == MeasurementUnit.INCHES) {
        stringResource(R.string.scale_inches_format, verticalSpreadInches)
    } else {
        stringResource(R.string.scale_cm_format, verticalSpreadInches * 2.54f)
    }

    val coachMessage = when {
        isVerticalStringing -> stringResource(R.string.coach_vertical_stringing, vText, hText)
        isHorizontalStringing -> stringResource(R.string.coach_horizontal_stringing, hText, vText)
        else -> stringResource(R.string.coach_uniform_group)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = BallisticIcons.Analytics,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = stringResource(R.string.digital_coach_title),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = accentColor
                )

                Text(
                    text = coachMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
                )
            }
        }
    }
}
