package com.eli.ballisticspec.ui.ballistics.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticTableHeader(
    onNavigateBack: (() -> Unit)?,
    onShareTable: () -> Unit,
    onShareCsv: (() -> Unit)? = null,
    onNavigateToSniperMode: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showShareMenu by remember { mutableStateOf(false) }

    BallisticSpecTopAppBar(
        title = stringResource(R.string.ballistic_table_title),
        onBackClick = onNavigateBack,
        onOpenDrawer = onOpenDrawer,
        actions = {
            if (onNavigateToSniperMode != null) {
                BallisticSpecIconButton(
                    icon = BallisticIcons.Adjust,
                    contentDescription = stringResource(R.string.menu_sniper_mode),
                    onClick = onNavigateToSniperMode
                )
            }
            Box {
                BallisticSpecIconButton(
                    icon = BallisticIcons.Share,
                    contentDescription = stringResource(R.string.share_table),
                    onClick = {
                        if (onShareCsv != null) {
                            showShareMenu = true
                        } else {
                            onShareTable()
                        }
                    }
                )
                if (onShareCsv != null) {
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = { showShareMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_table)) },
                            onClick = {
                                showShareMenu = false
                                onShareTable()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.export_csv_action)) },
                            onClick = {
                                showShareMenu = false
                                onShareCsv()
                            }
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
    )
}

