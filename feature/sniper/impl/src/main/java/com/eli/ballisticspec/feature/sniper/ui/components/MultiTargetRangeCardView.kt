package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.Stable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlin.math.roundToInt
import java.util.Locale

/** Screen-owned draft survives layout reflow; modal dismissal still discards unfinished edits. */
@Stable
class RangeCardDraft {
    var visible by mutableStateOf(false)
    var name by mutableStateOf("")
    var distance by mutableStateOf("500")
    var angle by mutableStateOf("0")
}

@Composable
fun rememberRangeCardDraft(): RangeCardDraft = rememberSaveable(saver = listSaver(
    save = { listOf(it.visible.toString(), it.name, it.distance, it.angle) },
    restore = { values -> RangeCardDraft().apply {
        visible = values[0].toBoolean(); name = values[1]; distance = values[2]; angle = values[3]
    } }
)) { RangeCardDraft() }

/**
 * Multi-Target Engagement Matrix / DOPE Range Card.
 * Displays up to 10 sequential targets with immediate 1-tap elevation/wind dialing solutions.
 * 2-Row card structure:
 * - Row 1: Target Name, Distance & Incline badge, and Delete action.
 * - Row 2: Prominent Elevation callout pill & Wind callout pill side-by-side.
 */
@Composable
fun MultiTargetRangeCardView(
    targets: List<RangeCardTarget>,
    activeTargetId: String?,
    isMetric: Boolean,
    onSelectTarget: (String) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onAddTarget: (name: String, distanceMeters: Float, lookAngleDeg: Float) -> Unit,
    modifier: Modifier = Modifier,
    draft: RangeCardDraft = rememberRangeCardDraft(),
    isScrollable: Boolean = true
) {
    var showAddDialog by draft::visible

    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.range_matrix_title_format, targets.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            BallisticSpecButton(
                text = stringResource(R.string.range_add_target),
                onClick = {
                    draft.name = "T${targets.size + 1}"
                    draft.distance = "500"
                    draft.angle = "0"
                    showAddDialog = true
                },
                icon = Icons.Default.Add,
                variant = BallisticSpecButtonVariant.TONAL,
                enabled = targets.size < 10,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (targets.isEmpty()) {
            BallisticSpecCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.range_no_targets),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.range_empty_description),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            val listModifier = if (isScrollable) {
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }
            Column(
                modifier = listModifier,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                targets.forEach { target ->
                    val isActive = target.id == activeTargetId
                    val distLabel = formatRangeLabel(target.distanceMeters, isMetric)

                    val sol = target.solution
                    val elevText = if (sol != null) {
                        "${"%.1f".format(Locale.US, sol.activeElevationAngle)} ${sol.angularUnit.name} (${sol.dialClicksElevation} clk)"
                    } else {
                        "---"
                    }
                    val windText = if (sol != null) {
                        "${"%.1f".format(Locale.US, sol.activeWindageAvgAngle)} ${sol.angularUnit.name}"
                    } else {
                        "---"
                    }

                    BallisticSpecCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelectTarget(target.id) },
                        containerColor = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = if (isActive) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            // Row 1: Target Identity + Distance Badge + Delete Action
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Text(
                                        text = target.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    ) {
                                        Text(
                                            text = distLabel,
                                            style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (target.lookAngleDegrees != 0f) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "(${target.lookAngleDegrees.toInt()}°)",
                                            style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                                            color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onDeleteTarget(target.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.range_delete_target_cd),
                                        tint = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Row 2: 2-Pill DOPE Callouts (Elevation & Windage), stacking cleanly under font scaling
                            val fontScale = LocalDensity.current.fontScale
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val maxItems = if (maxWidth < 260.dp || fontScale >= 1.5f) 1 else 2
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    maxItemsInEachRow = maxItems
                                ) {
                                    // Elevation Pill
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.small,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.range_elevation),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = elevText,
                                                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    // Windage Pill
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.small,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                                        } else {
                                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.range_wind),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = windText,
                                                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var nameInput by draft::name
        var distInput by draft::distance
        var angleInput by draft::angle

        BallisticSpecDialog(
            onDismissRequest = { showAddDialog = false },
            title = stringResource(R.string.range_add_stage_title),
            icon = BallisticIcons.Target,
            confirmText = stringResource(R.string.range_add),
            onConfirm = {
                val rawDist = distInput.toFloatOrNull() ?: 500f
                val distMeters = if (isMetric) rawDist else UnitConverterUtil.convertYardsToMeters(rawDist)
                val angle = angleInput.toFloatOrNull() ?: 0f
                if (!rawDist.isFinite() || rawDist <= 0f || !distMeters.isFinite() || distMeters <= 0f || !angle.isFinite()) return@BallisticSpecDialog
                onAddTarget(nameInput, distMeters, angle)
                showAddDialog = false
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { showAddDialog = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.range_target_name)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                val unitLabel = if (isMetric) stringResource(R.string.unit_meters_label).lowercase() else stringResource(R.string.unit_yards_label).lowercase()
                OutlinedTextField(
                    value = distInput,
                    onValueChange = { distInput = it },
                    label = { Text(stringResource(R.string.range_distance_label_format, unitLabel)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = angleInput,
                    onValueChange = { angleInput = it },
                    label = { Text(stringResource(R.string.range_look_angle)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}


internal fun formatRangeLabel(distanceMeters: Float, isMetric: Boolean): String {
    val suffix = if (isMetric) "m" else "yd"
    if (!distanceMeters.isFinite() || distanceMeters <= 0f) return "\u2014$suffix"
    val converted = if (isMetric) distanceMeters else UnitConverterUtil.convertMetersToYards(distanceMeters)
    if (converted.isFinite() && converted.toDouble() < Int.MAX_VALUE.toDouble()) {
        return "${converted.roundToInt()}$suffix"
    }
    val wide = if (isMetric) distanceMeters.toDouble() else distanceMeters.toDouble() / 0.9144
    return String.format(Locale.US, "%.3e%s", wide, suffix)
}
