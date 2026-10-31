package com.eli.ballisticspec.feature.sniper.ui.match

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.model.TargetEntry
import org.koin.androidx.compose.koinViewModel

@Composable
fun MatchManagementScreen(
    onNavigateBack: () -> Unit,
    onLoadStageIntoSniperHud: (List<TargetEntry>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MatchManagementViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    MatchManagementContent(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onLoadStageIntoSniperHud = onLoadStageIntoSniperHud,
        onCopyExportPayload = { payload ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(
                ClipData.newPlainText(context.getString(R.string.match_qr_clipboard_label), payload)
            )
        },
        modifier = modifier
    )
}

@Composable
internal fun MatchManagementContent(
    state: MatchManagementUiState,
    onAction: (MatchManagementUiAction) -> Unit,
    onNavigateBack: () -> Unit,
    onLoadStageIntoSniperHud: (List<TargetEntry>) -> Unit,
    onCopyExportPayload: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            BallisticSpecTopAppBar(
                title = stringResource(R.string.match_management_title),
                onBackClick = onNavigateBack,
                actions = {
                    BallisticSpecIconButton(
                        icon = Icons.Default.QrCodeScanner,
                        contentDescription = stringResource(R.string.match_import_qr_cd),
                        onClick = { onAction(MatchManagementUiAction.OpenImportDialog) }
                    )
                    IconButton(
                        onClick = { onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(true)) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.match_new_match_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )

            if (state.sectors.isEmpty()) {
                EmptyMatchView(
                    onCreateMatch = { onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(true)) }
                )
            } else {
                // Horizontal Match (Sector) Tabs
                val safeIndex = state.sectors.indexOfFirst { it.sector.id == state.selectedSectorId }
                    .takeIf { it >= 0 }
                    ?.coerceIn(0, (state.sectors.size - 1).coerceAtLeast(0))
                    ?: 0

                ScrollableTabRow(
                    selectedTabIndex = safeIndex,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    indicator = { tabPositions ->
                        val indicatorIndex = safeIndex.coerceIn(0, (tabPositions.size - 1).coerceAtLeast(0))
                        if (tabPositions.isNotEmpty() && indicatorIndex in tabPositions.indices) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[indicatorIndex])
                            )
                        }
                    }
                ) {
                    state.sectors.forEachIndexed { index, sectorWithStages ->
                        Tab(
                            selected = index == safeIndex,
                            onClick = { onAction(MatchManagementUiAction.SelectSector(sectorWithStages.sector.id)) },
                            text = {
                                Text(
                                    text = sectorWithStages.sector.name,
                                    fontWeight = if (index == safeIndex) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                val currentSector = state.sectors.find { it.sector.id == state.selectedSectorId }
                    ?: state.sectors.getOrNull(safeIndex)
                    ?: state.sectors.first()
                SectorDetailView(
                    sectorWithStages = currentSector,
                    expandedStageIds = state.expandedStageIds,
                    isMetric = state.isMetric,
                    windSpeedUnit = state.windSpeedUnit,
                    onToggleStageExpanded = { onAction(MatchManagementUiAction.ToggleStageExpanded(it)) },
                    onDeleteSector = { onAction(MatchManagementUiAction.DeleteSector(it)) },
                    onExportSector = { onAction(MatchManagementUiAction.ExportSector(it)) },
                    onAddStage = { onAction(MatchManagementUiAction.OpenCreateStageDialog(it)) },
                    onDeleteStage = { onAction(MatchManagementUiAction.DeleteStage(it)) },
                    onAddTarget = { onAction(MatchManagementUiAction.OpenCreateTargetDialog(it)) },
                    onDeleteTarget = { onAction(MatchManagementUiAction.DeleteTargetEntry(it)) },
                    onLoadStage = { onLoadStageIntoSniperHud(it) }
                )
            }
        }
    }

    // Dialogs
    if (state.isCreateSectorDialogVisible) {
        CreateSectorDialog(
            onConfirm = { name -> onAction(MatchManagementUiAction.CreateSector(name)) },
            onDismiss = { onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(false)) }
        )
    }

    val targetSectorId = state.targetSectorIdForNewStage
    if (state.isCreateStageDialogVisible && targetSectorId != null) {
        val currentSector = state.sectors.find { it.sector.id == targetSectorId }
        val nextStageNum = (currentSector?.stages?.size ?: 0) + 1
        val defaultCardName = stringResource(R.string.match_default_dope_card_name)
        CreateStageDialog(
            sectorId = targetSectorId,
            suggestedStageName = stringResource(R.string.match_suggested_stage_format, nextStageNum),
            onConfirm = { sectorId, name, timeLimit, desc ->
                onAction(MatchManagementUiAction.CreateStage(sectorId, name, timeLimit, desc, defaultCardName))
            },
            onDismiss = { onAction(MatchManagementUiAction.SetCreateStageDialogVisible(false)) }
        )
    }

    val targetCardId = state.targetCardIdForNewTarget
    if (state.isCreateTargetDialogVisible && targetCardId != null) {
        val currentCard = state.sectors.flatMap { it.stages }.flatMap { it.cards }.find { it.card.id == targetCardId }
        val nextLetter = ('A'.code + (currentCard?.entries?.size ?: 0)).toChar()
        CreateTargetDialog(
            cardId = targetCardId,
            suggestedLabel = stringResource(R.string.match_suggested_target_format, nextLetter.toString()),
            isMetric = state.isMetric,
            windSpeedUnit = state.windSpeedUnit,
            onConfirm = { cardId, label, dist, inc, az, windSpd, windDir ->
                onAction(MatchManagementUiAction.CreateTargetEntry(cardId, label, dist, inc, az, windSpd, windDir))
            },
            onDismiss = { onAction(MatchManagementUiAction.SetCreateTargetDialogVisible(false)) }
        )
    }

    val qrBitmap = state.qrCodeBitmap
    val qrPayload = state.qrCodePayload
    if (state.isExportDialogVisible && qrBitmap != null && qrPayload != null) {
        ExportQrDialog(
            qrBitmap = qrBitmap,
            payload = qrPayload,
            onCopy = { onCopyExportPayload(qrPayload) },
            onDismiss = { onAction(MatchManagementUiAction.DismissExportDialog) }
        )
    }

    if (state.isImportDialogVisible) {
        ImportMatchDialog(
            onImport = { onAction(MatchManagementUiAction.ImportSector(it)) },
            onDismiss = { onAction(MatchManagementUiAction.DismissImportDialog) }
        )
    }
}

@Composable
private fun EmptyMatchView(
    onCreateMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = BallisticIcons.Layers,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.match_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.match_empty_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        BallisticSpecButton(
            text = stringResource(R.string.match_create_first_button),
            onClick = onCreateMatch,
            icon = Icons.Default.Add
        )
    }
}
