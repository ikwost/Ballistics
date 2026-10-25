package com.eli.ballisticspec.feature.sniper.ui.match

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@Composable
fun MatchManagementScreen(
    onNavigateBack: () -> Unit,
    onLoadStageIntoSniperHud: (List<TargetEntry>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MatchManagementViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BallisticBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            BallisticSpecTopAppBar(
                title = stringResource(R.string.match_management_title),
                onBackClick = onNavigateBack,
                actions = {
                    BallisticSpecIconButton(
                        icon = Icons.Default.QrCodeScanner,
                        contentDescription = stringResource(R.string.match_import_qr_cd),
                        onClick = { viewModel.onAction(MatchManagementUiAction.OpenImportDialog) }
                    )
                    IconButton(
                        onClick = { viewModel.onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(true)) }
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
                    onCreateMatch = { viewModel.onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(true)) }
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
                            onClick = { viewModel.onAction(MatchManagementUiAction.SelectSector(sectorWithStages.sector.id)) },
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
                    onToggleStageExpanded = { viewModel.onAction(MatchManagementUiAction.ToggleStageExpanded(it)) },
                    onDeleteSector = { viewModel.onAction(MatchManagementUiAction.DeleteSector(it)) },
                    onExportSector = { viewModel.onAction(MatchManagementUiAction.ExportSector(it)) },
                    onAddStage = { viewModel.onAction(MatchManagementUiAction.OpenCreateStageDialog(it)) },
                    onDeleteStage = { viewModel.onAction(MatchManagementUiAction.DeleteStage(it)) },
                    onAddTarget = { viewModel.onAction(MatchManagementUiAction.OpenCreateTargetDialog(it)) },
                    onDeleteTarget = { viewModel.onAction(MatchManagementUiAction.DeleteTargetEntry(it)) },
                    onLoadStage = { onLoadStageIntoSniperHud(it) }
                )
            }
        }
    }

    // Dialogs
    if (state.isCreateSectorDialogVisible) {
        CreateSectorDialog(
            onConfirm = { name -> viewModel.onAction(MatchManagementUiAction.CreateSector(name)) },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(false)) }
        )
    }

    if (state.isCreateStageDialogVisible && state.targetSectorIdForNewStage != null) {
        val currentSector = state.sectors.find { it.sector.id == state.targetSectorIdForNewStage }
        val nextStageNum = (currentSector?.stages?.size ?: 0) + 1
        val defaultCardName = stringResource(R.string.match_default_dope_card_name)
        CreateStageDialog(
            sectorId = state.targetSectorIdForNewStage!!,
            suggestedStageName = stringResource(R.string.match_suggested_stage_format, nextStageNum),
            onConfirm = { sectorId, name, timeLimit, desc ->
                viewModel.onAction(MatchManagementUiAction.CreateStage(sectorId, name, timeLimit, desc, defaultCardName))
            },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.SetCreateStageDialogVisible(false)) }
        )
    }

    if (state.isCreateTargetDialogVisible && state.targetCardIdForNewTarget != null) {
        val currentCard = state.sectors.flatMap { it.stages }.flatMap { it.cards }.find { it.card.id == state.targetCardIdForNewTarget }
        val nextLetter = ('A'.code + (currentCard?.entries?.size ?: 0)).toChar()
        CreateTargetDialog(
            cardId = state.targetCardIdForNewTarget!!,
            suggestedLabel = stringResource(R.string.match_suggested_target_format, nextLetter.toString()),
            isMetric = state.isMetric,
            windSpeedUnit = state.windSpeedUnit,
            onConfirm = { cardId, label, dist, inc, az, windSpd, windDir ->
                viewModel.onAction(MatchManagementUiAction.CreateTargetEntry(cardId, label, dist, inc, az, windSpd, windDir))
            },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.SetCreateTargetDialogVisible(false)) }
        )
    }

    if (state.isExportDialogVisible && state.qrCodeBitmap != null && state.qrCodePayload != null) {
        ExportQrDialog(
            qrBitmap = state.qrCodeBitmap!!,
            payload = state.qrCodePayload!!,
            onCopy = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.match_qr_clipboard_label), state.qrCodePayload))
            },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.DismissExportDialog) }
        )
    }

    if (state.isImportDialogVisible) {
        ImportMatchDialog(
            onImport = { viewModel.onAction(MatchManagementUiAction.ImportSector(it)) },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.DismissImportDialog) }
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

@Composable
private fun SectorDetailView(
    sectorWithStages: SectorWithStages,
    expandedStageIds: Set<String>,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onToggleStageExpanded: (String) -> Unit,
    onDeleteSector: (String) -> Unit,
    onExportSector: (SectorWithStages) -> Unit,
    onAddStage: (String) -> Unit,
    onDeleteStage: (String) -> Unit,
    onAddTarget: (String) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onLoadStage: (List<TargetEntry>) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sector Header Card
        item {
            BallisticSpecCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sectorWithStages.sector.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.match_stages_programmed_format, sectorWithStages.stages.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BallisticSpecButton(
                                text = stringResource(R.string.match_export_qr_button),
                                onClick = { onExportSector(sectorWithStages) },
                                icon = Icons.Default.QrCode,
                                variant = BallisticSpecButtonVariant.TONAL,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            )

                            IconButton(onClick = { onDeleteSector(sectorWithStages.sector.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.match_delete_match_cd),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    BallisticSpecButton(
                        text = stringResource(R.string.match_add_stage_button),
                        onClick = { onAddStage(sectorWithStages.sector.id) },
                        icon = Icons.Default.Add,
                        variant = BallisticSpecButtonVariant.OUTLINED,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Stages List
        items(sectorWithStages.stages, key = { it.stage.id }) { stageWithCards ->
            val isExpanded = expandedStageIds.contains(stageWithCards.stage.id)
            StageCardItem(
                stageWithCards = stageWithCards,
                isExpanded = isExpanded,
                isMetric = isMetric,
                windSpeedUnit = windSpeedUnit,
                onToggleExpand = { onToggleStageExpanded(stageWithCards.stage.id) },
                onDeleteStage = { onDeleteStage(stageWithCards.stage.id) },
                onAddTarget = { cardId -> onAddTarget(cardId) },
                onDeleteTarget = onDeleteTarget,
                onLoadStage = {
                    val allEntries = stageWithCards.cards.flatMap { it.entries }
                    onLoadStage(allEntries)
                }
            )
        }
    }
}

@Composable
private fun StageCardItem(
    stageWithCards: StageWithCards,
    isExpanded: Boolean,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onToggleExpand: () -> Unit,
    onDeleteStage: () -> Unit,
    onAddTarget: (String) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onLoadStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stage = stageWithCards.stage
    val totalTargets = stageWithCards.cards.sumOf { it.entries.size }

    BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stage.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.match_stage_time_targets_format, stage.timeLimitSeconds, totalTargets),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (stage.description.isNotBlank()) {
                        Text(
                            text = stage.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (totalTargets > 0) {
                        BallisticSpecButton(
                            text = stringResource(R.string.match_stage_engage_button),
                            onClick = onLoadStage,
                            icon = Icons.Default.PlayArrow,
                            variant = BallisticSpecButtonVariant.TONAL,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    IconButton(onClick = onDeleteStage) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.match_delete_stage_cd),
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }

                    IconButton(onClick = onToggleExpand) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) stringResource(R.string.match_stage_collapse_cd) else stringResource(R.string.match_stage_expand_cd)
                        )
                    }
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                stageWithCards.cards.forEach { cardWithEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cardWithEntries.card.cardName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        BallisticSpecButton(
                            text = stringResource(R.string.match_add_target_button),
                            onClick = { onAddTarget(cardWithEntries.card.id) },
                            icon = Icons.Default.Add,
                            variant = BallisticSpecButtonVariant.TONAL,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (cardWithEntries.entries.isEmpty()) {
                        Text(
                            text = stringResource(R.string.match_no_targets_in_card),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            cardWithEntries.entries.forEach { entry ->
                                TargetEntryRow(
                                    entry = entry,
                                    isMetric = isMetric,
                                    windSpeedUnit = windSpeedUnit,
                                    onDelete = { onDeleteTarget(entry.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TargetEntryRow(
    entry: TargetEntry,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val distLabel = if (isMetric) {
        "${entry.distanceMeters.roundToInt()}m"
    } else {
        "${UnitConverterUtil.convertMetersToYards(entry.distanceMeters).roundToInt()}yd"
    }

    val windLabel = stringResource(R.string.unit_wind_speed)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val angleInfo = buildString {
                    append(distLabel)
                    if (entry.inclinationDegrees != 0f) append(" • ${entry.inclinationDegrees.toInt()}°")
                    if (entry.azimuthDegrees != 0f) append(" • Az ${entry.azimuthDegrees.toInt()}°")
                    entry.windSpeedMps?.let { wind -> append(" \u2022 $windLabel ${formatMatchWind(wind, windSpeedUnit)} ${windSpeedUnit.symbol}") }
                }
                Text(
                    text = angleInfo,
                    style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.match_delete_target_cd),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun CreateSectorDialog(
    onConfirm: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var matchName by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }
    val isBlank = matchName.isBlank()
    val errorText = if (touched && isBlank) stringResource(R.string.match_name_empty_error) else null

    BallisticSpecDialog(
        title = stringResource(R.string.match_create_match_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_create_button),
        confirmEnabled = !isBlank,
        onConfirm = {
            if (!isBlank) {
                onConfirm(matchName.trim())
            } else {
                touched = true
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BallisticSpecTextField(
                value = matchName,
                onValueChange = {
                    matchName = it
                    touched = true
                },
                errorText = errorText,
                label = stringResource(R.string.match_name_label),
                placeholder = stringResource(R.string.match_name_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CreateStageDialog(
    sectorId: String,
    suggestedStageName: String = "",
    onConfirm: (sectorId: String, name: String, timeLimitSeconds: Int, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var stageName by remember { mutableStateOf(suggestedStageName) }
    var timeLimitText by remember { mutableStateOf("90") }
    var description by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }

    val isStageNameValid = stageName.isNotBlank()
    val stageNameError = if (touched && !isStageNameValid) stringResource(R.string.match_stage_name_empty_error) else null

    val timeLimit = timeLimitText.toIntOrNull()
    val timeLimitError = when {
        timeLimitText.isBlank() -> stringResource(R.string.match_time_limit_required_error)
        timeLimit == null -> stringResource(R.string.match_invalid_number_error)
        timeLimit <= 0 || timeLimit > 3600 -> stringResource(R.string.match_time_limit_range_error)
        else -> null
    }

    val isFormValid = isStageNameValid && timeLimitError == null

    BallisticSpecDialog(
        title = stringResource(R.string.match_add_stage_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_add_button),
        confirmEnabled = isFormValid,
        onConfirm = {
            if (isFormValid && timeLimit != null) {
                onConfirm(sectorId, stageName.trim(), timeLimit, description.trim())
            } else {
                touched = true
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTextField(
                value = stageName,
                onValueChange = {
                    stageName = it
                    touched = true
                },
                errorText = stageNameError,
                label = stringResource(R.string.match_stage_name_label),
                placeholder = stringResource(R.string.match_stage_name_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = timeLimitText,
                onValueChange = { timeLimitText = it },
                label = stringResource(R.string.match_time_limit_label),
                unit = "s",
                isNumericOnly = true,
                allowDecimals = false,
                errorText = timeLimitError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.match_stage_description_label),
                placeholder = stringResource(R.string.match_stage_description_placeholder),
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun CreateTargetDialog(
    cardId: String,
    suggestedLabel: String = "Target A",
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onConfirm: (cardId: String, label: String, dist: Float, inc: Float, az: Float, windSpd: Float?, windDir: Float?) -> Unit,
    onDismiss: () -> Unit
) {
    key(cardId) {
        CreateTargetDialogContent(cardId, suggestedLabel, isMetric, windSpeedUnit, onConfirm, onDismiss)
    }
}

@Composable
private fun CreateTargetDialogContent(
    cardId: String,
    suggestedLabel: String,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit,
    onConfirm: (String, String, Float, Float, Float, Float?, Float?) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(suggestedLabel) }
    var distText by remember { mutableStateOf(if (isMetric) "500" else "550") }
    var incText by remember { mutableStateOf("0") }
    var azText by remember { mutableStateOf("0") }
    val windDraft = remember { MatchWindDraft(windSpeedUnit) }
    windDraft.represent(windSpeedUnit)
    DisposableEffect(windDraft) { onDispose { windDraft.invalidate() } }
    val windSnapshot = windDraft.snapshot
    val windToken = windDraft.token()
    var touched by remember { mutableStateOf(false) }

    val distUnit = if (isMetric) "m" else "yd"

    val isLabelValid = label.isNotBlank()
    val labelError = if (touched && !isLabelValid) stringResource(R.string.match_target_empty_error) else null

    val distVal = distText.toFloatOrNull()
    val distError = when {
        distText.isBlank() -> stringResource(R.string.match_distance_required_error)
        distVal == null -> stringResource(R.string.match_invalid_number_error)
        distVal < 1f || distVal > 5000f -> stringResource(R.string.match_distance_range_format, distUnit)
        else -> null
    }

    val incVal = incText.toFloatOrNull()
    val incError = when {
        incText.isBlank() -> stringResource(R.string.match_incline_required_error)
        incVal == null -> stringResource(R.string.match_invalid_number_error)
        incVal < -89f || incVal > 89f -> stringResource(R.string.match_incline_range_error)
        else -> null
    }

    val azVal = azText.toFloatOrNull()
    val azError = when {
        azText.isBlank() -> stringResource(R.string.match_azimuth_required_error)
        azVal == null -> stringResource(R.string.match_invalid_number_error)
        azVal < 0f || azVal > 360f -> stringResource(R.string.match_azimuth_range_error)
        else -> null
    }

    val windError = if (windSnapshot.valid) null else stringResource(R.string.match_wind_range_error)

    val isFormValid = isLabelValid && distError == null && incError == null && azError == null && windError == null

    BallisticSpecDialog(
        title = stringResource(R.string.match_add_target_title),
        onDismissRequest = { windDraft.invalidate(); onDismiss() },
        confirmText = stringResource(R.string.match_add_button),
        confirmEnabled = isFormValid,
        onConfirm = {
            if (isFormValid && distVal != null && incVal != null && azVal != null) {
                val distMeters = if (isMetric) distVal else UnitConverterUtil.convertYardsToMeters(distVal)
                windDraft.confirm(windToken) { canonicalMps ->
                    onConfirm(cardId, label.trim(), distMeters, incVal, azVal, canonicalMps, null)
                }
            } else {
                touched = true
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { windDraft.invalidate(); onDismiss() }
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTextField(
                value = label,
                onValueChange = {
                    label = it
                    touched = true
                },
                errorText = labelError,
                label = stringResource(R.string.match_target_label),
                placeholder = stringResource(R.string.match_target_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = distText,
                onValueChange = { distText = it },
                errorText = distError,
                label = if (isMetric) stringResource(R.string.match_distance_meters_label) else stringResource(R.string.match_distance_yards_label),
                unit = distUnit,
                isNumericOnly = true,
                allowDecimals = true,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BallisticSpecTextField(
                    value = incText,
                    onValueChange = { incText = it },
                    errorText = incError,
                    label = stringResource(R.string.match_incline_label),
                    unit = "°",
                    isNumericOnly = true,
                    allowDecimals = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                BallisticSpecTextField(
                    value = azText,
                    onValueChange = { azText = it },
                    errorText = azError,
                    label = stringResource(R.string.match_azimuth_label),
                    unit = "°",
                    isNumericOnly = true,
                    allowDecimals = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            BallisticSpecTextField(
                value = windSnapshot.rawText,
                onValueChange = { windDraft.edit(it, windToken) },
                errorText = windError,
                label = stringResource(R.string.unit_wind_speed),
                unit = windSpeedUnit.symbol,
                placeholder = stringResource(R.string.match_wind_optional_placeholder),
                isNumericOnly = true,
                allowDecimals = true,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ExportQrDialog(
    qrBitmap: android.graphics.Bitmap,
    payload: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    BallisticSpecDialog(
        title = stringResource(R.string.match_qr_dialog_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_qr_copy_button),
        onConfirm = onCopy,
        dismissText = stringResource(R.string.shot_timer_close),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.match_qr_clipboard_label),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.match_qr_instructions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ImportMatchDialog(
    onImport: (payload: String) -> Unit,
    onDismiss: () -> Unit
) {
    var payloadText by remember { mutableStateOf("") }
    val trimmed = payloadText.trim()
    val isPayloadValid = trimmed.startsWith("BSPEC1:")
    val payloadError = when {
        trimmed.isEmpty() -> null
        !isPayloadValid -> stringResource(R.string.match_import_prefix_error)
        else -> null
    }

    BallisticSpecDialog(
        title = stringResource(R.string.match_import_dialog_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_import_button),
        confirmEnabled = isPayloadValid,
        onConfirm = {
            if (isPayloadValid) {
                onImport(trimmed)
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.match_import_instructions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            BallisticSpecTextField(
                value = payloadText,
                onValueChange = { payloadText = it },
                errorText = payloadError,
                label = stringResource(R.string.match_import_code_label),
                placeholder = "BSPEC1:H4sIC...",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
