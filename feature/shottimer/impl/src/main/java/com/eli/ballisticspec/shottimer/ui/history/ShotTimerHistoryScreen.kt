package com.eli.ballisticspec.shottimer.ui.history

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecEmptyState
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ShotTimerHistoryRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToHitFactor: ((initialTimeSeconds: Double, initialShotsCount: Int, sessionId: String?) -> Unit)? = null,
    viewModel: ShotTimerHistoryViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ShotTimerHistoryScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onNavigateToHitFactor = onNavigateToHitFactor,
        modifier = modifier
    )
}

@Composable
fun ShotTimerHistoryScreen(
    uiState: ShotTimerHistoryUiState,
    onAction: (ShotTimerHistoryUiAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToHitFactor: ((initialTimeSeconds: Double, initialShotsCount: Int, sessionId: String?) -> Unit)? = null
) {
    var sessionToDelete by remember { mutableStateOf<ShotTimerSession?>(null) }

    BallisticBackground(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                BallisticSpecTopAppBar(
                    title = stringResource(R.string.shot_timer_history_title),
                    onBackClick = onNavigateBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                when (uiState) {
                    is ShotTimerHistoryUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is ShotTimerHistoryUiState.Success -> {
                        if (uiState.sessions.isEmpty()) {
                            BallisticSpecEmptyState(
                                title = stringResource(R.string.shot_timer_no_drills_title),
                                subtitle = stringResource(R.string.shot_timer_no_drills_desc),
                                icon = BallisticIcons.Analytics,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.sessions,
                                    key = { it.id },
                                    contentType = { "session_card" }
                                ) { session ->
                                    ShotHistorySessionCard(
                                        session = session,
                                        onDeleteClick = { sessionToDelete = session },
                                        onHitFactorClick = {
                                            onNavigateToHitFactor?.invoke(
                                                session.totalTimeMillis / 1000.0,
                                                session.shotCount,
                                                session.id
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    sessionToDelete?.let { session ->
        BallisticSpecDialog(
            onDismissRequest = { sessionToDelete = null },
            title = stringResource(R.string.shot_timer_delete_dialog_title),
            icon = BallisticIcons.Delete,
            message = stringResource(R.string.shot_timer_delete_dialog_msg, session.title),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                onAction(ShotTimerHistoryUiAction.DeleteSession(session.id))
                sessionToDelete = null
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { sessionToDelete = null }
        )
    }
}

internal fun buildShotTimerHistoryReport(
    session: ShotTimerSession,
    format: (Int, Array<out Any>) -> String
): String {
    fun text(key: Int, vararg args: Any): String = format(key, args)
    val sb = StringBuilder()
    sb.appendLine(text(R.string.shot_timer_report_title))
    sb.appendLine(text(R.string.shot_timer_drill_prefix, session.title))
    if (!session.profileName.isNullOrBlank()) {
        sb.appendLine(text(R.string.shot_timer_report_firearm_format, checkNotNull(session.profileName)))
    }
    val totalSec = String.format(Locale.US, "%.2fs", session.totalTimeMillis / 1000.0)
    sb.appendLine(text(R.string.shot_timer_report_summary_format, totalSec, session.shotCount))
    if (session.firstShotMillis > 0) {
        sb.appendLine(text(R.string.shot_timer_report_draw_format, String.format(Locale.US, "%.2fs", session.firstShotMillis / 1000.0)))
    }
    if (session.bestSplitMillis > 0) {
        sb.appendLine(text(R.string.shot_timer_report_split_summary_format,
            String.format(Locale.US, "%.2fs", session.bestSplitMillis / 1000.0),
            String.format(Locale.US, "%.2fs", session.averageSplitMillis / 1000.0)))
    }
    val par = session.parTimeMillis
    if (par != null) {
        sb.appendLine(text(R.string.shot_timer_par_time) + ": " + String.format(Locale.US, "%.2fs", par / 1000.0))
    }
    sb.appendLine("\n" + text(R.string.shot_timer_detailed_splits))
    session.shots.forEach { shot ->
        val splitSec = if (shot.shotNumber == 1) {
            text(R.string.shot_timer_first_shot_split_format, shot.splitTimeMillis / 1000.0)
        } else {
            text(R.string.shot_timer_subsequent_split_format, shot.splitTimeMillis / 1000.0)
        }
        val totalTime = String.format(Locale.US, "%.2fs", shot.absoluteTimeMillis / 1000.0)
        val lateTag = if (shot.isLate) " [" + text(R.string.shot_timer_badge_late) + "]" else ""
        sb.appendLine(text(R.string.shot_timer_report_shot_line_format,
            text(R.string.shot_timer_shot_num_format, shot.shotNumber), splitSec, totalTime, lateTag))
    }
    return sb.toString()
}

@Composable
private fun ShotHistorySessionCard(
    session: ShotTimerSession,
    onDeleteClick: () -> Unit,
    onHitFactorClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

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

            // Metrics Row
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricColumn(stringResource(R.string.shot_timer_col_time), String.format(Locale.US, "%.2fs", session.totalTimeMillis / 1000.0))
                    MetricColumn(stringResource(R.string.shot_timer_shots), "${session.shotCount}")
                    MetricColumn(stringResource(R.string.shot_timer_first_shot), String.format(Locale.US, "%.2fs", session.firstShotMillis / 1000.0))
                    MetricColumn(stringResource(R.string.shot_timer_best_split), String.format(Locale.US, "%.2fs", session.bestSplitMillis / 1000.0))
                    MetricColumn(stringResource(R.string.shot_timer_avg_split), String.format(Locale.US, "%.2fs", session.averageSplitMillis / 1000.0))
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.shot_timer_col_shot_num),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(48.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Start
                        )
                        Text(
                            text = stringResource(R.string.shot_timer_split),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.shot_timer_col_total_time),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(95.dp)
                        )
                    }

                    session.shots.forEach { shot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, stringResource(R.string.shot_timer_shot_num_format), shot.shotNumber),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(48.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Start
                            )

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
                                            shape = androidx.compose.foundation.shape.CircleShape,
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
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.width(95.dp)
                            ) {
                                if (shot.isLate) {
                                    Surface(
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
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
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onHitFactorClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = BallisticIcons.Balance,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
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
                        id = "1",
                        title = "Bill Drill - 6 shots",
                        timestampEpochMillis = 1700000000000L,
                        totalTimeMillis = 2450L,
                        shotCount = 6,
                        firstShotMillis = 1200L,
                        bestSplitMillis = 220L,
                        worstSplitMillis = 300L,
                        averageSplitMillis = 250L,
                        shots = persistentListOf(
                            ShotRecord(id = "1", sessionId = "1", shotNumber = 1, absoluteTimeMillis = 1200L, splitTimeMillis = 1200L),
                            ShotRecord(id = "2", sessionId = "1", shotNumber = 2, absoluteTimeMillis = 1450L, splitTimeMillis = 250L),
                            ShotRecord(id = "3", sessionId = "1", shotNumber = 3, absoluteTimeMillis = 1680L, splitTimeMillis = 230L),
                            ShotRecord(id = "4", sessionId = "1", shotNumber = 4, absoluteTimeMillis = 1900L, splitTimeMillis = 220L),
                            ShotRecord(id = "5", sessionId = "1", shotNumber = 5, absoluteTimeMillis = 2150L, splitTimeMillis = 250L),
                            ShotRecord(id = "6", sessionId = "1", shotNumber = 6, absoluteTimeMillis = 2450L, splitTimeMillis = 300L)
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
            uiState = ShotTimerHistoryUiState.Success(
                sessions = persistentListOf()
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

