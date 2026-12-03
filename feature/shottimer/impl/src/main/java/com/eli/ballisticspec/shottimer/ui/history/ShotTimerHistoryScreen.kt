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
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ShotTimerHistoryRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToHitFactor: ((initialTimeSeconds: Double, initialShotsCount: Int, sessionId: String?) -> Unit)? = null,
    viewModel: ShotTimerHistoryViewModel = metroViewModel()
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

