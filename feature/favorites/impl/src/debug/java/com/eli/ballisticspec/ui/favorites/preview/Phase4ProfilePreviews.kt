package com.eli.ballisticspec.ui.favorites.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection

@Preview(name = "Discard German", widthDp = 360, heightDp = 800, locale = "de", fontScale = 1.3f)
@Composable
fun ProfileDiscardGermanRepairPreview() = ProfileDiscardPreview()

@Preview(name = "Discard Arabic", widthDp = 360, heightDp = 800, locale = "ar", uiMode = 32)
@Composable
fun ProfileDiscardArabicRepairPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ProfileDiscardPreview()
    }
}
