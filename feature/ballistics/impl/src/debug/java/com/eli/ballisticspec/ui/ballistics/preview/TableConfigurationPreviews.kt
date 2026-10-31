package com.eli.ballisticspec.ui.ballistics.preview

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/** Matching Context/Resources/configuration; density remains the renderer's density. */
@Composable
private fun TableConfiguredPreview(width: Int, height: Int, language: String, dark: Boolean) {
    val baseContext = LocalContext.current
    val original = LocalConfiguration.current
    val fontScale = LocalDensity.current.fontScale
    val locale = remember(language) { Locale.forLanguageTag(language) }
    val configured = remember(baseContext, original, width, height, locale, dark, fontScale) {
        baseContext.createConfigurationContext(Configuration(original).apply {
            screenWidthDp = width
            screenHeightDp = height
            smallestScreenWidthDp = minOf(width, height)
            orientation = if (width > height) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            this.fontScale = fontScale
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        })
    }
    val configuration = configured.resources.configuration
    check(configuration.screenWidthDp == width && configuration.screenHeightDp == height)
    check(configuration.locales[0].language == locale.language)
    check(configuration.densityDpi == original.densityDpi)
    CompositionLocalProvider(
        LocalContext provides configured,
        LocalResources provides configured.resources,
        LocalConfiguration provides configuration,
        LocalLayoutDirection provides if (configuration.layoutDirection == 1) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        TablePreview(BallisticTablePreviewFixtures.populated, dark = dark)
    }
}

@Preview(name = "Table populated Dark", widthDp = 360, heightDp = 800, locale = "en", fontScale = 1f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TablePopulatedDarkPreview() = TableConfiguredPreview(360, 800, "en", true)

@Preview(name = "Table populated Expanded", widthDp = 840, heightDp = 1180, locale = "en", fontScale = 1f)
@Composable
private fun TablePopulatedExpandedPreview() = TableConfiguredPreview(840, 1180, "en", false)

@Preview(name = "Table populated Landscape", widthDp = 800, heightDp = 360, locale = "en", fontScale = 1f)
@Composable
private fun TablePopulatedLandscapePreview() = TableConfiguredPreview(800, 360, "en", false)

@Preview(name = "Table populated German", widthDp = 360, heightDp = 800, locale = "de", fontScale = 1.3f)
@Composable
private fun TablePopulatedGermanPreview() = TableConfiguredPreview(360, 800, "de", false)

@Preview(name = "Table populated Arabic", widthDp = 360, heightDp = 800, locale = "ar", fontScale = 1f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TablePopulatedArabicPreview() = TableConfiguredPreview(360, 800, "ar", true)

@Preview(name = "Table custom distance C1", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TableCustomDistanceCompactPreview() = TablePreview(BallisticTablePreviewFixtures.populated)

@Preview(name = "Table alternate columns C1", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TableAlternateCompactPreview() = TablePreview(BallisticTablePreviewFixtures.alternate)

