package com.eli.testai.ui.ballistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TrajectoryPoint
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.ui.ballistics.components.TrajectoryChartCanvas

@Composable
fun BallisticTableRoute(
    onNavigateBack: () -> Unit,
    viewModel: BallisticTableViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BallisticTableScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticTableScreen(
    uiState: BallisticTableUiState,
    onNavigateBack: () -> Unit,
    onAction: (BallisticTableUiAction) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val userMessage = (uiState as? BallisticTableUiState.Success)?.userMessage
    LaunchedEffect(userMessage) {
        if (userMessage != null) {
            snackbarHostState.showSnackbar(userMessage)
            onAction(BallisticTableUiAction.ClearUserMessage)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ballistic Trajectory Table",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState is BallisticTableUiState.Success) {
                        IconButton(onClick = { onAction(BallisticTableUiAction.CopyTableToClipboard) }) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Table to Clipboard"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (uiState) {
                is BallisticTableUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is BallisticTableUiState.Error -> {
                    Text(
                        text = uiState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is BallisticTableUiState.Success -> {
                    BallisticTableSuccessContent(
                        state = uiState,
                        onAction = onAction
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BallisticTableSuccessContent(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit
) {
    val scrollState = rememberScrollState()

    var unitMenuExpanded by remember { mutableStateOf(false) }
    var caliberMenuExpanded by remember { mutableStateOf(false) }
    var riserMenuExpanded by remember { mutableStateOf(false) }
    var zeroDistanceMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Parameters Card with Uniform Material 3 Form Fields
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ammunition & Rifle Parameters",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Row 1: Unit System & Zero Distance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ParameterDropdownField(
                        label = "Unit System",
                        valueText = if (state.isMetric) "Metric (m / cm)" else "Imperial (yd / in)",
                        expanded = unitMenuExpanded,
                        onExpandedChange = { unitMenuExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        TrajectoryUnitSystem.entries.forEach { unitSys ->
                            DropdownMenuItem(
                                text = { Text(unitSys.displayName) },
                                onClick = {
                                    onAction(BallisticTableUiAction.ToggleUnitSystem(unitSys))
                                    unitMenuExpanded = false
                                }
                            )
                        }
                    }

                    ParameterDropdownField(
                        label = "Zero Distance",
                        valueText = "${state.params.zeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                        expanded = zeroDistanceMenuExpanded,
                        onExpandedChange = { zeroDistanceMenuExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        listOf(25f, 50f, 100f, 200f, 300f, 500f).forEach { zeroDist ->
                            DropdownMenuItem(
                                text = { Text("Zero @ ${zeroDist.toInt()} ${state.unitSystem.distanceUnitSymbol}") },
                                onClick = {
                                    onAction(BallisticTableUiAction.UpdateZeroDistance(zeroDist))
                                    zeroDistanceMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Row 2: Caliber Preset & Optic Riser Mount
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ParameterDropdownField(
                        label = "Caliber Preset",
                        valueText = state.params.ammoPreset.displayName,
                        expanded = caliberMenuExpanded,
                        onExpandedChange = { caliberMenuExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        AmmoTrajectoryPreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.displayName) },
                                onClick = {
                                    onAction(BallisticTableUiAction.SelectAmmoPreset(preset))
                                    caliberMenuExpanded = false
                                }
                            )
                        }
                    }

                    ParameterDropdownField(
                        label = "Optic Riser",
                        valueText = if (state.params.riserHeightInches == 0f) "Absent (0.0\")" else "+${state.params.riserHeightInches}\"",
                        expanded = riserMenuExpanded,
                        onExpandedChange = { riserMenuExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        RiserPreset.PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.label) },
                                onClick = {
                                    onAction(BallisticTableUiAction.UpdateRiserHeight(preset.heightInches))
                                    riserMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Row 3: Muzzle Velocity & BC Edit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = "%.0f".format(state.params.muzzleVelocityMps),
                        onValueChange = { input ->
                            input.toFloatOrNull()?.let { v ->
                                onAction(BallisticTableUiAction.UpdateMuzzleVelocity(v))
                            }
                        },
                        label = { Text("Velocity (m/s)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = "%.3f".format(state.params.ballisticCoefficientG1),
                        onValueChange = { input ->
                            input.toFloatOrNull()?.let { bc ->
                                onAction(BallisticTableUiAction.UpdateBallisticCoefficient(bc))
                            }
                        },
                        label = { Text("BC (G1)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        singleLine = true
                    )
                }
            }
        }

        // 2. Crossover Summary Card
        val res = state.result
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Near Zero", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = res.nearZeroDistance?.let { "${it.toInt()} ${state.unitSystem.distanceUnitSymbol}" } ?: "N/A",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column {
                    Text("Far Zero Range", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${res.farZeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column {
                    Text("Peak Rise (Apex)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "+${"%.1f".format(res.apexHeightDeviation)} ${state.unitSystem.deviationUnitSymbol} @ ${res.apexDistance.toInt()}${state.unitSystem.distanceUnitSymbol}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }

        // 3. Visual Trajectory Mini-Chart
        TrajectoryChartCanvas(result = res)

        // 4. Custom Distance Entry Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.customDistanceInputText,
                onValueChange = { onAction(BallisticTableUiAction.UpdateCustomDistanceInput(it)) },
                label = { Text("Add Distance (${state.unitSystem.distanceUnitSymbol})") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAction(BallisticTableUiAction.AddCustomDistance) }),
                singleLine = true
            )

            Button(
                onClick = { onAction(BallisticTableUiAction.AddCustomDistance) },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }

        // 5. Ballistic Impact Table
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("DISTANCE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("DEVIATION", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                    Text("MOA / MIL", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                }

                res.points.forEach { pt ->
                    TrajectoryRowItem(
                        pt = pt,
                        unitSystem = state.unitSystem,
                        onRemoveCustom = { onAction(BallisticTableUiAction.RemoveCustomDistance(it)) }
                    )
                }
            }
        }
    }
}

/**
 * Uniform Material 3 Dropdown Field matching OutlinedTextField styling
 */
@Composable
private fun ParameterDropdownField(
    label: String,
    valueText: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { onExpandedChange(true) }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            content()
        }
    }
}

@Composable
private fun TrajectoryRowItem(
    pt: TrajectoryPoint,
    unitSystem: TrajectoryUnitSystem,
    onRemoveCustom: (Float) -> Unit
) {
    val devVal = if (unitSystem.isMetric) pt.deviationCm else pt.deviationInches
    val devSymbol = unitSystem.deviationUnitSymbol

    val badgeBg = when {
        pt.isZeroDistance -> MaterialTheme.colorScheme.primary
        devVal >= 0f -> Color(0xFF2E7D32) // Green for rise
        else -> MaterialTheme.colorScheme.error // Coral for drop
    }

    val badgeText = when {
        pt.isZeroDistance -> "ZERO"
        devVal > 0f -> "+${"%.1f".format(devVal)} $devSymbol"
        else -> "${"%.1f".format(devVal)} $devSymbol"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (pt.isZeroDistance) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${pt.distance.toInt()} ${unitSystem.distanceUnitSymbol}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (pt.isZeroDistance) FontWeight.Bold else FontWeight.Normal
                )
                if (pt.isCustomDistance) {
                    IconButton(
                        onClick = { onRemoveCustom(pt.distance) },
                        modifier = Modifier.padding(start = 2.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            Box(modifier = Modifier.weight(1.2f)) {
                Badge(
                    containerColor = badgeBg,
                    contentColor = Color.White,
                    modifier = Modifier.padding(vertical = 2.dp, horizontal = 6.dp)
                ) {
                    Text(badgeText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Text(
                text = "${"%.1f".format(pt.elevationMOA)} MOA",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1.2f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomDistanceRowPreview() {
    MaterialTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = "150",
                    onValueChange = {},
                    label = { Text("Add Distance (m)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                Button(
                    onClick = {},
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }
}
