package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.StabilityClassification
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileDraftStabilityCoherenceTest : ProfilePublicationFixture() {
    // Frozen independent finite fixture and algebraic ratios; no production calculator oracle.
    private val baseSg = 2.5958573528
    private val tolerance = .00001
    private fun expected(twist: Double, length: Double): Double {
        val oldL = 1.2 / .308
        val newL = length / .308
        return baseSg * (10.0 / twist) * (10.0 / twist) *
            (oldL * (1 + oldL * oldL)) / (newL * (1 + newL * newL))
    }
    private fun restore(twist: String? = null, length: String? = null) {
        load()
        twist?.let { action(AddEditProfileUiAction.BarrelTwistChanged(it)) }
        length?.let { action(AddEditProfileUiAction.BulletLengthChanged(it)) }
        assertNotNull(draft())
        vm = AddEditProfileViewModel(cases, handle)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
    }
    private fun assertCoherent(twist: Double, length: Double) {
        assertEquals(twist, vm.uiState.value.barrelTwistInches.toDouble(), 0.0)
        assertEquals(length, vm.uiState.value.bulletLengthInches.toDouble(), 0.0)
        assertEquals(expected(twist, length), requireNotNull(vm.uiState.value.stabilityFactor).toDouble(), tolerance)
    }
    @Test fun restoredTwistUsesDisplayedTwentyInsteadOfStoredTen() {
        restore(twist = "20")
        assertEquals(.6489643382, requireNotNull(vm.uiState.value.stabilityFactor).toDouble(), tolerance)
        assertEquals(StabilityClassification.UNSTABLE, vm.uiState.value.stabilityClassification)
        assertCoherent(20.0, 1.2)
    }
    @Test fun restoredLengthUsesDisplayedLengthDenominator() { restore(length = "1.5"); assertCoherent(10.0, 1.5) }
    @Test fun restoredCombinedGeometryUsesBothDisplayedOperands() { restore("20", "1.5"); assertCoherent(20.0, 1.5) }
    @Test fun subsequentEditAndRevertRecalculateAndRecoverStoredDirtyBaseline() {
        restore("20", "1.5")
        action(AddEditProfileUiAction.BarrelTwistChanged("20.01"))
        assertCoherent(20.01, 1.5)
        action(AddEditProfileUiAction.BarrelTwistChanged("10.0"))
        action(AddEditProfileUiAction.BulletLengthChanged("1.2"))
        assertCoherent(10.0, 1.2)
        assertEquals(StabilityClassification.OPTIMAL, vm.uiState.value.stabilityClassification)
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
    }
    @Test fun unchangedExistingProfileIsCoherentControl() {
        load(); assertCoherent(10.0, 1.2)
        assertEquals(StabilityClassification.OPTIMAL, vm.uiState.value.stabilityClassification)
        assertFalse(vm.uiState.value.isModified)
    }
    @Test fun savedGeometryMatchesRestoredDisplayedGeometry() {
        restore("20", "1.5")
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty())
        repository.writes.forEach { assertEquals(20f, it.barrelTwistInches, 0f); assertEquals(1.5f, it.bulletLengthInches, 0f) }
        assertTrue(vm.uiState.value.saveSuccess)
    }
    @Test fun newProfileDraftIsCoherentControl() {
        action(AddEditProfileUiAction.InitWithProfile(null)); drain()
        action(AddEditProfileUiAction.CaliberSelected(CaliberPreset.CAL_308_WIN))
        action(AddEditProfileUiAction.GrainChanged("168"))
        action(AddEditProfileUiAction.VelocityChanged("2800"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        action(AddEditProfileUiAction.BulletLengthChanged("1.2"))
        vm = AddEditProfileViewModel(cases, handle)
        action(AddEditProfileUiAction.InitWithProfile(null)); drain()
        assertCoherent(20.0, 1.2)
        assertTrue(vm.uiState.value.isModified)
    }
}
