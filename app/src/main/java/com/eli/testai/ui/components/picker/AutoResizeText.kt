package com.eli.testai.ui.components.picker

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Text composable that dynamically auto-scales font size down to [minFontSize]
 * using Compose's native [TextAutoSize.StepBased] API before truncating with [TextOverflow.Ellipsis].
 */
@Composable
fun AutoResizeText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 13.sp,
    targetFontSize: TextUnit = style.fontSize
) {
    val resolvedMaxFontSize = when {
        targetFontSize.isSpecified -> targetFontSize
        style.fontSize.isSpecified -> style.fontSize
        else -> 20.sp
    }

    Text(
        text = text,
        color = color,
        fontWeight = fontWeight,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = resolvedMaxFontSize,
            stepSize = 1.sp
        ),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun AutoResizeTextPreview() {
    MaterialTheme {
        AutoResizeText(
            text = "Long Parameter Title Example For Bottom Sheet",
            style = MaterialTheme.typography.titleLarge
        )
    }
}
