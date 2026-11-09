package com.eli.ballisticspec.core.designsystem.ui.components

import android.content.res.Configuration
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment

@Preview(name = "compact light", widthDp = 320, heightDp = 1200, locale = "en", showBackground = true)
@Preview(name = "compact dark German 2x", widthDp = 320, heightDp = 1800, locale = "de", fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "expanded Arabic 1.5x", widthDp = 840, heightDp = 1200, locale = "ar", fontScale = 1.5f, showBackground = true)
@Preview(name = "expanded dark", widthDp = 840, heightDp = 1200, locale = "de",
    uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
private annotation class BannerPreviewConfigurations

@Composable
private fun BannerPreviewBody(content: @Composable () -> Unit) {
    val direction = if (LocalConfiguration.current.layoutDirection == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        BallisticPreviewEnvironment {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
        }
    }
}

@BannerPreviewConfigurations
@Composable
private fun LegacyNoticeBannerVariantsPreview() {
    BannerPreviewBody {
        BallisticSpecNoticeBannerVariant.entries.forEach { variant ->
            BallisticSpecNoticeBanner(title = stringResource(R.string.digital_coach_title),
                subtitle = stringResource(R.string.tools_wez_description), variant = variant)
        }
    }
}

@BannerPreviewConfigurations
@Composable
private fun ExplicitNoticeBannerAppearancesPreview() {
    BannerPreviewBody {
        // Prospective coach presentation fixtures: integration remains a Phase 3 task.
        listOf(Color(0xFFFFB74D), Color(0xFF64B5F6), Color(0xFF81C784)).forEach { accent ->
            BallisticSpecNoticeBanner(title = stringResource(R.string.digital_coach_title),
                subtitle = stringResource(R.string.coach_uniform_group),
                appearance = BallisticSpecNoticeBannerAppearance(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                    borderColor = accent.copy(alpha = 0.35f), iconColor = accent, titleColor = accent,
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                    iconContainerColor = accent.copy(alpha = 0.18f)))
        }
        BallisticSpecNoticeBanner(title = stringResource(R.string.language_label),
            subtitle = stringResource(R.string.tools_wez_description),
            appearance = BallisticSpecNoticeBannerAppearance(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                borderColor = MaterialTheme.colorScheme.error, iconColor = MaterialTheme.colorScheme.tertiary,
                titleColor = MaterialTheme.colorScheme.primary, subtitleColor = MaterialTheme.colorScheme.onSecondaryContainer),
            buttonText = stringResource(R.string.btn_apply), onButtonClick = {})
    }
}
