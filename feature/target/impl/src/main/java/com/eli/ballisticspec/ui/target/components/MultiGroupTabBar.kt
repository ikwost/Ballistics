package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction

/**
 * M3 Multi-Group Filter Chip Tab Selector Bar with Telegram-style spring reordering and bouncy press.
 */
@Composable
fun MultiGroupTabBar(
    groups: List<ShotGroup>,
    activeGroupIndex: Int,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(
            items = groups,
            key = { _, group -> group.id }
        ) { index, group ->
            val isActive = index == activeGroupIndex
            val chipInteractionSource = remember(group.id) { MutableInteractionSource() }
            FilterChip(
                selected = isActive,
                onClick = { onAction(TargetAnalysisUiAction.SelectGroup(index)) },
                interactionSource = chipInteractionSource,
                label = {
                    val countText = if (group.impacts.isNotEmpty()) " (${group.impacts.size})" else ""
                    Text(
                        text = stringResource(R.string.label_group_name_format, group.name) + countText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier
                    .animateItem()
                    .padding(end = 6.dp)
                    .bounceClick(interactionSource = chipInteractionSource, enabled = true),
                shape = MaterialTheme.shapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(group.colorHex),
                    selectedLabelColor = Color.Black,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
        item {
            val addInteractionSource = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = { onAction(TargetAnalysisUiAction.AddGroup) },
                interactionSource = addInteractionSource,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .height(32.dp)
                    .bounceClick(interactionSource = addInteractionSource, enabled = true)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_add_group),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 2.dp)
                )
                Text(
                    stringResource(R.string.label_add_group),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}





