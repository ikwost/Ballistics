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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.ui.ballistics.components.BallisticCustomDistanceSection
import com.eli.testai.ui.ballistics.components.BallisticSummaryCard
import com.eli.testai.ui.ballistics.components.BallisticTableDataGrid
import com.eli.testai.ui.ballistics.components.BallisticTableHeader
import com.eli.testai.ui.ballistics.components.BallisticTableSetupCard
import com.eli.testai.ui.ballistics.components.BallisticTrajectoryChartCanvas
import org.koin.androidx.compose.koinViewModel

@Composable
fun BallisticTableRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BallisticTableViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val messages = (uiState as? BallisticTableUiState.Success)?.userMessages
    LaunchedEffect(messages) {
        if (!messages.isNullOrEmpty()) {
            val message = messages.first()
            val text = message.message ?: message.messageResId?.let { context.getString(it, *message.formatArgs.toTypedArray()) } ?: ""
            snackbarHostState.showSnackbar(text)
            viewModel.onAction(BallisticTableUiAction.MessageConsumed(message.id))
        }
    }

    BallisticTableScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAction = viewModel::onAction,
        onShareTable = { state ->
            BallisticTableExporter.shareTableAsImage(context, state)
        },
        modifier = modifier
    )
}

@Composable
fun BallisticTableScreen(
    uiState: BallisticTableUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAction: (BallisticTableUiAction) -> Unit,
    onShareTable: (BallisticTableUiState.Success) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            BallisticTableHeader(
                onNavigateBack = onNavigateBack,
                onShareTable = {
                    if (uiState is BallisticTableUiState.Success) {
                        onShareTable(uiState)
                    }
                }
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
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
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

