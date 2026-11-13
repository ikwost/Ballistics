package com.eli.ballisticspec.feature.sniper.ui.preview

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview

@Composable
private fun SniperConfiguration(landscape: Boolean = false) {
    val baseContext = LocalContext.current
    val configuration = Configuration(LocalConfiguration.current).apply {
        orientation = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
    }
    val previewContext = remember(baseContext, configuration) { baseContext.createConfigurationContext(configuration) }
    CompositionLocalProvider(
        LocalContext provides previewContext,
        LocalResources provides previewContext.resources,
        LocalConfiguration provides previewContext.resources.configuration
    ) { SniperVisualScreen(SniperVisualFixtures.solved) }
}

@Preview(name = "Sniper phone 360 portrait", widthDp = 360, heightDp = 780, locale = "en")
@Composable
private fun SniperPhone360Preview() = SniperConfiguration()

@Preview(name = "Sniper portrait width 600", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun SniperWidth600Preview() = SniperConfiguration()

@Preview(name = "Sniper portrait width 601", widthDp = 601, heightDp = 900, locale = "en")
@Composable
private fun SniperWidth601Preview() = SniperConfiguration()

@Preview(name = "Sniper coherent landscape", widthDp = 800, heightDp = 360, locale = "en")
@Composable
private fun SniperLandscapePreview() = SniperConfiguration(landscape = true)

@Preview(name = "Sniper compact large font", widthDp = 320, heightDp = 640, locale = "en", fontScale = 2f)
@Composable
private fun SniperLargeFontPreview() = SniperConfiguration()
