package com.eli.ballisticspec.core.ui.components.turret

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticAnimatedCounter
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Presentation-only tactical scope turret dial tile presenting elevation or windage corrections.
 * Designed with physical optic dial aesthetics: knurled rim accents, large high-contrast numbers,
 * dynamic rotational guidance (CCW/CW), and interactive tap-to-confirm with haptic feedback.
 */
@Composable
fun BallisticTurretDialTile(
    title: String,
    subtitle: String,
    clicks: Int,
    directionIcon: ImageVector?,
    directionLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    rotationalGuide: String = "",
    subtensionText: String = "",
    isConfirmed: Boolean = false,
    isClockwise: Boolean? = null,
    onToggleConfirm: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (isConfirmed) {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = BallisticMotion.fastEffectsSpring(),
        label = "TurretContainerColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isConfirmed) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        } else {
            accentColor.copy(alpha = 0.35f)
        },
        animationSpec = BallisticMotion.fastEffectsSpring(),
        label = "TurretBorderColor"
    )

    Surface(
        modifier = modifier
            .bounceClick(interactionSource = interactionSource, pressedScale = 0.96f)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleConfirm()
            },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Scope Turret Dial Hash Marks (Cosmetic Detail)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(3.dp)
            ) {
                val tickCount = 9
                val step = size.width / (tickCount - 1)
                for (i in 0 until tickCount) {
                    val x = i * step
                    drawLine(
                        color = accentColor.copy(alpha = 0.5f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 2f
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dial Header: Title & Subtitle
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = if (isConfirmed) MaterialTheme.colorScheme.primary else accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Direction Indicator & Large Click Digit
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (directionIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isConfirmed) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                else accentColor.copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = directionIcon,
                            contentDescription = directionLabel,
                            tint = if (isConfirmed) MaterialTheme.colorScheme.primary else accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                }

                // Rolling Large Click Counter
                BallisticAnimatedCounter(
                    value = abs(clicks).toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 32.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Direction Text
            val dirText = if (directionIcon == null || directionLabel.isBlank()) {
                stringResource(R.string.turret_zeroed_title)
            } else {
                directionLabel.uppercase()
            }

            Text(
                text = dirText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                ),
                fontWeight = FontWeight.Black,
                color = if (isConfirmed) MaterialTheme.colorScheme.primary else accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Rotational Guidance Badge (e.g. Turn CCW)
            if (rotationalGuide.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        if (isClockwise != null) {
                            Icon(
                                imageVector = Icons.Filled.RotateRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(11.dp)
                                    .testTag("t17-turret-rotation")
                                    .graphicsLayer {
                                        if (!isClockwise) {
                                            scaleX = -1f
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = rotationalGuide,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Angular Subtension Text (+1.00 MOA / 1.05 in)
            if (subtensionText.isNotBlank()) {
                Text(
                    text = subtensionText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Interactive Confirm / Dialed Toggle Pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isConfirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (isConfirmed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (isConfirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isConfirmed) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (isConfirmed) stringResource(R.string.btn_dialed_confirmed) else stringResource(R.string.btn_mark_dialed),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (isConfirmed) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Presentation-only large rotary dial card for tactical turret adjustments.
 * Responsive knob scaling with knurled gripping grooves and unmerged single-text click count.
 */
@Composable
fun BallisticTurretKnobCard(
    title: String,
    direction: String,
    clicks: Int,
    angularValueText: String,
    modifier: Modifier = Modifier,
    revLabel: String = "",
    subLabel: String = "",
    isDialed: Boolean = false,
    onToggleDialed: () -> Unit = {}
) {
    val borderColor = if (isDialed) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val bgColor = if (isDialed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Responsive Tactical Knob Ring
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val knobDiameter = (maxWidth * 0.65f).coerceIn(70.dp, 88.dp)
                val outlineColor = MaterialTheme.colorScheme.outlineVariant

                Box(
                    modifier = Modifier.size(knobDiameter),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(knobDiameter)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 3.dp.toPx()

                        // Outer dial body
                        drawCircle(
                            color = outlineColor.copy(alpha = 0.35f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        // 12 Knurled Gripping Grooves
                        for (i in 0 until 12) {
                            val angle = (i * 30.0 - 90.0) * (PI / 180.0)
                            val outerX = center.x + radius * cos(angle).toFloat()
                            val outerY = center.y + radius * sin(angle).toFloat()
                            val innerX = center.x + (radius - 4.dp.toPx()) * cos(angle).toFloat()
                            val innerY = center.y + (radius - 4.dp.toPx()) * sin(angle).toFloat()

                            drawLine(
                                color = outlineColor.copy(alpha = 0.7f),
                                start = Offset(innerX, innerY),
                                end = Offset(outerX, outerY),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = direction,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$clicks",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.sniper_turret_clicks_short),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Angle representation with tabular digits
            Text(
                text = angularValueText,
                style = MaterialTheme.typography.titleSmall.withTabularDigits(),
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )

            if (revLabel.isNotEmpty()) {
                Text(
                    text = revLabel,
                    style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (subLabel.isNotEmpty()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // "Dialed" Toggle Button
            BallisticSpecButton(
                text = stringResource(if (isDialed) R.string.sniper_turret_dialed else R.string.sniper_turret_tap_dialed),
                onClick = onToggleDialed,
                variant = if (isDialed) BallisticSpecButtonVariant.PRIMARY else BallisticSpecButtonVariant.TONAL,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = CircleShape
            )
        }
    }
}
