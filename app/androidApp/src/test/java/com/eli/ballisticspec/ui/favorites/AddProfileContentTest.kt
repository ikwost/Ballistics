package com.eli.ballisticspec.ui.favorites

import android.content.Context
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AddProfileContentTest {
    @get:Rule val rule = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val form = AddEditProfileUiState(profileTitle = "Preview profile", bulletGrain = "175", isModified = true)

    @Before fun setup() {
        stopKoin()
        startKoin { modules(module { single<ImageAcquisitionRepository> { mockk() } }) }
    }

    @After fun cleanup() = stopKoin()

    private fun environment(f: AddEditProfileUiState) = mapOf(
        ProfileEnvironmentUnitEditor.Field.TEMPERATURE to ProfileEnvironmentUnitEditor.Value(f.zeroTemperatureCelsius, TemperatureUnit.CELSIUS),
        ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE to ProfileEnvironmentUnitEditor.Value(f.zeroPowderTempCelsius, TemperatureUnit.CELSIUS),
        ProfileEnvironmentUnitEditor.Field.PRESSURE to ProfileEnvironmentUnitEditor.Value(f.zeroPressureHpa, PressureUnit.HECTOPASCALS),
        ProfileEnvironmentUnitEditor.Field.CROSSWIND to ProfileEnvironmentUnitEditor.Value(f.zeroCrosswindMps, WindSpeedUnit.METERS_PER_SECOND)
    )

    private fun dimensions(f: AddEditProfileUiState) = mapOf(
        ProfileBulletDimensionEditor.Field.TWIST to ProfileBulletDimensionEditor.Value(f.barrelTwistInches, BulletDimensionUnit.INCHES),
        ProfileBulletDimensionEditor.Field.LENGTH to ProfileBulletDimensionEditor.Value(f.bulletLengthInches, BulletDimensionUnit.INCHES)
    )

    @Composable
    private fun Content(
        state: AddEditProfileUiState = form,
        weight: ProfileBulletWeightEditor.State = ProfileBulletWeightEditor.State(state.bulletGrain, BulletWeightUnit.GRAINS),
        onAction: (AddEditProfileUiAction) -> Unit = {},
        onBack: () -> Unit = {},
        onCamera: () -> Unit = {},
        onGallery: () -> Unit = {}
    ) {
        BallisticPreviewEnvironment(darkTheme = false) {
            AddProfileContent(state, environment(state), dimensions(state), weight, onAction, onBack, onCamera, onGallery)
        }
    }

    @Test fun discardConfirmationUsesRawBackEvenWhileFormIsDirty() {
        val actions = mutableListOf<AddEditProfileUiAction>()
        var backs = 0
        rule.setContent { Content(form.copy(showDiscardDialog = true), onAction = { actions += it }, onBack = { backs++ }) }

        rule.onNodeWithText(context.getString(R.string.action_discard)).performClick()
        assertEquals(listOf(AddEditProfileUiAction.SetDiscardDialogVisible(false), AddEditProfileUiAction.DiscardDraft), actions)
        assertEquals(1, backs)
    }

    @Test fun unitChangeDispatchesTheCurrentlyRepresentedWeightGeneration() {
        val weight = mutableStateOf(ProfileBulletWeightEditor.State("175", BulletWeightUnit.GRAINS, 4))
        val actions = mutableListOf<AddEditProfileUiAction>()
        rule.setContent { Content(weight = weight.value, onAction = { actions += it }) }

        rule.runOnIdle { weight.value = ProfileBulletWeightEditor.State("11.34", BulletWeightUnit.GRAMS, 9) }
        rule.onNode(hasSetTextAction() and hasText("11.34")).performScrollTo().performTextReplacement("11.50")
        assertTrue(actions.contains(AddEditProfileUiAction.BulletWeightTextChanged("11.50", BulletWeightUnit.GRAMS, 9)))
    }

    @Test fun cameraSelectionUsesTheSuppliedCallback() = imageSelection(camera = true)
    @Test fun gallerySelectionUsesTheSuppliedCallback() = imageSelection(camera = false)

    private fun imageSelection(camera: Boolean) {
        var cameraCalls = 0
        var galleryCalls = 0
        rule.setContent {
            Content(form.copy(showImagePickerSheet = true), onCamera = { cameraCalls++ }, onGallery = { galleryCalls++ })
        }
        val label = context.getString(if (camera) R.string.take_photo_camera else R.string.pick_photo_gallery)
        rule.onNodeWithText(label).performClick()
        assertEquals(if (camera) 1 else 0, cameraCalls)
        assertEquals(if (camera) 0 else 1, galleryCalls)
    }

    @Test fun routeKeepsIdentityDirtyBackAndSaveCompletionEffects() {
        val state = MutableStateFlow(form)
        val identity = mutableStateOf<String?>(null)
        val actions = mutableListOf<AddEditProfileUiAction>()
        val viewModel = mockk<AddEditProfileViewModel>(relaxed = true)
        every { viewModel.uiState } returns state
        every { viewModel.environmentEditorState } returns MutableStateFlow(environment(form))
        every { viewModel.bulletDimensionEditorState } returns MutableStateFlow(dimensions(form))
        every { viewModel.bulletWeightEditorState } returns MutableStateFlow(ProfileBulletWeightEditor.State("175", BulletWeightUnit.GRAINS))
        every { viewModel.onAction(any()) } answers { actions += firstArg<AddEditProfileUiAction>(); Unit }
        var dispatcher: OnBackPressedDispatcher? = null
        var backs = 0
        var saved = 0
        rule.setContent {
            val owner = LocalOnBackPressedDispatcherOwner.current
            SideEffect { dispatcher = owner?.onBackPressedDispatcher }
            BallisticPreviewEnvironment(darkTheme = false) {
                AddProfileScreen(identity.value, onNavigateBack = { backs++ }, onProfileSaved = { saved++ }, viewModel = viewModel)
            }
        }
        rule.runOnIdle { dispatcher!!.onBackPressed() }
        assertTrue(actions.contains(AddEditProfileUiAction.SetDiscardDialogVisible(true)))
        assertEquals(0, backs)
        rule.runOnIdle { identity.value = "preview-edit"; state.value = state.value.copy(id = "preview-edit", isEditing = true) }
        rule.runOnIdle { state.value = state.value.copy(saveSuccess = true) }
        rule.runOnIdle { state.value = state.value.copy(notes = "Unrelated recomposition") }
        assertEquals(1, saved)
        assertEquals(1, actions.count { it == AddEditProfileUiAction.SaveSuccessConsumed })
        assertEquals(listOf(AddEditProfileUiAction.InitWithProfile(null), AddEditProfileUiAction.InitWithProfile("preview-edit")), actions.filterIsInstance<AddEditProfileUiAction.InitWithProfile>())
    }
}
