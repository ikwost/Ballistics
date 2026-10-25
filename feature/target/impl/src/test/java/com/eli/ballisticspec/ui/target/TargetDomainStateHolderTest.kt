package com.eli.ballisticspec.ui.target

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase
import com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.ClearTargetImpactsUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase
import com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TargetDomainStateHolderTest {

    @Test
    fun `profile calibration survives impact emission without a manual edit`() = testScope.runTest {
        userSettingsFlow.value = UserSettings().copy(
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            velocityUnit = VelocityUnit.METERS_PER_SECOND
        )
        val profile = ShootingProfile(
            id = "metric_profile",
            title = "Metric rifle",
            caliberName = "CAL_308_WIN",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Metric rifle",
            distanceYards = 300f,
            zeroDistanceYards = 200f,
            distanceUnitName = "METERS",
            velocityUnitName = "METERS_PER_SECOND",
            velocityFps = "800",
            unitSymbol = "cm",
            bulletGrain = "168"
        )
        stateHolder.domainCalculationsFlow.test {
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()
            activeProfileFlow.value = profile
            testDispatcher.scheduler.advanceUntilIdle()
            val selected = awaitItem()
            assertEquals(300f, selected.calibration.distanceValue, 0f)
            assertEquals(200f, selected.calibration.zeroDistanceValue, 0f)
            assertEquals("800", selected.calibration.metadata.velocityFps)

            stateHolder.addImpact(0, PointF(0.5f, 0.5f))
            testDispatcher.scheduler.advanceUntilIdle()
            val afterImpact = awaitItem()
            assertEquals(300f, afterImpact.calibration.distanceValue, 0f)
            assertEquals(200f, afterImpact.calibration.zeroDistanceValue, 0f)
            assertEquals("800", afterImpact.calibration.metadata.velocityFps)
            assertEquals(1, afterImpact.groups[0].impacts.size)
            cancelAndConsumeRemainingEvents()
        }
    }

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val activeProfileFlow = MutableStateFlow<ShootingProfile?>(null)
    private val userSettingsFlow = MutableStateFlow(UserSettings())

    private lateinit var stateHolder: TargetDomainStateHolder

    @Before
    fun setUp() {
        stateHolder = TargetDomainStateHolder(
            initialTargetImageUri = "file:///test_image.jpg",
            activeProfileFlow = activeProfileFlow,
            userSettingsFlow = userSettingsFlow,
            calculateShotGroupUseCase = CalculateShotGroupUseCase(testDispatcher),
            rotateTargetImageUseCase = RotateTargetImageUseCase(),
            addTargetImpactUseCase = AddTargetImpactUseCase(),
            updateTargetImpactUseCase = UpdateTargetImpactUseCase(),
            undoTargetImpactUseCase = UndoTargetImpactUseCase(),
            clearTargetImpactsUseCase = ClearTargetImpactsUseCase(),
            setTargetAimPointUseCase = SetTargetAimPointUseCase(),
            addTargetGroupUseCase = AddTargetGroupUseCase(),
            defaultDispatcher = testDispatcher
        )
    }

    @Test
    fun `Session Unit Isolation preserves manual calibration changes when active profile emits`() = testScope.runTest {
        val testProfile = ShootingProfile(
            id = "profile_1",
            title = "AR-15 Precision",
            distanceYards = 100f,
            caliberName = "CAL_223_REM",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "AR-15 Precision",
            bulletGrain = "55",
            gunTypeName = "AR15",
            distanceUnitName = "YARDS",
            velocityUnitName = "FEET_PER_SECOND",
            velocityFps = "2750",
            riserHeightInches = 0.0f,
            zeroDistanceYards = 100f
        )

        stateHolder.domainCalculationsFlow.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val initial = awaitItem()
            assertEquals(DistanceUnit.YARDS, initial.calibration.distanceUnit)

            // 1. Select profile
            activeProfileFlow.value = testProfile
            testDispatcher.scheduler.advanceUntilIdle()
            val withProfile = awaitItem()
            assertEquals(DistanceUnit.YARDS, withProfile.calibration.distanceUnit)
            assertEquals("profile_1", withProfile.activeProfile?.id)

            // 2. User manually changes distance unit to METERS on active session
            userSettingsFlow.value = userSettingsFlow.value.copy(distanceUnit = DistanceUnit.METERS)
            stateHolder.updateCalibration { it.copy(distanceUnit = DistanceUnit.METERS, distanceValue = 200f) }
            testDispatcher.scheduler.advanceUntilIdle()
            val afterManualChange = awaitItem()
            assertEquals(DistanceUnit.METERS, afterManualChange.calibration.distanceUnit)
            assertEquals(200f, afterManualChange.calibration.distanceValue)

            // 3. User adds a bullet impact -> domain state updates, but distance unit stays METERS
            stateHolder.addImpact(0, PointF(0.5f, 0.5f))
            testDispatcher.scheduler.advanceUntilIdle()
            val afterImpact = awaitItem()
            assertEquals(DistanceUnit.METERS, afterImpact.calibration.distanceUnit)
            assertEquals(200f, afterImpact.calibration.distanceValue)
            assertEquals(1, afterImpact.groups[0].impacts.size)

            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `rotateTargetImage inverts aspect ratio synchronously`() {
        stateHolder.setImageAspectRatio(1.5f)
        assertEquals(1.5f, stateHolder.domainState.value.aspectRatio, 0.001f)

        stateHolder.rotateTargetImage(1000f, 1000f)
        assertEquals(90f, stateHolder.domainState.value.imageRotationDegrees, 0.001f)
        assertEquals(1.0f / 1.5f, stateHolder.domainState.value.aspectRatio, 0.001f)

        stateHolder.rotateTargetImage(1000f, 1000f)
        assertEquals(180f, stateHolder.domainState.value.imageRotationDegrees, 0.001f)
        assertEquals(1.5f, stateHolder.domainState.value.aspectRatio, 0.001f)
    }

    @Test
    fun `resetCalibration preserves current aspectRatio and imageUri`() {
        stateHolder.setImageAspectRatio(1.777f)
        stateHolder.updateCalibration { it.copy(referenceP1 = PointF(0.2f, 0.2f), referenceP2 = PointF(0.8f, 0.8f)) }

        stateHolder.resetCalibration()

        val state = stateHolder.domainState.value
        assertEquals(1.777f, state.aspectRatio, 0.001f)
        assertEquals("file:///test_image.jpg", state.targetImageUri)
        assertNull(state.calibration.referenceP1)
        assertNull(state.calibration.referenceP2)
    }

    @Test
    fun `undoLastImpact correctly undoes points per AnalysisMode`() {
        stateHolder.updateCalibration { it.copy(referenceP1 = PointF(0.1f, 0.1f), referenceP2 = PointF(0.9f, 0.9f)) }

        // Undo in CALIBRATE_SCALE
        stateHolder.undoLastImpact(0, AnalysisMode.CALIBRATE_SCALE)
        assertNotNull(stateHolder.domainState.value.calibration.referenceP1)
        assertNull(stateHolder.domainState.value.calibration.referenceP2)

        stateHolder.undoLastImpact(0, AnalysisMode.CALIBRATE_SCALE)
        assertNull(stateHolder.domainState.value.calibration.referenceP1)
        assertNull(stateHolder.domainState.value.calibration.referenceP2)

        // Add impact and undo in MARK_IMPACTS
        stateHolder.addImpact(0, PointF(0.3f, 0.3f))
        assertEquals(1, stateHolder.domainState.value.groups[0].impacts.size)

        stateHolder.undoLastImpact(0, AnalysisMode.MARK_IMPACTS)
        assertEquals(0, stateHolder.domainState.value.groups[0].impacts.size)
    }
}
