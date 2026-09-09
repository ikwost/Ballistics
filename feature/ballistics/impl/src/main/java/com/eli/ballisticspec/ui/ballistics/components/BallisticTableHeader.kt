package com.eli.ballisticspec.ui.ballistics.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticTableHeader(
    onNavigateBack: () -> Unit,
    onShareTable: () -> Unit,
    onNavigateToSniperMode: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BallisticSpecTopAppBar(
        title = stringResource(R.string.ballistic_table_title),
        onBackClick = onNavigateBack,
        actions = {
            if (onNavigateToSniperMode != null) {
                BallisticSpecIconButton(
                    icon = BallisticIcons.Adjust,
                    contentDescription = "Sniper Mode",
                    onClick = onNavigateToSniperMode
                )
            }
            BallisticSpecIconButton(
                icon = BallisticIcons.Share,
                contentDescription = stringResource(R.string.share_table),
                onClick = onShareTable
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
    )
}

