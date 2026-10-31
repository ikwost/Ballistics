package com.eli.ballisticspec.shottimer.ui.history

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import kotlinx.collections.immutable.persistentListOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ShotHistorySessionCard(
    session: ShotTimerSession,
    onDeleteClick: () -> Unit,
    onHitFactorClick: () -> Unit
) {
    var expanded by rememberSaveable(session.id) { mutableStateOf(false) }
    val expandAction = stringResource(if (expanded) R.string.btn_collapse_details else R.string.btn_expand_details)

    val formattedDate = remember(session.timestampEpochMillis) {
        SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault()).format(Date(session.timestampEpochMillis))
    }

    val context = LocalContext.current
    val onShareClick: () -> Unit = {
        val report = buildShotTimerHistoryReport(session) { key, args ->
            String.format(Locale.US, context.getString(key), *args)
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, report)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.shot_timer_share_drill_title)))
    }

    BallisticSpecCard(
        onClick = { expanded = !expanded },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_card_${session.id}")
            .semantics {
                onClick(label = expandAction) { expanded = !expanded; true }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BallisticSpecIconButton(
                        icon = BallisticIcons.Share,
                        contentDescription = stringResource(R.string.shot_timer_share_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onShareClick
                    )

                    BallisticSpecIconButton(
                        icon = BallisticIcons.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDeleteClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Keep all metrics readable as available width and font size change.
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    val spacing = 12.dp
                    val minimumCellWidth = 88.dp * LocalDensity.current.fontScale
                    val columnCount = ((maxWidth + spacing) / (minimumCellWidth + spacing))
                        .toInt().coerceIn(1, 5)
                    val metrics = listOf(
                        stringResource(R.string.shot_timer_col_time) to String.format(Locale.US, "%.2fs", session.totalTimeMillis / 1000.0),
                        stringResource(R.string.shot_timer_shots) to "${session.shotCount}",
                        stringResource(R.string.shot_timer_first_shot) to String.format(Locale.US, "%.2fs", session.firstShotMillis / 1000.0),
                        stringResource(R.string.shot_timer_best_split) to String.format(Locale.US, "%.2fs", session.bestSplitMillis / 1000.0),
                        stringResource(R.string.shot_timer_avg_split) to String.format(Locale.US, "%.2fs", session.averageSplitMillis / 1000.0)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                        metrics.chunked(columnCount).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                                row.forEach { (label, value) ->
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        MetricColumn(label, value)
                                    }
                                }
                                repeat(columnCount - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }

            if (!session.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.shot_timer_notes_label, session.notes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(expandAction, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Icon(BallisticIcons.ArrowDropDown, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp).rotate(if (expanded) 180f else 0f))
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.shot_timer_detailed_splits),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // Split Table Header
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.shot_timer_col_shot_num), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp), textAlign = TextAlign.Start)
                        Text(text = stringResource(R.string.shot_timer_split), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        Text(text = stringResource(R.string.shot_timer_col_total_time), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(95.dp))
                    }

                    session.shots.forEach { shot ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = String.format(Locale.US, stringResource(R.string.shot_timer_shot_num_format), shot.shotNumber), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(48.dp), textAlign = TextAlign.Start)

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (shot.shotNumber == 1) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.2fs", shot.splitTimeMillis / 1000.0),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.shot_timer_badge_first),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = String.format(Locale.US, "+%.2fs", shot.splitTimeMillis / 1000.0),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.width(95.dp)
                            ) {
                                if (shot.isLate) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.errorContainer) {
                                        Text(
                                            text = stringResource(R.string.shot_timer_badge_late),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }

                                Text(
                                    text = String.format(Locale.US, "%.2fs", shot.absoluteTimeMillis / 1000.0),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (shot.isLate) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onHitFactorClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = BallisticIcons.Balance, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.shot_timer_calculate_hf_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun ShotTimerHistoryScreenLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotTimerHistoryScreen(
            uiState = ShotTimerHistoryUiState.Success(
                sessions = persistentListOf(
                    ShotTimerSession(
                        id = "1", title = "Bill Drill - 6 shots", timestampEpochMillis = 1700000000000L,
                        totalTimeMillis = 2450L, shotCount = 6, firstShotMillis = 1200L,
                        bestSplitMillis = 220L, worstSplitMillis = 300L, averageSplitMillis = 250L,
                        shots = persistentListOf(
                            ShotRecord("1", "1", 1, 1200L, 1200L),
                            ShotRecord("2", "1", 2, 250L, 1450L),
                            ShotRecord("3", "1", 3, 230L, 1680L),
                            ShotRecord("4", "1", 4, 220L, 1900L),
                            ShotRecord("5", "1", 5, 250L, 2150L),
                            ShotRecord("6", "1", 6, 300L, 2450L)
                        ),
                        notes = "Clean run on A-zone"
                    )
                )
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview(name = "Dark Mode - Empty", showBackground = true)
@Composable
private fun ShotTimerHistoryScreenEmptyDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerHistoryScreen(
            uiState = ShotTimerHistoryUiState.Success(sessions = persistentListOf()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
