package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

/**
 * Modern App Standard text composable that auto-scales font size down to [minFontSize]
 * to fit constrained spaces, falling back to [overflow] if text exceeds space.
 * Built with native Compose TextAutoSize (StepBased) to ensure safe measurement inside
 * Intrinsic layouts, FlowRows, and Row/Column containers with full grow-back support.
 */
@Composable
fun BallisticSpecAutoResizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    softWrap: Boolean = true,
    maxLines: Int = 1,
    minFontSize: TextUnit = 13.sp,
    style: TextStyle = LocalTextStyle.current
) {
    val initialFontSize = if (fontSize != TextUnit.Unspecified) fontSize else if (style.fontSize != TextUnit.Unspecified) style.fontSize else 16.sp
    val effectiveMinFontSize = if (minFontSize != TextUnit.Unspecified) minFontSize else 10.sp
    val resolvedColor = if (color != Color.Unspecified) color else if (style.color != Color.Unspecified) style.color else LocalContentColor.current

    val mergedStyle = style.merge(
        TextStyle(
            color = resolvedColor,
            fontSize = initialFontSize,
            fontWeight = fontWeight ?: style.fontWeight,
            textAlign = textAlign ?: style.textAlign,
            lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight else style.lineHeight,
            fontFamily = fontFamily ?: style.fontFamily,
            textDecoration = textDecoration ?: style.textDecoration,
            fontStyle = fontStyle ?: style.fontStyle,
            letterSpacing = if (letterSpacing != TextUnit.Unspecified) letterSpacing else style.letterSpacing
        )
    )

    val autoSize = if (initialFontSize.isSp && effectiveMinFontSize.isSp && initialFontSize.value > effectiveMinFontSize.value) {
        TextAutoSize.StepBased(
            minFontSize = effectiveMinFontSize,
            maxFontSize = initialFontSize,
            stepSize = 1.sp
        )
    } else {
        null
    }

    BasicText(
        text = text,
        modifier = modifier,
        style = mergedStyle,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        autoSize = autoSize
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecAutoResizeTextLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecAutoResizeText(
            text = "Long Ballistic Parameter Title Example That Scales Down",
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecAutoResizeTextDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSpecAutoResizeText(
            text = "Long Ballistic Parameter Title Example That Scales Down",
            style = MaterialTheme.typography.titleLarge
        )
    }
}
