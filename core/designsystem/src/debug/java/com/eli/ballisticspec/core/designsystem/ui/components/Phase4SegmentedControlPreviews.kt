package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import kotlinx.collections.immutable.persistentListOf

@Preview(name = "Arabic first segment", widthDp = 360, heightDp = 160, locale = "ar", uiMode = 32)
@Composable
fun SegmentsArabicFirstPreview() = ArabicSelectionPreview(0)

@Preview(name = "Arabic last segment", widthDp = 360, heightDp = 160, locale = "ar", uiMode = 32)
@Composable
fun SegmentsArabicLastPreview() = ArabicSelectionPreview(2)

@Composable
private fun ArabicSelectionPreview(index: Int) {
    BallisticPreviewEnvironment {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Column(Modifier.padding(16.dp)) {
            BallisticSpecSegmentedControl(
                items = persistentListOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark),
                selectedIndex = index,
                onItemSelected = {},
                itemLabel = { stringResource(it) }
            )
          }
        }
    }
}
