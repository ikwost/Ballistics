package com.eli.testai.ui.ballistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.AngularCorrectionUnit
import com.eli.testai.domain.model.BallisticColumn
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TrajectoryPoint
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.ui.ballistics.components.TrajectoryChartCanvas
import com.eli.testai.ui.target.components.CustomValueDialog
import kotlin.math.roundToInt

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
                        IconButton(onClick = { onAction(BallisticTableUiAction.ShareTable) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Table"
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

    var showCustomZeroDialog by remember { mutableStateOf(false) }
    var showCustomRiserDialog by remember { mutableStateOf(false) }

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
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Custom...", color = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                zeroDistanceMenuExpanded = false
                                showCustomZeroDialog = true
                            }
                        )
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
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Custom...", color = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                riserMenuExpanded = false
                                showCustomRiserDialog = true
                            }
                        )
                    }
                }

                if (showCustomZeroDialog) {
                    CustomValueDialog(
                        title = "Custom Zero Distance (${state.unitSystem.distanceUnitSymbol})",
                        label = "Zero distance",
                        currentValue = state.params.zeroDistance.toInt().toString(),
                        onDismiss = { showCustomZeroDialog = false },
                        onApply = { value ->
                            onAction(BallisticTableUiAction.UpdateZeroDistance(value.toInt().toFloat()))
                        },
                        validate = { value ->
                            when {
                                value < 1f -> "Minimum 1"
                                value > 2000f -> "Maximum 2000"
                                else -> null
                            }
                        },
                        keyboardType = KeyboardType.Number
                    )
                }

                if (showCustomRiserDialog) {
                    CustomValueDialog(
                        title = "Custom Optic Riser (inches)",
                        label = "Riser height",
                        currentValue = state.params.riserHeightInches.toString(),
                        onDismiss = { showCustomRiserDialog = false },
                        onApply = { rawVal ->
                            val rounded = (rawVal * 100f).roundToInt() / 100f
                            onAction(BallisticTableUiAction.UpdateRiserHeight(rounded))
                        },
                        validate = { value ->
                            when {
                                value < 0f -> "Must be 0 or greater"
                                value > 3.0f -> "Maximum 3.0 inches"
                                else -> null
                            }
                        },
                        keyboardType = KeyboardType.Decimal
                    )
                }

                // Row 3: Muzzle Velocity & BC Edit Row
                var velocityInput by remember(state.params.muzzleVelocityMps) {
                    mutableStateOf("%.0f".format(state.params.muzzleVelocityMps))
                }
                var bcInput by remember(state.params.ballisticCoefficientG1) {
                    mutableStateOf("%.3f".format(state.params.ballisticCoefficientG1))
                }

                val velocityError = remember(velocityInput) {
                    val sanitized = velocityInput.trim().replace(',', '.')
                    val v = sanitized.toFloatOrNull()
                    when {
                        velocityInput.isBlank() -> "Required"
                        v == null || v.isNaN() || v.isInfinite() -> "Invalid"
                        v < 50f -> "Min 50 m/s"
                        v > 2000f -> "Max 2000 m/s"
                        else -> null
                    }
                }

                val bcError = remember(bcInput) {
                    val sanitized = bcInput.trim().replace(',', '.')
                    val bc = sanitized.toFloatOrNull()
                    when {
                        bcInput.isBlank() -> "Required"
                        bc == null || bc.isNaN() || bc.isInfinite() -> "Invalid"
                        bc < 0.01f -> "Min 0.01"
                        bc > 1.50f -> "Max 1.50"
                        else -> null
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = velocityInput,
                        onValueChange = { input ->
                            velocityInput = input
                            val sanitized = input.trim().replace(',', '.')
                            val v = sanitized.toFloatOrNull()
                            if (v != null && !v.isNaN() && !v.isInfinite() && v in 50f..2000f) {
                                onAction(BallisticTableUiAction.UpdateMuzzleVelocity(v))
                            }
                        },
                        label = { Text("Velocity (m/s)") },
                        isError = velocityError != null,
                        supportingText = velocityError?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = bcInput,
                        onValueChange = { input ->
                            bcInput = input
                            val sanitized = input.trim().replace(',', '.')
                            val bc = sanitized.toFloatOrNull()
                            if (bc != null && !bc.isNaN() && !bc.isInfinite() && bc in 0.01f..1.50f) {
                                onAction(BallisticTableUiAction.UpdateBallisticCoefficient(bc))
                            }
                        },
                        label = { Text("BC (G1)") },
                        isError = bcError != null,
                        supportingText = bcError?.let { { Text(it) } },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        singleLine = true
                    )
                }
            }
        }

        val res = state.result

        val keyboardController = LocalSoftwareKeyboardController.current
        var showAddColumnMenu by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = state.customDistanceInputText,
                onValueChange = { onAction(BallisticTableUiAction.UpdateCustomDistanceInput(it)) },
                label = {
                    Text(
                        text = "Distance (${state.unitSystem.distanceUnitSymbol})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        onAction(BallisticTableUiAction.AddCustomDistance)
                        keyboardController?.hide()
                    }
                ),
                singleLine = true
            )

            Button(
                onClick = {
                    onAction(BallisticTableUiAction.AddCustomDistance)
                    keyboardController?.hide()
                },
                modifier = Modifier.height(56.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(2.dp))
                Text("Add")
            }

            Box(modifier = Modifier.align(Alignment.Bottom)) {
                OutlinedButton(
                    onClick = { showAddColumnMenu = true },
                    modifier = Modifier.height(56.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(2.dp))
                    Text("Column")
                }

                DropdownMenu(
                    expanded = showAddColumnMenu,
                    onDismissRequest = { showAddColumnMenu = false }
                ) {
                    Text(
                        text = "Add / Remove Columns",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    HorizontalDivider()
                    BallisticColumn.entries.filter { it.isRemovable }.forEach { col ->
                        val isSelected = state.selectedColumns.contains(col)
                        DropdownMenuItem(
                            text = { Text(col.title) },
                            onClick = {
                                onAction(BallisticTableUiAction.ToggleColumn(col))
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )
                    }
                }
            }
        }

        // 3. Custom Dynamic Ballistic Impact Table
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val activeColumns = BallisticColumn.entries.filter { state.selectedColumns.contains(it) }
                var showScopeUnitMenu by remember { mutableStateOf(false) }
                var showElevationUnitMenu by remember { mutableStateOf(false) }
                val tableHorizontalScrollState = rememberScrollState()

                // Table Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sticky Left Column Header: Distance
                    Box(
                        modifier = Modifier
                            .width(105.dp)
                            .padding(end = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "DISTANCE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Scrollable Optional Column Headers
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(tableHorizontalScrollState),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeColumns.filter { it != BallisticColumn.DISTANCE }.forEach { col ->
                            val colWidth = when (col) {
                                BallisticColumn.SCOPE_CORRECTION -> 130.dp
                                BallisticColumn.ELEVATION -> 125.dp
                                else -> 105.dp
                            }
                            Box(
                                modifier = Modifier.width(colWidth),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (col == BallisticColumn.SCOPE_CORRECTION) {
                                    // Clickable unit picker chip inside Scope header
                                    Box {
                                        Surface(
                                            onClick = { showScopeUnitMenu = true },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "SCOPE [${state.selectedCorrectionUnit.symbol}]",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontSize = 11.sp
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDropDown,
                                                    contentDescription = "Select Scope Unit",
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.height(16.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showScopeUnitMenu,
                                            onDismissRequest = { showScopeUnitMenu = false }
                                        ) {
                                            AngularCorrectionUnit.entries.forEach { unit ->
                                                DropdownMenuItem(
                                                    text = { Text(unit.displayName) },
                                                    onClick = {
                                                        onAction(BallisticTableUiAction.SelectCorrectionUnit(unit))
                                                        showScopeUnitMenu = false
                                                    },
                                                    trailingIcon = {
                                                        if (unit == state.selectedCorrectionUnit) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else if (col == BallisticColumn.ELEVATION) {
                                    // Clickable unit picker chip inside Elevation header
                                    Box {
                                        Surface(
                                            onClick = { showElevationUnitMenu = true },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "ELEVATION [${state.unitSystem.deviationUnitSymbol}]",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    fontSize = 11.sp
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDropDown,
                                                    contentDescription = "Select Elevation Unit",
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.height(16.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showElevationUnitMenu,
                                            onDismissRequest = { showElevationUnitMenu = false }
                                        ) {
                                            TrajectoryUnitSystem.entries.forEach { unitSys ->
                                                DropdownMenuItem(
                                                    text = { Text(unitSys.displayName) },
                                                    onClick = {
                                                        onAction(BallisticTableUiAction.ToggleUnitSystem(unitSys))
                                                        showElevationUnitMenu = false
                                                    },
                                                    trailingIcon = {
                                                        if (unitSys == state.unitSystem) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val headerText = when (col) {
                                        BallisticColumn.VELOCITY -> "SPEED (${if (state.isMetric) "m/s" else "fps"})"
                                        BallisticColumn.ENERGY -> "ENERGY (${if (state.isMetric) "J" else "ft-lb"})"
                                        BallisticColumn.FLIGHT_TIME -> "TIME (ms)"
                                        else -> col.title.uppercase()
                                    }
                                    Text(
                                        text = headerText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

                // Table Data Rows
                res.points.forEach { pt ->
                    TrajectoryRowItem(
                        pt = pt,
                        state = state,
                        activeColumns = activeColumns,
                        scrollState = tableHorizontalScrollState,
                        onRemoveCustom = { onAction(BallisticTableUiAction.RemoveCustomDistance(it)) }
                    )
                }
            }
        }

        // 4. Crossover Summary Card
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

        // 5. Visual Trajectory Mini-Chart
        TrajectoryChartCanvas(
            result = res,
            selectedCorrectionUnit = state.selectedCorrectionUnit
        )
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
    state: BallisticTableUiState.Success,
    activeColumns: List<BallisticColumn>,
    scrollState: androidx.compose.foundation.ScrollState,
    onRemoveCustom: (Float) -> Unit
) {
    val devVal = if (state.isMetric) pt.deviationCm else pt.deviationInches
    val devSymbol = state.unitSystem.deviationUnitSymbol

    val badgeBg = when {
        pt.isZeroDistance -> MaterialTheme.colorScheme.primary
        devVal >= 0f -> Color(0xFF2E7D32) // Green for rise
        else -> MaterialTheme.colorScheme.error // Muted coral for drop
    }

    val badgeText = when {
        pt.isZeroDistance -> "ZERO"
        devVal > 0f -> "+${"%.1f".format(devVal)} $devSymbol"
        else -> "${"%.1f".format(devVal)} $devSymbol"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (pt.isZeroDistance) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sticky Left Column Data: Range & Custom Delete Button
            Box(
                modifier = Modifier
                    .width(105.dp)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${pt.distance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (pt.isZeroDistance) FontWeight.Bold else FontWeight.Normal
                    )
                    if (pt.isCustomDistance) {
                        IconButton(
                            onClick = { onRemoveCustom(pt.distance) },
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .height(20.dp)
                                .width(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove Custom Distance",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .height(14.dp)
                                    .width(14.dp)
                            )
                        }
                    }
                }
            }

            // Scrollable Optional Columns Data
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeColumns.filter { it != BallisticColumn.DISTANCE }.forEach { col ->
                    val colWidth = when (col) {
                        BallisticColumn.SCOPE_CORRECTION -> 130.dp
                        BallisticColumn.ELEVATION -> 125.dp
                        else -> 105.dp
                    }
                    Box(
                        modifier = Modifier.width(colWidth),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        when (col) {
                            BallisticColumn.ELEVATION -> {
                                Badge(
                                    containerColor = badgeBg,
                                    contentColor = Color.White,
                                    modifier = Modifier.padding(vertical = 2.dp, horizontal = 6.dp)
                                ) {
                                    Text(badgeText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            BallisticColumn.SCOPE_CORRECTION -> {
                                Text(
                                    text = pt.displayCorrection(state.selectedCorrectionUnit),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            BallisticColumn.VELOCITY -> {
                                Text(
                                    text = pt.displayVelocity(state.isMetric),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.ENERGY -> {
                                Text(
                                    text = pt.displayEnergy(state.isMetric),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.FLIGHT_TIME -> {
                                Text(
                                    text = "${pt.flightTimeMs.toInt()} ms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            else -> {}
                        }
                    }
                }
            }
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
