package com.eli.testai.ui.ballistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.ui.ballistics.components.BallisticCustomDistanceSection
import com.eli.testai.ui.ballistics.components.BallisticSummaryCard
import com.eli.testai.ui.ballistics.components.BallisticTableDataGrid
import com.eli.testai.ui.ballistics.components.BallisticTableHeader
import com.eli.testai.ui.ballistics.components.BallisticTableSetupCard
import com.eli.testai.ui.ballistics.components.BallisticTrajectoryChartCanvas
import kotlinx.coroutines.flow.collectLatest

@Composable
fun BallisticTableRoute(
    onNavigateBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    viewModel: BallisticTableViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is BallisticTableUiEvent.ShareTableAsImage -> {
                    BallisticTableExporter.shareTableAsImage(context, event.state)
                }
                is BallisticTableUiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    BallisticTableScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onOpenDrawer = onOpenDrawer,
        onAction = viewModel::onAction
    )
}

@Composable
fun BallisticTableScreen(
    uiState: BallisticTableUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    onAction: (BallisticTableUiAction) -> Unit
) {
    Scaffold(
        topBar = {
            BallisticTableHeader(
                onNavigateBack = onNavigateBack,
                onOpenDrawer = onOpenDrawer,
                onShareTable = { onAction(BallisticTableUiAction.ShareTable) }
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

@Composable
private fun BallisticTableSuccessContent(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Ammunition & Rifle Parameters Card
        BallisticTableSetupCard(
            state = state,
            onAction = onAction
        )

        // 2. Custom Distance & Add Column Controls
        BallisticCustomDistanceSection(
            state = state,
            onAction = onAction
        )

        // 3. Dynamic Trajectory Table
        BallisticTableDataGrid(
            state = state,
            onAction = onAction
        )

        // 4. Summary Metrics Card
        BallisticSummaryCard(
            state = state
        )

        // 5. Visual Trajectory Mini-Chart
        BallisticTrajectoryChartCanvas(
            result = state.result,
            selectedCorrectionUnit = state.selectedCorrectionUnit
        )
    }
}
