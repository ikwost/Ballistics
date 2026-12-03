package com.eli.ballisticspec.ui.ballistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSnackbarHost
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.ui.ObserveUserMessages
import com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChart
import com.eli.ballisticspec.core.ui.components.grid.BallisticDataGrid
import com.eli.ballisticspec.ui.ballistics.components.BallisticCustomDistanceSection
import com.eli.ballisticspec.ui.ballistics.components.BallisticSummaryCard
import com.eli.ballisticspec.ui.ballistics.components.BallisticTableHeader
import com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.launch
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun BallisticTableRoute(
    onNavigateBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onNavigateToSniperMode: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null,
    viewModel: BallisticTableViewModel = metroViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val messages = (uiState as? BallisticTableUiState.Success)?.userMessages ?: emptyList()
    ObserveUserMessages(
        messages = messages,
        snackbarHostState = snackbarHostState,
        onMessageConsumed = { viewModel.onAction(BallisticTableUiAction.MessageConsumed(it)) }
    )

    BallisticTableScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onNavigateToSniperMode = onNavigateToSniperMode,
        onOpenDrawer = onOpenDrawer,
        onAction = viewModel::onAction,
        onShareTable = { state ->
            scope.launch {
                BallisticTableExporter.shareTableAsImage(context, state)
            }
        },
        onShareCsv = { state ->
            scope.launch {
                BallisticTableExporter.shareTableAsCsv(context, state)
            }
        },
        modifier = modifier
    )
}

@Composable
fun BallisticTableScreen(
    uiState: BallisticTableUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: (() -> Unit)?,
    onAction: (BallisticTableUiAction) -> Unit,
    onShareTable: (BallisticTableUiState.Success) -> Unit,
    modifier: Modifier = Modifier,
    onShareCsv: ((BallisticTableUiState.Success) -> Unit)? = null,
    onNavigateToSniperMode: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null
) {
    BallisticBackground {
        Scaffold(
            modifier = modifier,
            topBar = {
                BallisticTableHeader(
                    onNavigateBack = onNavigateBack,
                    onNavigateToSniperMode = onNavigateToSniperMode,
                    onOpenDrawer = onOpenDrawer,
                    onShareTable = {
                        if (uiState is BallisticTableUiState.Success) {
                            onShareTable(uiState)
                        }
                    },
                    onShareCsv = if (onShareCsv != null) {
                        {
                            if (uiState is BallisticTableUiState.Success) {
                                onShareCsv(uiState)
                            }
                        }
                    } else null
                )
            },
            snackbarHost = { BallisticSnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .imePadding()
            ) {
                when (uiState) {
                    is BallisticTableUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    else -> {
                        val params = when (uiState) {
                            is BallisticTableUiState.Success -> uiState.params
                            is BallisticTableUiState.Error -> uiState.params
                            BallisticTableUiState.Loading -> error("Loading is handled above")
                        }
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (uiState is BallisticTableUiState.Error) {
                                val errorText = uiState.message.ifBlank {
                                    stringResource(R.string.err_failed_calculate_trajectory)
                                }
                                Text(text = errorText, color = MaterialTheme.colorScheme.error)
                            }
                            // Keep the editor at one composition callsite while calculation
                            // publications alternate between successful and failed results.
                            BallisticTableSetupCard(params = params, onAction = onAction)
                            if (uiState is BallisticTableUiState.Success) {
                                BallisticTableSuccessContent(state = uiState, onAction = onAction)
                            } else if (params.customDistances.isNotEmpty()) {
                                Text(text = stringResource(R.string.custom_distances))
                                params.customDistances.forEach { distance ->
                                    TextButton(onClick = {
                                        onAction(BallisticTableUiAction.RemoveCustomDistance(distance))
                                    }) {
                                        Text(
                                            "${UnitConverterUtil.formatWholeOrDecimal(distance)} " +
                                                "${params.unitSystem.distanceUnitSymbol} " +
                                                stringResource(R.string.delete)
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

@Composable
private fun BallisticTableSuccessContent(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit
) {
    // Custom Distance & Add Column Controls
    BallisticCustomDistanceSection(
        state = state,
        onAction = onAction
    )

    // Dynamic Trajectory Table (Reusable core:ui data grid)
    BallisticDataGrid(
        points = state.result.points.toImmutableList(),
        selectedColumns = state.selectedColumns.toImmutableSet(),
        unitSystem = state.unitSystem,
        energyUnit = state.energyUnit,
        selectedCorrectionUnit = state.selectedCorrectionUnit,
        onCorrectionUnitChanged = { onAction(BallisticTableUiAction.SelectCorrectionUnit(it)) },
        onRemoveCustomDistance = { onAction(BallisticTableUiAction.RemoveCustomDistance(it)) }
    )

    // Summary Metrics Card
    BallisticSummaryCard(
        state = state
    )

    // Visual Trajectory Mini-Chart (Reusable core:ui canvas chart)
    BallisticTrajectoryChart(
        result = state.result,
        selectedCorrectionUnit = state.selectedCorrectionUnit
    )
}
