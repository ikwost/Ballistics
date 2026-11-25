package com.eli.ballisticspec.ui.settings.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSelectionListBottomSheet
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.ui.mapper.descriptionRes
import com.eli.ballisticspec.core.ui.mapper.icon
import com.eli.ballisticspec.core.ui.mapper.titleRes
import kotlinx.collections.immutable.toImmutableList

private val StartScreenOptions = AppStartScreen.entries.toImmutableList()

@Composable
fun StartScreenPickerBottomSheet(
    currentStartScreen: AppStartScreen,
    onSelectStartScreen: (AppStartScreen) -> Unit,
    onDismiss: () -> Unit
) {
    val titles = StartScreenOptions.associateWith { stringResource(it.titleRes) }
    val descriptions = StartScreenOptions.associateWith { stringResource(it.descriptionRes) }

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.start_screen_picker_title),
        subtitle = stringResource(R.string.start_screen_picker_subtitle),
        items = StartScreenOptions,
        selectedItem = currentStartScreen,
        onItemSelected = onSelectStartScreen,
        itemLabel = { titles.getValue(it) },
        itemSupportingText = { descriptions.getValue(it) },
        itemLeadingIcon = { screen ->
            Icon(
                imageVector = screen.icon,
                contentDescription = null,
                tint = if (screen == currentStartScreen) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )
        },
        onDismiss = onDismiss
    )
}
