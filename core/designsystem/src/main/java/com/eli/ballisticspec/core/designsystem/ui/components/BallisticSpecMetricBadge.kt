package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticType
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits

/** Display-only metric. Callers supply already formatted text, units and status. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun BallisticSpecMetricBadge(
    text: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    status: String? = null,
    style: TextStyle = BallisticType.statMetric,
    unitStyle: TextStyle = BallisticType.statUnit,
    statusStyle: TextStyle = MaterialTheme.typography.labelSmall,
    color: Color = LocalContentColor.current,
    statusColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    unitColor: Color = color,
    valueContent: (@Composable (TextStyle, Color) -> Unit)? = null
) {
    val spacing = LocalSpacing.current
    val valueStyle = style.withTabularDigits().copy(textDirection = TextDirection.ContentOrLtr)
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            if (valueContent == null) {
                Text(text = text, style = valueStyle, color = color)
            } else {
                valueContent(valueStyle, color)
            }
            if (!unit.isNullOrBlank()) {
                Text(text = unit, style = unitStyle, color = unitColor)
            }
        }
        if (!status.isNullOrBlank()) {
            Text(text = status, style = statusStyle, color = statusColor)
        }
    }
}
