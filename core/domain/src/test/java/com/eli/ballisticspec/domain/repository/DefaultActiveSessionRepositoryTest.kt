package com.eli.ballisticspec.domain.repository

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultActiveSessionRepositoryTest {

    private lateinit var repository: DefaultActiveSessionRepository
    private lateinit var observeUseCase: ObserveActiveCalibrationUseCase
    private lateinit var updateUseCase: UpdateActiveCalibrationUseCase
    private lateinit var resetUseCase: ResetActiveCalibrationUseCase

    @Before
    fun setUp() {
        repository = DefaultActiveSessionRepository()
        observeUseCase = ObserveActiveCalibrationUseCase(repository)
        updateUseCase = UpdateActiveCalibrationUseCase(repository)
        resetUseCase = ResetActiveCalibrationUseCase(repository)
    }

    @Test
    fun `initial active calibration has null reference points and default firearm preset`() {
        val initial = repository.activeCalibration.value
        assertNull(initial.referenceP1)
        assertNull(initial.referenceP2)
        assertEquals(GunTypePreset.AR15, initial.gunType)
        assertEquals(CaliberPreset.CAL_223_REM, initial.caliber)
        assertEquals(100f, initial.distanceValue, 0.01f)
        assertEquals(100f, initial.zeroDistanceValue, 0.01f)
        assertEquals(DistanceUnit.YARDS, initial.distanceUnit)
        assertEquals(MeasurementUnit.INCHES, initial.unit)
    }

    @Test
    fun `updateCalibration with direct instance updates StateFlow emission`() = runTest {
        val customCalibration = TargetCalibration(
            referenceP1 = PointF(10f, 20f),
            referenceP2 = PointF(50f, 20f),
            referenceLength = 2.54f,
            unit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            distanceValue = 200f,
            zeroDistanceValue = 50f,
            gunType = GunTypePreset.AR10,
            riserHeightInches = 0.5f,
            caliber = CaliberPreset.CAL_308_WIN,
            turretIncrement = TurretIncrement.MOA_QUARTER
        )

        repository.activeCalibration.test {
            assertEquals(GunTypePreset.AR15, awaitItem().gunType)

            updateUseCase(customCalibration)
            val updated = awaitItem()
            assertEquals(GunTypePreset.AR10, updated.gunType)
            assertEquals(CaliberPreset.CAL_308_WIN, updated.caliber)
            assertEquals(0.5f, updated.riserHeightInches, 0.01f)
            assertEquals(200f, updated.distanceValue, 0.01f)
            assertEquals(50f, updated.zeroDistanceValue, 0.01f)
            assertEquals(DistanceUnit.METERS, updated.distanceUnit)
            assertEquals(MeasurementUnit.CENTIMETERS, updated.unit)
            assertEquals(PointF(10f, 20f), updated.referenceP1)
            assertEquals(PointF(50f, 20f), updated.referenceP2)
        }
    }

    @Test
    fun `updateCalibration with transform function performs atomic mutation`() = runTest {
        repository.activeCalibration.test {
            awaitItem() // initial

            updateUseCase { current ->
                current.copy(
                    gunType = GunTypePreset.AK47,
                    caliber = CaliberPreset.CAL_762_39,
                    zeroDistanceValue = 150f
                )
            }

            val updated = awaitItem()
            assertEquals(GunTypePreset.AK47, updated.gunType)
            assertEquals(CaliberPreset.CAL_762_39, updated.caliber)
            assertEquals(150f, updated.zeroDistanceValue, 0.01f)
        }
    }

    @Test
    fun `resetCalibration resets active state back to default parameters`() = runTest {
        val customCalibration = TargetCalibration(
            referenceP1 = PointF(10f, 20f),
            referenceP2 = PointF(50f, 20f),
            gunType = GunTypePreset.BOLT_ACTION
        )
        updateUseCase(customCalibration)
        assertEquals(GunTypePreset.BOLT_ACTION, repository.activeCalibration.value.gunType)

        resetUseCase()

        val resetState = repository.activeCalibration.value
        assertNull(resetState.referenceP1)
        assertNull(resetState.referenceP2)
        assertEquals(GunTypePreset.AR15, resetState.gunType)
    }
}
