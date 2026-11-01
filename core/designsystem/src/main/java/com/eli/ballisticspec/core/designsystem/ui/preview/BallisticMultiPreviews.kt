package com.eli.ballisticspec.core.designsystem.ui.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview

/** Themes: Light & AMOLED Dark */
@Preview(name = "Light Mode", group = "Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark Mode", group = "Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class BallisticThemePreviews

/** Device Form Factors: Phone, Landscape HUD, Tablet */
@Preview(name = "Phone Portrait", group = "Devices", device = Devices.PHONE)
@Preview(name = "Landscape HUD", group = "Devices", device = "spec:width=915dp,height=412dp,dpi=420")
@Preview(name = "Tablet", group = "Devices", device = Devices.TABLET)
annotation class BallisticDevicePreviews

/** Accessibility Font Scaling: 1.0x to 2.0x TalkBack */
@Preview(name = "Font 1.0x", group = "Accessibility", fontScale = 1.0f)
@Preview(name = "Font 1.5x Large", group = "Accessibility", fontScale = 1.5f)
@Preview(name = "Font 2.0x Max A11y", group = "Accessibility", fontScale = 2.0f)
annotation class BallisticFontScalePreviews

/** Locales: English LTR, German Long Text, Hebrew RTL */
@Preview(name = "English (LTR)", group = "Locales", locale = "en")
@Preview(name = "German (Long Text)", group = "Locales", locale = "de")
@Preview(name = "Hebrew (RTL)", group = "Locales", locale = "he")
annotation class BallisticLocalePreviews

/** Master Screen Preview (Theme + Devices) */
@BallisticThemePreviews
@BallisticDevicePreviews
annotation class BallisticScreenPreviews
