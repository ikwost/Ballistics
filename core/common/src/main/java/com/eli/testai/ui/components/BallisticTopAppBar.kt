package com.eli.testai.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.eli.testai.ui.components.picker.BallisticAutoResizeText
import com.eli.testai.ui.theme.TestAiTheme

/**
 * Standardized top app bar for screens with back navigation or right-placed side menu drawer button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            BallisticAutoResizeText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                minFontSize = 14.sp
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onBackClick != null) {
                BallisticIconButton(
                    onClick = onBackClick,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate back"
                )
            } else if (onOpenDrawer != null) {
                BallisticIconButton(
                    onClick = onOpenDrawer,
                    icon = Icons.Default.Menu,
                    contentDescription = "Open side menu"
                )
            }
        },
        actions = {
            actions()
            if (onBackClick != null && onOpenDrawer != null) {
                BallisticIconButton(
                    onClick = onOpenDrawer,
                    icon = Icons.Default.Menu,
                    contentDescription = "Open side menu"
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticTopAppBarLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticTopAppBar(
            title = "Target Analysis & Grouping",
            onBackClick = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticTopAppBarDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticTopAppBar(
            title = "Target Analysis & Grouping",
            onBackClick = {}
        )
    }
}
