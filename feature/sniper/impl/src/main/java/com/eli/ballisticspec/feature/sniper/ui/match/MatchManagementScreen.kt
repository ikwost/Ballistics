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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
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
                title = "Match Management",
                onBackClick = onNavigateBack,
                actions = {
                    BallisticSpecIconButton(
                        icon = Icons.Default.QrCodeScanner,
                        contentDescription = "Import Match via QR/Code",
                        onClick = { viewModel.onAction(MatchManagementUiAction.OpenImportDialog) }
                    )
                    IconButton(
                        onClick = { viewModel.onAction(MatchManagementUiAction.SetCreateSectorDialogVisible(true)) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Match",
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
        CreateStageDialog(
            sectorId = state.targetSectorIdForNewStage!!,
            suggestedStageName = "Stage $nextStageNum",
            onConfirm = { sectorId, name, timeLimit, desc ->
                viewModel.onAction(MatchManagementUiAction.CreateStage(sectorId, name, timeLimit, desc))
            },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.SetCreateStageDialogVisible(false)) }
        )
    }

    if (state.isCreateTargetDialogVisible && state.targetCardIdForNewTarget != null) {
        val currentCard = state.sectors.flatMap { it.stages }.flatMap { it.cards }.find { it.card.id == state.targetCardIdForNewTarget }
        val nextLetter = ('A'.code + (currentCard?.entries?.size ?: 0)).toChar()
        CreateTargetDialog(
            cardId = state.targetCardIdForNewTarget!!,
            suggestedLabel = "Target $nextLetter",
            isMetric = state.isMetric,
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
                clipboard.setPrimaryClip(ClipData.newPlainText("Match QR Code", state.qrCodePayload))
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
            text = "No Matches Created",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Create a multi-stage PRS or NRL match to build DOPE cards, manage target sequences, and share plans via QR code.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        BallisticSpecButton(
            text = "Create First Match",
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
                                text = "${sectorWithStages.stages.size} Stages programmed",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BallisticSpecButton(
                                text = "Export QR",
                                onClick = { onExportSector(sectorWithStages) },
                                icon = Icons.Default.QrCode,
                                variant = BallisticSpecButtonVariant.TONAL,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            )

                            IconButton(onClick = { onDeleteSector(sectorWithStages.sector.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Match",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    BallisticSpecButton(
                        text = "Add Stage",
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
                        text = "Time Limit: ${stage.timeLimitSeconds}s • $totalTargets targets",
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
                            text = "Engage",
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
                            contentDescription = "Delete Stage",
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }

                    IconButton(onClick = onToggleExpand) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand"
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
                            text = "Add Target",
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
                            text = "No targets in this card. Tap 'Add Target' to add an engagement.",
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
private fun TargetEntryRow(
    entry: TargetEntry,
    isMetric: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val distLabel = if (isMetric) {
        "${entry.distanceMeters.roundToInt()}m"
    } else {
        "${UnitConverterUtil.convertMetersToYards(entry.distanceMeters).roundToInt()}yd"
    }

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
                    if (entry.windSpeedMps != null) append(" • Wind ${entry.windSpeedMps}m/s")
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
                    contentDescription = "Delete target entry",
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
    val errorText = if (touched && isBlank) "Match name cannot be empty" else null

    BallisticSpecDialog(
        title = "Create New Match",
        onDismissRequest = onDismiss,
        confirmText = "Create",
        confirmEnabled = !isBlank,
        onConfirm = {
            if (!isBlank) {
                onConfirm(matchName.trim())
            } else {
                touched = true
            }
        },
        dismissText = "Cancel",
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
                label = "Match / Sector Name",
                placeholder = "e.g. PRS Regional Championship 2026",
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
    val stageNameError = if (touched && !isStageNameValid) "Stage name cannot be empty" else null

    val timeLimit = timeLimitText.toIntOrNull()
    val timeLimitError = when {
        timeLimitText.isBlank() -> "Time limit is required"
        timeLimit == null -> "Invalid number"
        timeLimit <= 0 || timeLimit > 3600 -> "Time limit must be 1 to 3600 seconds"
        else -> null
    }

    val isFormValid = isStageNameValid && timeLimitError == null

    BallisticSpecDialog(
        title = "Add Stage",
        onDismissRequest = onDismiss,
        confirmText = "Add",
        confirmEnabled = isFormValid,
        onConfirm = {
            if (isFormValid && timeLimit != null) {
                onConfirm(sectorId, stageName.trim(), timeLimit, description.trim())
            } else {
                touched = true
            }
        },
        dismissText = "Cancel",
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
                label = "Stage Name",
                placeholder = "e.g. Stage 1: The Rooftop",
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = timeLimitText,
                onValueChange = { timeLimitText = it },
                label = "Time Limit",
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
                label = "Stage Description / Props",
                placeholder = "e.g. 5 positions, 2 rounds each at 450m and 600m",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CreateTargetDialog(
    cardId: String,
    suggestedLabel: String = "Target A",
    isMetric: Boolean,
    onConfirm: (cardId: String, label: String, dist: Float, inc: Float, az: Float, windSpd: Float?, windDir: Float?) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(suggestedLabel) }
    var distText by remember { mutableStateOf(if (isMetric) "500" else "550") }
    var incText by remember { mutableStateOf("0") }
    var azText by remember { mutableStateOf("0") }
    var windSpdText by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }

    val distUnit = if (isMetric) "m" else "yd"

    val isLabelValid = label.isNotBlank()
    val labelError = if (touched && !isLabelValid) "Target label cannot be empty" else null

    val distVal = distText.toFloatOrNull()
    val distError = when {
        distText.isBlank() -> "Distance is required"
        distVal == null -> "Invalid number"
        distVal < 1f || distVal > 5000f -> "Distance must be 1 to 5000 $distUnit"
        else -> null
    }

    val incVal = incText.toFloatOrNull()
    val incError = when {
        incText.isBlank() -> "Incline is required"
        incVal == null -> "Invalid number"
        incVal < -89f || incVal > 89f -> "Incline must be -89° to 89°"
        else -> null
    }

    val azVal = azText.toFloatOrNull()
    val azError = when {
        azText.isBlank() -> "Azimuth is required"
        azVal == null -> "Invalid number"
        azVal < 0f || azVal > 360f -> "Azimuth must be 0° to 360°"
        else -> null
    }

    val windVal = windSpdText.toFloatOrNull()
    val windError = when {
        windSpdText.isBlank() -> null
        windVal == null -> "Invalid number"
        windVal < 0f || windVal > 50f -> "Wind must be 0 to 50 m/s"
        else -> null
    }

    val isFormValid = isLabelValid && distError == null && incError == null && azError == null && windError == null

    BallisticSpecDialog(
        title = "Add Target",
        onDismissRequest = onDismiss,
        confirmText = "Add",
        confirmEnabled = isFormValid,
        onConfirm = {
            if (isFormValid && distVal != null && incVal != null && azVal != null) {
                val distMeters = if (isMetric) distVal else UnitConverterUtil.convertYardsToMeters(distVal)
                onConfirm(cardId, label.trim(), distMeters, incVal, azVal, windVal, null)
            } else {
                touched = true
            }
        },
        dismissText = "Cancel",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTextField(
                value = label,
                onValueChange = {
                    label = it
                    touched = true
                },
                errorText = labelError,
                label = "Target Label / Type",
                placeholder = "e.g. Target A (12\" Gong)",
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = distText,
                onValueChange = { distText = it },
                errorText = distError,
                label = if (isMetric) "Distance (meters)" else "Distance (yards)",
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
                    label = "Incline",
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
                    label = "Azimuth",
                    unit = "°",
                    isNumericOnly = true,
                    allowDecimals = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            BallisticSpecTextField(
                value = windSpdText,
                onValueChange = { windSpdText = it },
                errorText = windError,
                label = "Target Wind Override",
                unit = "m/s",
                placeholder = "Optional",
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
        title = "Match QR Code",
        onDismissRequest = onDismiss,
        confirmText = "Copy Code",
        onConfirm = onCopy,
        dismissText = "Close",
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
                    contentDescription = "Match QR Code",
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Scan this QR code from another device with BallisticSpec to instantly load this match plan.",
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
        !isPayloadValid -> "Code must start with BSPEC1:"
        else -> null
    }

    BallisticSpecDialog(
        title = "Import Match",
        onDismissRequest = onDismiss,
        confirmText = "Import",
        confirmEnabled = isPayloadValid,
        onConfirm = {
            if (isPayloadValid) {
                onImport(trimmed)
            }
        },
        dismissText = "Cancel",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Paste the BSPEC1: code from a shared QR code or match export to import the entire match plan:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            BallisticSpecTextField(
                value = payloadText,
                onValueChange = { payloadText = it },
                errorText = payloadError,
                label = "Match Code",
                placeholder = "BSPEC1:H4sIC...",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
