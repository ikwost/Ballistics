package com.eli.ballisticspec.ui.favorites.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.model.ZeroingLevel
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState
import com.eli.ballisticspec.ui.favorites.AddProfileContent
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor

/** Canonical grain/inch/Celsius/hPa/m/s snapshots; explicit independent units and generation zero. */
internal object ProfileFormPreviewFixtures {
    val blank = AddEditProfileUiState()
    val complete = blank.copy(id = "preview-profile", isEditing = true, profileTitle = "Preview precision rifle", isModified = true)
    val validation = complete.copy(profileTitle = "", nameErrorResId = R.string.err_profile_name_empty)
    val saving = complete.copy(isSaving = true)
    val discard = complete.copy(showDiscardDialog = true)
    val precision = complete.copy(zeroingLevel = ZeroingLevel.COMPLEX)
}

@Composable
internal fun ProfileFormPreview(form: AddEditProfileUiState, imagePainter: androidx.compose.ui.graphics.painter.Painter? = null, dark: Boolean = false) {
    val environment = remember(form) {
        mapOf(
            ProfileEnvironmentUnitEditor.Field.TEMPERATURE to ProfileEnvironmentUnitEditor.Value(form.zeroTemperatureCelsius, TemperatureUnit.CELSIUS),
            ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE to ProfileEnvironmentUnitEditor.Value(form.zeroPowderTempCelsius, TemperatureUnit.CELSIUS),
            ProfileEnvironmentUnitEditor.Field.PRESSURE to ProfileEnvironmentUnitEditor.Value(form.zeroPressureHpa, PressureUnit.HECTOPASCALS),
            ProfileEnvironmentUnitEditor.Field.CROSSWIND to ProfileEnvironmentUnitEditor.Value(form.zeroCrosswindMps, WindSpeedUnit.METERS_PER_SECOND)
        )
    }
    val dimensions = remember(form) {
        mapOf(
            ProfileBulletDimensionEditor.Field.TWIST to ProfileBulletDimensionEditor.Value(form.barrelTwistInches, BulletDimensionUnit.INCHES),
            ProfileBulletDimensionEditor.Field.LENGTH to ProfileBulletDimensionEditor.Value(form.bulletLengthInches, BulletDimensionUnit.INCHES)
        )
    }
    val weight = remember(form.bulletGrain) { ProfileBulletWeightEditor.State(form.bulletGrain, BulletWeightUnit.GRAINS) }
    BallisticPreviewEnvironment(darkTheme = dark) {
        AddProfileContent(
            uiState = form, environmentEditor = environment, dimensions = dimensions, weightEditor = weight,
            onAction = {}, onNavigateBack = {}, onTakeCameraPhoto = {}, onPickGalleryPhoto = {},
            imagePainter = imagePainter
        )
    }
}

@Preview(name = "Profile form - blank new", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfileBlankPreview() = ProfileFormPreview(ProfileFormPreviewFixtures.blank)

@Preview(name = "Profile form - complete edit", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfileCompletePreview() = ProfileFormPreview(ProfileFormPreviewFixtures.complete)

@Preview(name = "Profile form - validation", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfileValidationPreview() = ProfileFormPreview(ProfileFormPreviewFixtures.validation)

@Preview(name = "Profile form - saving", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfileSavingPreview() = ProfileFormPreview(ProfileFormPreviewFixtures.saving)

@Preview(name = "Profile form - dirty discard", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun ProfileDiscardPreview() = ProfileFormPreview(ProfileFormPreviewFixtures.discard)

@Preview(name = "Profile form - precision zero", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfilePrecisionPreview() = ProfileFormPreview(ProfileFormPreviewFixtures.precision)

@BallisticThemePreviews
@Composable
private fun AddProfileScreen_StateMatrix_Preview(
    @PreviewParameter(FavoritesProfileUiStateProvider::class) form: AddEditProfileUiState
) {
    ProfileFormPreview(form = form)
}
