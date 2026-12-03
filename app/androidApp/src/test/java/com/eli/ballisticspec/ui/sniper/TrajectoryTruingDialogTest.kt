package com.eli.ballisticspec.ui.sniper

import android.content.Context
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.domain.usecase.TruingResult
import com.eli.ballisticspec.domain.usecase.TruingInput
import com.eli.ballisticspec.domain.usecase.TruingMode
import com.eli.ballisticspec.feature.sniper.ui.components.TrajectoryTruingDialog
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrajectoryTruingDialogTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun fractionalInitialDistanceRetainsItsEnteredPrecision() {
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile(),
                currentDistanceMeters = 91.44f,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = ValidateTrajectoryTruingUseCase(),
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        assertEquals("91.44", initialDistanceText())
    }

    @Test fun nonfiniteInitialDistanceStartsEmptyInsteadOfFabricatingARange() {
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile(),
                currentDistanceMeters = Float.NaN,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = ValidateTrajectoryTruingUseCase(),
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        assertEquals("", initialDistanceText())
        composeRule.onNode(hasSetTextAction()).performTextReplacement("300")
        assertEquals("300", initialDistanceText())
    }

    @Test fun positiveInfinityInitialDistanceStartsEmpty() {
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile(),
                currentDistanceMeters = Float.POSITIVE_INFINITY,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = ValidateTrajectoryTruingUseCase(),
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        assertEquals("", initialDistanceText())
    }

    @Test fun nonConvergedCalibrationCannotBePresentedOrAppliedAsValid() {
        var applies = 0
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile(),
                currentDistanceMeters = 91.44f,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = ValidateTrajectoryTruingUseCase(),
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> applies++ },
                onApplyTruedBc = { _, _ -> applies++ }
            )
        }
        composeRule.onNodeWithText("Calculate Trued Calibration").performScrollTo().performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodes(hasText("Simulated Elevation at Target:", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Converged").assertDoesNotExist()
        composeRule.onNodeWithText("CALIBRATED VELOCITY").assertDoesNotExist()
        val unavailableLabel = ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.sniper_solution_unavailable)
        composeRule.onNodeWithText(unavailableLabel).assertExists()
        assertEquals(0, composeRule.onAllNodes(hasText(" FPS (", substring = true)).fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Apply to Session").assertIsNotEnabled()
        composeRule.onNodeWithText("Apply to Profile").assertIsNotEnabled()
        assertEquals(0, applies)
    }

    @Test fun ordinarySolverFailureRestoresCalculateAction() {
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile().copy(velocityFps = "1050"),
                currentDistanceMeters = 200f,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = ValidateTrajectoryTruingUseCase(),
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("Calculate Trued Calibration").performScrollTo().performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodes(hasText("Calculate Trued Calibration"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Calculate Trued Calibration").assertIsEnabled()
        composeRule.onNodeWithText("Failed to calculate trajectory.").assertExists()
    }

    @Test fun editingDistanceWhileEarlierCalculationIsPendingCannotPublishItsResult() {
        val oldCompletion = CompletableDeferred<TruingResult>()
        val calls = AtomicInteger()
        val delayedUseCase: ValidateTrajectoryTruingUseCase = mockk()
        coEvery { delayedUseCase.invoke(any()) } coAnswers {
            calls.incrementAndGet()
            withContext(NonCancellable) { oldCompletion.await() }
        }
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile(),
                currentDistanceMeters = 91.44f,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = delayedUseCase,
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("Calculate Trued Calibration").performScrollTo().performClick()
        composeRule.waitUntil(20_000) { calls.get() == 1 }
        composeRule.onNode(hasSetTextAction()).performTextReplacement("300")
        oldCompletion.complete(validResult())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Apply to Session").assertDoesNotExist()
        composeRule.onNodeWithText("Apply to Profile").assertDoesNotExist()
    }

    @Test fun olderCompletionCannotClearNewerModeRequestOrEnableItsApply() {
        val velocityCompletion = CompletableDeferred<TruingResult>()
        val bcCompletion = CompletableDeferred<TruingResult>()
        val calls = AtomicInteger()
        val delayedUseCase: ValidateTrajectoryTruingUseCase = mockk()
        coEvery { delayedUseCase.invoke(any()) } coAnswers {
            calls.incrementAndGet()
            val request = firstArg<TruingInput>()
            if (request.mode == TruingMode.MUZZLE_VELOCITY) {
                withContext(NonCancellable) { velocityCompletion.await() }
            } else {
                bcCompletion.await()
            }
        }
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = profile(),
                currentDistanceMeters = 300f,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = delayedUseCase,
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("Calculate Trued Calibration").performScrollTo().performClick()
        composeRule.waitUntil(20_000) { calls.get() == 1 }
        composeRule.onNodeWithText("True BC (Drag)").performClick()
        composeRule.onNodeWithText("Calculate Trued Calibration").performScrollTo().performClick()
        composeRule.waitUntil(20_000) { calls.get() == 2 }
        velocityCompletion.complete(validResult())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Calculating Calibration...").assertExists()
        composeRule.onNodeWithText("Apply to Session").assertDoesNotExist()

        bcCompletion.complete(validResult().copy(truedBc = 0.5f, deltaBc = 0.038f))
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodes(hasText("Apply to Session")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Apply to Session").assertIsEnabled()
    }

    @Test fun replacingProfileWhileCalculationIsPendingCannotPublishOldResult() {
        val completion = CompletableDeferred<TruingResult>()
        val calls = AtomicInteger()
        val delayedUseCase: ValidateTrajectoryTruingUseCase = mockk()
        coEvery { delayedUseCase.invoke(any()) } coAnswers {
            calls.incrementAndGet()
            withContext(NonCancellable) { completion.await() }
        }
        val activeProfile = mutableStateOf(profile())
        composeRule.setContent {
            TrajectoryTruingDialog(
                profile = activeProfile.value,
                currentDistanceMeters = 300f,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                validateTruingUseCase = delayedUseCase,
                onDismissRequest = {},
                onApplyTruedVelocity = { _, _ -> },
                onApplyTruedBc = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("Calculate Trued Calibration").performScrollTo().performClick()
        composeRule.waitUntil(20_000) { calls.get() == 1 }
        composeRule.runOnIdle { activeProfile.value = profile().copy(id = "replacement") }
        completion.complete(validResult())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Apply to Session").assertDoesNotExist()
    }

    private fun validResult() = TruingResult(
        originalVelocityFps = 2600f,
        truedVelocityFps = 2700f,
        originalVelocityMps = 792.48f,
        truedVelocityMps = 822.96f,
        originalBc = 0.462f,
        truedBc = 0.462f,
        deltaVelocityFps = 100f,
        deltaBc = 0f,
        simulatedElevationMil = 1.3f,
        targetElevationMil = 1.3f,
        isConverged = true
    )

    private fun initialDistanceText(): String = composeRule.onNode(hasSetTextAction())
        .fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun profile() = ShootingProfile(
        id = "w01-ui",
        title = ".308 Win",
        distanceYards = 100f,
        caliberName = "308_WIN",
        unitSymbol = "INCHES",
        turretIncrementName = "MOA_QUARTER",
        rifleName = "Fixture Rifle",
        bulletGrain = "168",
        velocityFps = "2600",
        ballisticCoefficient = 0.462f,
        zeroDistanceYards = 100f,
        gunTypeName = "BOLT_ACTION"
    )
}
