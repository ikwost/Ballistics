package com.eli.ballisticspec.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.feature.sniper.ui.WindClockMath
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 50% Wind Speed & Vector Card for the co-located bottom deck.
 * Features tactile speed steppers, vector summary, tap to open WindSetupBottomSheet,
 * and long-press to quick-flip direction (left ↔ right).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TacticalWindCard(
    windBracket: WindBracket,
    windSpeedUnit: WindSpeedUnit,
    onAdjustWindSpeedStep: (Float) -> Unit,
    onOpenWindSetupSheet: () -> Unit,
    onQuickFlipDirection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    val stepDeltaMps = when (windSpeedUnit) {
        WindSpeedUnit.METERS_PER_SECOND -> 0.5f
        WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mphToMps(1.0f)
        WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToMps(UnitConverterUtil.kmhToMph(2.0f))
        WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToMps(UnitConverterUtil.knotsToMph(1.0f))
    }

    val stepDisplayValue = when (windSpeedUnit) {
        WindSpeedUnit.METERS_PER_SECOND -> "0.5"
        WindSpeedUnit.KILOMETERS_PER_HOUR -> "2"
        else -> "1"
    }

    fun toDisplaySpeed(mps: Float): Float = when (windSpeedUnit) {
        WindSpeedUnit.METERS_PER_SECOND -> mps
        WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mpsToMph(mps)
        WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(mps))
        WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToKmh(UnitConverterUtil.mpsToMph(mps))
    }

    val avgDisplay = toDisplaySpeed(windBracket.speedAverageMps)
    val gustDisplay = toDisplaySpeed(windBracket.speedGustMps)

    val currentClock = WindClockMath.normalizeClockHour(windBracket.directionClockHour)
    val clockInt = currentClock?.roundToInt()?.let { if (it <= 0 || it > 12) 12 else it }
    val directionLabel = when (clockInt) {
        null -> "—"
        12 -> stringResource(R.string.sniper_wind_headwind)
        6 -> stringResource(R.string.sniper_wind_tailwind)
        3 -> stringResource(R.string.sniper_wind_crosswind_right_to_left)
        9 -> stringResource(R.string.sniper_wind_crosswind_left_to_right)
        in 1..5 -> stringResource(R.string.sniper_wind_right_oblique_format, clockInt)
        else -> stringResource(R.string.sniper_wind_left_oblique_format, clockInt ?: 12)
    }
    val speedLabel = stringResource(R.string.sniper_wind_title)
    val decreaseLabel = stringResource(R.string.scale_canvas_format, speedLabel, "−$stepDisplayValue ${windSpeedUnit.symbol}")
    val increaseLabel = stringResource(R.string.scale_canvas_format, speedLabel, "+$stepDisplayValue ${windSpeedUnit.symbol}")
    val flipLabel = stringResource(R.string.sniper_wind_flip_180_cd)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = directionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    softWrap = true,
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onQuickFlipDirection()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = flipLabel },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dec Stepper
                FilledTonalButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustWindSpeedStep(-stepDeltaMps)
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
                        text = "-$stepDisplayValue",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Center: Tap to open wind setup sheet, Long press to quick-flip direction
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .combinedClickable(
                            onClick = onOpenWindSetupSheet,
                            onLongClickLabel = flipLabel,
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onQuickFlipDirection()
                            }
                        )
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "%.1f".format(Locale.US, avgDisplay),
                            style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = " ${windSpeedUnit.symbol}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.sniper_wind_speed_gust_format,
                            "%.1f".format(Locale.US, avgDisplay), windSpeedUnit.symbol,
                            "%.1f".format(Locale.US, gustDisplay)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        softWrap = true
                    )
                }

                // Inc Stepper
                FilledTonalButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onAdjustWindSpeedStep(stepDeltaMps)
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
                        text = "+$stepDisplayValue",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
