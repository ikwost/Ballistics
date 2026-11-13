package com.eli.ballisticspec.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import java.util.Locale
import kotlin.math.abs

/** Expanded adjustments reserve space below the optic; their touch regions never cover it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandedGlassHudOverlay(
    targetDistDisplay: Int,
    unitSymbol: String,
    windSpeedAverageMps: Float,
    windSpeedUnit: WindSpeedUnit,
    onAdjustDistanceStep: (Float) -> Unit,
    onAdjustWindSpeedStep: (Float) -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    isMetric: Boolean = true,
    onTriggerFire: (() -> Unit)? = null,
    isSimulatingShot: Boolean = false,
    flightTimeSeconds: Float? = null,
    isSimulationAvailable: Boolean = flightTimeSeconds != null && flightTimeSeconds.isFinite() && flightTimeSeconds > 0f,
    solution: SniperFiringSolution? = null,
    onOpenRangeInputSheet: (() -> Unit)? = null,
    onOpenWindSetupSheet: (() -> Unit)? = null
) {
    val rangeStep = if (isMetric) 25f else UnitConverterUtil.convertYardsToMeters(25f)
    val windStep = when (windSpeedUnit) {
        WindSpeedUnit.METERS_PER_SECOND -> 0.5f
        WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mphToMps(1f)
        WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToMps(UnitConverterUtil.kmhToMph(2f))
        WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToMps(UnitConverterUtil.knotsToMph(1f))
    }
    val speed = when (windSpeedUnit) {
        WindSpeedUnit.METERS_PER_SECOND -> windSpeedAverageMps
        WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mpsToMph(windSpeedAverageMps)
        WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToKmh(UnitConverterUtil.mpsToMph(windSpeedAverageMps))
        WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(windSpeedAverageMps))
    }
    val labels = listOf(stringResource(R.string.sniper_target_range_tab), stringResource(R.string.sniper_wind_title))
    val values = listOf("$targetDistDisplay $unitSymbol", "${"%.1f".format(Locale.US, speed)} ${windSpeedUnit.symbol}")
    val sheetCallbacks = listOf(onOpenRangeInputSheet, onOpenWindSetupSheet)
    val sheetLabels = listOf(
        stringResource(R.string.sniper_direct_keypad_input_cd),
        stringResource(R.string.sniper_wind_title)
    )
    val fontScale = LocalDensity.current.fontScale

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (solution != null) {
            val windDir = if (solution.activeWindageAvgAngle >= 0f) "◄" else "►"
            val tofText = stringResource(
                R.string.sniper_flight_time_format,
                "${"%.2f".format(Locale.US, solution.flightTimeSeconds)}s"
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "▲ ${"%.1f".format(Locale.US, abs(solution.activeElevationAngle))} ${solution.angularUnit.name}",
                        style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = "$windDir ${"%.1f".format(Locale.US, abs(solution.activeWindageAvgAngle))} ${solution.angularUnit.name}",
                        style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                    Text(
                        text = tofText,
                        style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxItems = if (maxWidth < 340.dp || fontScale >= 1.5f) 1 else 2
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = maxItems
            ) {
                repeat(2) { index ->
                    val decrease = stringResource(R.string.scale_canvas_format, labels[index], "−")
                    val increase = stringResource(R.string.scale_canvas_format, labels[index], "+")
                    val openSheet = sheetCallbacks[index]
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = { if (index == 0) onAdjustDistanceStep(-rangeStep) else onAdjustWindSpeedStep(-windStep) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics { contentDescription = decrease }
                            ) {
                                Text("−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .then(
                                        if (openSheet != null) {
                                            Modifier.clickable(
                                                role = Role.Button,
                                                onClickLabel = sheetLabels[index],
                                                onClick = openSheet
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = values[index],
                                    style = MaterialTheme.typography.bodyMedium.withTabularDigits(),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            TextButton(
                                onClick = { if (index == 0) onAdjustDistanceStep(rangeStep) else onAdjustWindSpeedStep(windStep) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics { contentDescription = increase }
                            ) {
                                Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (onTriggerFire != null) Arrangement.spacedBy(8.dp) else Arrangement.End
        ) {
            if (onTriggerFire != null) {
                TacticalFireEngagementBar(
                    flightTimeSeconds = flightTimeSeconds,
                    isSimulatingShot = isSimulatingShot,
                    onTriggerFire = onTriggerFire,
                    modifier = Modifier.weight(1f),
                    isSimulationAvailable = isSimulationAvailable
                )
            }
            OutlinedIconButton(
                onClick = onCollapse,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = BallisticIcons.AspectRatio,
                    contentDescription = stringResource(R.string.sniper_collapse_viewer_cd),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
