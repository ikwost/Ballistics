package com.eli.testai.ui.target.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecCard
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTag
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.designsystem.ui.theme.withTabularDigits
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.ShotGroupResult
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.ui.mapper.displayName

/**
 * Tactical target analysis shot group calculation statistics card.
 * Displays group title, shot count badge, recommended scope/sight turret adjustments,
 * extreme spread size, and angular MOA/MIL measurements.
 */
@Composable
fun TargetGroupStatsCard(
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    result: ShotGroupResult?,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "StatsCardSpringScale"
    )

    BallisticSpecCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        if (result != null) {
            // Header row: Group Title + Shot Count badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val groupTitle = activeGroup?.let { stringResource(R.string.label_group_name_format, it.name) } ?: stringResource(R.string.default_shot_group)
                val groupColor = activeGroup?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary

                Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = groupColor
                )

                BallisticSpecTag(
                    label = stringResource(R.string.label_shots_count, result.shotCount),
                    variant = BallisticSpecTagVariant.TONAL
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hero Sight / Scope Adjustment Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = BallisticIcons.Build,
                        contentDescription = stringResource(R.string.recommended_correction),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = stringResource(R.string.recommended_correction),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )

                        val elevDir = if (result.elevationClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)
                        val windDir = if (result.windageClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left)
                        val frontClicks = result.frontSightElevationClicks

                        val scopeText = if (frontClicks != null) {
                            val frontDir = if (frontClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)
                            stringResource(R.string.front_rear_adjustment_format, frontDir, kotlin.math.abs(frontClicks), windDir, kotlin.math.abs(result.windageClicks))
                        } else {
                            stringResource(
                                R.string.scope_adjustment_format,
                                calibration.turretIncrement.displayName,
                                kotlin.math.abs(result.elevationClicks),
                                elevDir,
                                kotlin.math.abs(result.windageClicks),
                                windDir
                            )
                        }

                        Text(
                            text = scopeText,
                            style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Row: Group Spread & Angular MOA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.label_group_size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val spreadText = if (result.shotCount == 1) {
                        stringResource(R.string.one_shot_zero)
                    } else if (calibration.unit == MeasurementUnit.INCHES) {
                        stringResource(R.string.format_inches_val, result.extremeSpreadInches)
                    } else {
                        stringResource(R.string.format_cm_val, result.extremeSpreadCm)
                    }
                    Text(
                        text = spreadText,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column {
                    Text(
                        text = stringResource(R.string.label_angular_moa),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val moaText = if (result.shotCount == 1) stringResource(R.string.one_shot) else stringResource(R.string.format_moa_val, result.extremeSpreadMOA)
                    Text(
                        text = moaText,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(8.dp)
            ) {
                Icon(
                    imageVector = BallisticIcons.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.empty_impacts_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
