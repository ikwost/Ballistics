package com.eli.ballisticspec.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 50% Target Range Card for the co-located bottom deck.
 * Features tactile coarse steppers and direct tap-to-keypad activation.
 */
@Composable
fun TacticalRangeCard(
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    isMetric: Boolean,
    onAdjustDistanceStep: (Float) -> Unit,
    onOpenDirectInput: () -> Unit,
    modifier: Modifier = Modifier,
    stepDelta: Float = 25f
) {
    val view = LocalView.current
    val rangeLabel = stringResource(R.string.sniper_target_range_tab)
    val decreaseLabel = stringResource(R.string.scale_canvas_format, rangeLabel, "−${stepDelta.toInt()} $unitSymbol")
    val increaseLabel = stringResource(R.string.scale_canvas_format, rangeLabel, "+${stepDelta.toInt()} $unitSymbol")

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dec Stepper
            FilledTonalButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    val delta = if (isMetric) -stepDelta else -UnitConverterUtil.convertYardsToMeters(stepDelta)
                    onAdjustDistanceStep(delta)
                },
                modifier = Modifier.size(width = 48.dp, height = 48.dp).semantics { contentDescription = decreaseLabel },
                shape = RoundedCornerShape(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "-${stepDelta.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Center: Tap to open direct numeric keypad sheet
            val directInputCd = stringResource(R.string.sniper_direct_keypad_input_cd)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClickLabel = directInputCd) { onOpenDirectInput() }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sniper_target_range_tab),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.Dialpad,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }

                val metersInInt = targetDistM.isFinite() &&
                    targetDistM.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()
                val yardsFloat = UnitConverterUtil.convertMetersToYards(targetDistM)
                val yardsInInt = targetDistM.isFinite() && yardsFloat.isFinite() &&
                    yardsFloat.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()
                val metersLabel = when {
                    !targetDistM.isFinite() -> "—"
                    metersInInt -> if (isMetric) targetDistDisplay.toString() else targetDistM.roundToInt().toString()
                    else -> String.format(Locale.US, "%.3e", targetDistM.toDouble())
                }
                val yardsLabel = when {
                    !targetDistM.isFinite() -> "—"
                    yardsInInt -> if (!isMetric) targetDistDisplay.toString() else targetDistYards.toString()
                    else -> String.format(Locale.US, "%.3e", targetDistM.toDouble() / 0.9144)
                }
                val primaryNum = if (isMetric) metersLabel else yardsLabel
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = primaryNum,
                        style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = " $unitSymbol",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                val secondaryDist = if (isMetric) "$yardsLabel yd" else "$metersLabel m"
                Text(
                    text = secondaryDist,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Inc Stepper
            FilledTonalButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    val delta = if (isMetric) stepDelta else UnitConverterUtil.convertYardsToMeters(stepDelta)
                    onAdjustDistanceStep(delta)
                },
                modifier = Modifier.size(width = 48.dp, height = 48.dp).semantics { contentDescription = increaseLabel },
                shape = RoundedCornerShape(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "+${stepDelta.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
