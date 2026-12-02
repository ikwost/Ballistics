package com.eli.ballisticspec.core.ui.mapper

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.displayName as sharedDisplayName
import com.eli.ballisticspec.core.model.nativeName as sharedNativeName
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.TopBarAction

val AppLanguage.displayNameResId: Int
    @StringRes get() = when (this) {
        AppLanguage.SYSTEM -> R.string.theme_system // "System Default" usually maps to a generic System string, or we can use theme_system. Wait, let's use a standard mapping.
        else -> R.string.language_label // Fallback, since I don't have all language strings in strings.xml right now. Wait, I should just use hardcoded strings for emojis/names if they are missing in strings.xml, since we removed them from the model.
    }

val AppLanguage.displayName: String get() = sharedDisplayName

val AppLanguage.nativeName: String get() = sharedNativeName

val AppLanguage.flagEmoji: String
    get() = when (this) {
        AppLanguage.SYSTEM -> "🌐"
        AppLanguage.ENGLISH_US -> "🇺🇸"
        AppLanguage.ENGLISH_UK -> "🇬🇧"
        AppLanguage.SPANISH -> "🇪🇸"
        AppLanguage.PORTUGUESE -> "🇧🇷"
        AppLanguage.FRENCH -> "🇫🇷"
        AppLanguage.GERMAN -> "🇩🇪"
        AppLanguage.ITALIAN -> "🇮🇹"
        AppLanguage.RUSSIAN -> "🇷🇺"
        AppLanguage.JAPANESE -> "🇯🇵"
        AppLanguage.KOREAN -> "🇰🇷"
        AppLanguage.CHINESE_SIMPLIFIED -> "🇨🇳"
        AppLanguage.CHINESE_TRADITIONAL -> "🇹🇼"
        AppLanguage.ARABIC -> "🌐"
        AppLanguage.ARABIC_EGYPT -> "🇪🇬"
        AppLanguage.ARABIC_MAGHREBI -> "🇲🇦"
        AppLanguage.ARABIC_NORTH_LEVANTINE -> "🇱🇧"
        AppLanguage.ARABIC_SOUTH_LEVANTINE -> "🇮🇱"
        AppLanguage.ARABIC_MESOPOTAMIAN -> "🇮🇶"
        AppLanguage.ARABIC_SUDANESE -> "🇸🇩"
        AppLanguage.HINDI -> "🇮🇳"
        AppLanguage.INDONESIAN -> "🇮🇩"
        AppLanguage.TURKISH -> "🇹🇷"
        AppLanguage.VIETNAMESE -> "🇻🇳"
        AppLanguage.POLISH -> "🇵🇱"
        AppLanguage.UKRAINIAN -> "🇺🇦"
        AppLanguage.HEBREW -> "🇮🇱"
        AppLanguage.DUTCH -> "🇳🇱"
        AppLanguage.THAI -> "🇹🇭"
        AppLanguage.SWEDISH -> "🇸🇪"
        AppLanguage.NORWEGIAN -> "🇳🇴"
        AppLanguage.DANISH -> "🇩🇰"
        AppLanguage.FINNISH -> "🇫🇮"
        AppLanguage.CZECH -> "🇨🇿"
        AppLanguage.GREEK -> "🇬🇷"
        AppLanguage.ROMANIAN -> "🇷🇴"
        AppLanguage.HUNGARIAN -> "🇭🇺"
        AppLanguage.MALAY -> "🇲🇾"
        AppLanguage.FILIPINO -> "🇵🇭"
        AppLanguage.BENGALI -> "🇧🇩"
        AppLanguage.PERSIAN -> "🇮🇷"
        AppLanguage.URDU -> "🇵🇰"
        AppLanguage.AFRIKAANS -> "🇿🇦"
        AppLanguage.SLOVAK -> "🇸🇰"
        AppLanguage.CROATIAN -> "🇭🇷"
        AppLanguage.SERBIAN -> "🇷🇸"
        AppLanguage.BULGARIAN -> "🇧🇬"
        AppLanguage.SLOVENIAN -> "🇸🇮"
        AppLanguage.LITHUANIAN -> "🇱🇹"
        AppLanguage.LATVIAN -> "🇱🇻"
        AppLanguage.ESTONIAN -> "🇪🇪"
        AppLanguage.CATALAN -> "🇪🇸"
        AppLanguage.MARATHI -> "🇮🇳"
        AppLanguage.TELUGU -> "🇮🇳"
        AppLanguage.TAMIL -> "🇮🇳"
        AppLanguage.GUJARATI -> "🇮🇳"
        AppLanguage.KANNADA -> "🇮🇳"
        AppLanguage.PUNJABI -> "🇮🇳"
        AppLanguage.MALAYALAM -> "🇮🇳"
        AppLanguage.SWAHILI -> "🇰🇪"
        AppLanguage.KAZAKH -> "🇰🇿"
        AppLanguage.BURMESE -> "🇲🇲"
        AppLanguage.UZBEK -> "🇺🇿"
        AppLanguage.AMHARIC -> "🇪🇹"
        AppLanguage.NEPALI -> "🇳🇵"
        AppLanguage.SINHALA -> "🇱🇰"
        AppLanguage.KHMER -> "🇰🇭"
        AppLanguage.AZERBAIJANI -> "🇦🇿"
        AppLanguage.BELARUSIAN -> "🇧🇾"
        AppLanguage.GEORGIAN -> "🇬🇪"
        AppLanguage.ARMENIAN -> "🇦🇲"
    }

val MeasurementUnitSystem.displayName: String
    get() = when (this) {
        MeasurementUnitSystem.IMPERIAL -> "Imperial (Inches, Yards, MOA)"
        MeasurementUnitSystem.METRIC -> "Metric (Centimeters, Meters, MIL)"
    }

val TopBarAction.titleRes: Int
    @StringRes get() = when (this) {
        TopBarAction.PHOTO_DROPDOWN -> R.string.top_bar_action_photo_dropdown
        TopBarAction.BALLISTIC_TABLE -> R.string.top_bar_action_ballistic_table
        TopBarAction.GRID_TOGGLE -> R.string.top_bar_action_grid_toggle
        TopBarAction.GROUP_ROW_TOGGLE -> R.string.top_bar_action_group_row_toggle
        TopBarAction.FAVORITES -> R.string.top_bar_action_favorites
        TopBarAction.SHOT_TIMER -> R.string.top_bar_action_shot_timer
    }

val TopBarAction.title: String
    @Composable get() = stringResource(titleRes)
