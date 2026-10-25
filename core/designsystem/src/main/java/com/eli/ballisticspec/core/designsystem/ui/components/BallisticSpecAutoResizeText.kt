package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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
 * to fit single-line constrained spaces, falling back to [overflow] (Ellipsis) if text exceeds space.
 * Built without SubcomposeLayout to ensure safe measurement inside FlowRows and Intrinsic layouts.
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
    var currentFontSize by remember(text, initialFontSize) { mutableStateOf(initialFontSize) }
    var readyToDraw by remember(text, initialFontSize) { mutableStateOf(false) }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        color = color,
        fontSize = currentFontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        style = style,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && maxLines == 1) {
                if (currentFontSize.isSp && minFontSize.isSp && currentFontSize.value > minFontSize.value) {
                    val nextSize = (currentFontSize.value - 1f).coerceAtLeast(minFontSize.value).sp
                    if (nextSize != currentFontSize) {
                        currentFontSize = nextSize
                    } else {
                        readyToDraw = true
                    }
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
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
