package com.eli.ballisticspec.ui.favorites.util

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileFormSnapshotMapperTest {

    private val defaultState = AddEditProfileUiState(
        profileTitle = "Test Profile",
        selectedGunType = GunTypePreset.BOLT_ACTION,
        selectedCaliber = CaliberPreset.CAL_22LR,
        selectedTurret = TurretIncrement.MIL_TENTH,
        selectedRiser = com.eli.ballisticspec.core.model.RiserPreset.PRESETS.first(),
        selectedAmmoPreset = null,
        bulletGrain = "40",
        ballisticCoefficient = "0.12",
        velocityValue = "1050",
        isVelocityMps = false,
        isMetric = false,
        distanceValue = "50",
        selectedDistanceUnit = DistanceUnit.YARDS,
        zeroDistanceValue = "50",
        selectedUnit = MeasurementUnit.INCHES,
        notes = "Test Note",
        selectedImageUri = null
    )

    @Test
    fun `fromState maps values correctly`() {
        val snapshot = ProfileFormSnapshotMapper.fromState(defaultState)
        assertEquals("Test Profile", snapshot.title)
        assertEquals(GunTypePreset.BOLT_ACTION, snapshot.gunType)
        assertEquals("40", snapshot.grain)
        assertEquals(MeasurementUnit.INCHES, snapshot.unit)
        assertEquals("Test Note", snapshot.notes)
    }

    @Test
    fun `isModified returns true when initial is null and fields are not blank`() {
        assertTrue(ProfileFormSnapshotMapper.isModified(null, defaultState))
    }

    @Test
    fun `isModified returns false when states are identical`() {
        val snapshot = ProfileFormSnapshotMapper.fromState(defaultState)
        assertFalse(ProfileFormSnapshotMapper.isModified(snapshot, defaultState))
    }

    @Test
    fun `isModified returns true when states differ`() {
        val snapshot = ProfileFormSnapshotMapper.fromState(defaultState)
        val modifiedState = defaultState.copy(profileTitle = "Modified Profile")
        assertTrue(ProfileFormSnapshotMapper.isModified(snapshot, modifiedState))
    }
}

