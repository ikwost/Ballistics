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
                        onClick = { viewModel.onAction(MatchManagementUiAction.ImportSector("")) }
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
                val selectedIndex = state.sectors.indexOfFirst { it.sector.id == state.selectedSectorId }.coerceAtLeast(0)
                ScrollableTabRow(
                    selectedTabIndex = selectedIndex,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    state.sectors.forEachIndexed { index, sectorWithStages ->
                        Tab(
                            selected = index == selectedIndex,
                            onClick = { viewModel.onAction(MatchManagementUiAction.SelectSector(sectorWithStages.sector.id)) },
                            text = {
                                Text(
                                    text = sectorWithStages.sector.name,
                                    fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                val currentSector = state.sectors.find { it.sector.id == state.selectedSectorId } ?: state.sectors.first()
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
        CreateStageDialog(
            sectorId = state.targetSectorIdForNewStage!!,
            onConfirm = { sectorId, name, timeLimit, desc ->
                viewModel.onAction(MatchManagementUiAction.CreateStage(sectorId, name, timeLimit, desc))
            },
            onDismiss = { viewModel.onAction(MatchManagementUiAction.SetCreateStageDialogVisible(false)) }
        )
    }

    if (state.isCreateTargetDialogVisible && state.targetCardIdForNewTarget != null) {
        CreateTargetDialog(
            cardId = state.targetCardIdForNewTarget!!,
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
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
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
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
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

    BallisticSpecDialog(
        title = "Create New Match",
        onDismissRequest = onDismiss,
        confirmText = "Create",
        onConfirm = { if (matchName.isNotBlank()) onConfirm(matchName.trim()) },
        dismissText = "Cancel",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = matchName,
                onValueChange = { matchName = it },
                label = { Text("Match / Sector Name") },
                placeholder = { Text("e.g. PRS Regional Championship 2026") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CreateStageDialog(
    sectorId: String,
    onConfirm: (sectorId: String, name: String, timeLimitSeconds: Int, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var stageName by remember { mutableStateOf("") }
    var timeLimitText by remember { mutableStateOf("90") }
    var description by remember { mutableStateOf("") }

    BallisticSpecDialog(
        title = "Add Stage",
        onDismissRequest = onDismiss,
        confirmText = "Add",
        onConfirm = {
            if (stageName.isNotBlank()) {
                val timeLimit = timeLimitText.toIntOrNull() ?: 90
                onConfirm(sectorId, stageName.trim(), timeLimit, description.trim())
            }
        },
        dismissText = "Cancel",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = stageName,
                onValueChange = { stageName = it },
                label = { Text("Stage Name") },
                placeholder = { Text("e.g. Stage 1: The Rooftop") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = timeLimitText,
                onValueChange = { timeLimitText = it },
                label = { Text("Time Limit (seconds)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Stage Description / Props") },
                placeholder = { Text("e.g. 5 positions, 2 rounds each at 450m and 600m") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CreateTargetDialog(
    cardId: String,
    isMetric: Boolean,
    onConfirm: (cardId: String, label: String, dist: Float, inc: Float, az: Float, windSpd: Float?, windDir: Float?) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf("") }
    var distText by remember { mutableStateOf("500") }
    var incText by remember { mutableStateOf("0") }
    var azText by remember { mutableStateOf("0") }
    var windSpdText by remember { mutableStateOf("") }

    BallisticSpecDialog(
        title = "Add Target",
        onDismissRequest = onDismiss,
        confirmText = "Add",
        onConfirm = {
            val rawDist = distText.toFloatOrNull() ?: 500f
            val distMeters = if (isMetric) rawDist else UnitConverterUtil.convertYardsToMeters(rawDist)
            val inc = incText.toFloatOrNull() ?: 0f
            val az = azText.toFloatOrNull() ?: 0f
            val windSpd = windSpdText.toFloatOrNull()
            onConfirm(cardId, label.ifBlank { "Target" }, distMeters, inc, az, windSpd, null)
        },
        dismissText = "Cancel",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Target Label / Type") },
                placeholder = { Text("e.g. Target A (12\" Gong)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = distText,
                onValueChange = { distText = it },
                label = { Text(if (isMetric) "Distance (meters)" else "Distance (yards)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = incText,
                    onValueChange = { incText = it },
                    label = { Text("Incline (°)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = azText,
                    onValueChange = { azText = it },
                    label = { Text("Azimuth (°)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = windSpdText,
                onValueChange = { windSpdText = it },
                label = { Text("Target Wind Override (m/s, optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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

    BallisticSpecDialog(
        title = "Import Match",
        onDismissRequest = onDismiss,
        confirmText = "Import",
        onConfirm = { if (payloadText.isNotBlank()) onImport(payloadText.trim()) },
        dismissText = "Cancel",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Paste the BSPEC1: code from a shared QR code or match export:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = payloadText,
                onValueChange = { payloadText = it },
                label = { Text("Match Code") },
                placeholder = { Text("BSPEC1:H4sIC...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
