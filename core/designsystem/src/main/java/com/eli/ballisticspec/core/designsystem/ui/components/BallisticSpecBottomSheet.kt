package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BottomSheetShape
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

/**
 * Universal Modal Bottom Sheet container featuring standard top corner shape tokens,
 * glassmorphic surface colors, top bar title header, and action callbacks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticSpecBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape: Shape = BottomSheetShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    showDragHandle: Boolean = true,
    maxHeightRatio: Float? = null,
    windowInsets: WindowInsets = BottomSheetDefaults.windowInsets,
    content: @Composable () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        dragHandle = if (showDragHandle) null else { {} },
        contentWindowInsets = { windowInsets },
        modifier = modifier
    ) {
        BallisticSpecBottomSheetContent(
            title = title,
            navigationIcon = navigationIcon,
            trailingAction = trailingAction,
            onDismissRequest = onDismissRequest,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            showDragHandle = false,
            maxHeightRatio = maxHeightRatio,
            content = content
        )
    }
}

/**
 * Shared visual shell for bottom sheets; callers retain scrolling and inset ownership.
 */
@Composable
fun BallisticSpecBottomSheetContent(
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    onDismissRequest: () -> Unit = {},
    shape: Shape = BottomSheetShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    showDragHandle: Boolean = false,
    maxHeightRatio: Float? = null,
    content: @Composable () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val maxHeightModifier = if (maxHeightRatio != null) {
        Modifier.heightIn(max = screenHeight * maxHeightRatio)
    } else {
        Modifier
    }

    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(maxHeightModifier)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 28.dp)
                .imePadding()
        ) {
            if (showDragHandle) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(width = 32.dp, height = 4.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ) {}
                }
            }

            if (title != null || navigationIcon != null || trailingAction != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        if (navigationIcon != null) {
                            navigationIcon()
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (trailingAction != null) {
                        trailingAction()
                    } else {
                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = BallisticIcons.Close,
                                contentDescription = stringResource(R.string.cd_close_bottom_sheet),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            content()
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecBottomSheetLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Surface {
            BallisticSpecBottomSheetContent(
                title = "Select Distance",
                showDragHandle = true,
                onDismissRequest = {}
            ) {
                Text("Content inside bottom sheet")
            }
        }
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecBottomSheetDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        Surface {
            BallisticSpecBottomSheetContent(
                title = "Select Distance",
                showDragHandle = true,
                onDismissRequest = {}
            ) {
                Text("Content inside bottom sheet")
            }
        }
    }
}
