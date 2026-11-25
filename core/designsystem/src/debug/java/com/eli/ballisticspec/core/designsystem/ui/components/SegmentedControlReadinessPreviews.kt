package com.eli.ballisticspec.core.designsystem.ui.components

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import java.util.Locale
import kotlinx.collections.immutable.persistentListOf

@Composable
private fun ThemeSegments(localeTag: String, dark: Boolean = false) {
    val baseContext = LocalContext.current
    val configuration = Configuration(LocalConfiguration.current).apply {
        val locale = Locale.forLanguageTag(localeTag)
        setLocales(LocaleList(locale))
        setLayoutDirection(locale)
    }
    val previewContext = remember(baseContext, configuration) { baseContext.createConfigurationContext(configuration) }
    CompositionLocalProvider(
        LocalContext provides previewContext,
        LocalResources provides previewContext.resources,
        LocalConfiguration provides previewContext.resources.configuration,
        LocalLayoutDirection provides if (localeTag == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        BallisticPreviewEnvironment(darkTheme = dark) {
            Box(Modifier.padding(16.dp)) {
                BallisticSpecSegmentedControl(
                    items = persistentListOf(
                        R.string.theme_system,
                        R.string.theme_light,
                        R.string.theme_dark,
                        R.string.theme_night_vision
                    ),
                    selectedIndex = 3,
                    onItemSelected = {},
                    itemLabel = { stringResource(it) }
                )
            }
        }
    }
}

@Preview(name = "Segments German font 1.3", widthDp = 360, heightDp = 240, locale = "de", fontScale = 1.3f)
@Composable
private fun SegmentsGermanPreview() = ThemeSegments("de")

@Preview(name = "Segments Arabic selected Dark", widthDp = 360, heightDp = 240, locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SegmentsArabicPreview() = ThemeSegments("ar", dark = true)

@Preview(name = "Segments compact font 2", widthDp = 320, heightDp = 640, locale = "en", fontScale = 2f)
@Composable
private fun SegmentsLargeFontPreview() = ThemeSegments("en")
