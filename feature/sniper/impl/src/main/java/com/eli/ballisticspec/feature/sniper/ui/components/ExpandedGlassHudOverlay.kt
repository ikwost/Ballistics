package com.eli.ballisticspec.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import java.util.Locale

/** Expanded adjustments reserve space below the optic; their touch regions never cover it. */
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
    flightTimeSeconds: Float? = null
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
    val values = listOf("$targetDistDisplay $unitSymbol", "${"%.1f".format(java.util.Locale.US, speed)} ${windSpeedUnit.symbol}")
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(2) { index ->
                val decrease = stringResource(R.string.scale_canvas_format, labels[index], "−")
                val increase = stringResource(R.string.scale_canvas_format, labels[index], "+")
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
                        androidx.compose.material3.TextButton(
                            onClick = { if (index == 0) onAdjustDistanceStep(-rangeStep) else onAdjustWindSpeedStep(-windStep) },
                            modifier = Modifier
                                .size(40.dp)
                                .semantics { contentDescription = decrease }
                        ) {
                            Text("−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = values[index],
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        androidx.compose.material3.TextButton(
                            onClick = { if (index == 0) onAdjustDistanceStep(rangeStep) else onAdjustWindSpeedStep(windStep) },
                            modifier = Modifier
                                .size(40.dp)
                                .semantics { contentDescription = increase }
                        ) {
                            Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (onTriggerFire != null) {
            TacticalFireEngagementBar(
                flightTimeSeconds = flightTimeSeconds,
                isSimulatingShot = isSimulatingShot,
                onTriggerFire = onTriggerFire,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
