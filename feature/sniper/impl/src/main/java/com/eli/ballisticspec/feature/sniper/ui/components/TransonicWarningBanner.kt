package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBanner
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBannerVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.TransonicState
import java.util.Locale

/**
 * Tactical Material 3 Notice Banner for the Mach 1.2 to 0.8 transonic transition zone
 * and subsonic flight destabilization warning.
 * Uses spring-animated icons and zero hardcoded colors.
 */
@Composable
fun TransonicWarningBanner(
    transonicState: TransonicState,
    mach: Float,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    LaunchedEffect(transonicState) {
        if (transonicState == TransonicState.TRANSONIC || transonicState == TransonicState.SUBSONIC) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    AnimatedVisibility(
        visible = transonicState != TransonicState.SUPERSONIC,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        when (transonicState) {
            TransonicState.TRANSONIC -> {
                BallisticSpecNoticeBanner(
                    title = stringResource(R.string.sniper_transonic_title_format, "%.2f".format(Locale.US, mach)),
                    subtitle = stringResource(R.string.sniper_transonic_description),
                    icon = BallisticIcons.Warning,
                    variant = BallisticSpecNoticeBannerVariant.WARNING
                )
            }
            TransonicState.SUBSONIC -> {
                BallisticSpecNoticeBanner(
                    title = stringResource(R.string.sniper_subsonic_title_format, "%.2f".format(Locale.US, mach)),
                    subtitle = stringResource(R.string.sniper_subsonic_description),
                    icon = BallisticIcons.Warning,
                    variant = BallisticSpecNoticeBannerVariant.ERROR
                )
            }
            TransonicState.SUPERSONIC -> {
                // Hidden
            }
        }
    }
}
