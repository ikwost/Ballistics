package com.eli.ballisticspec.ui.favorites.util

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState

/**
 * Immutable snapshot of form values used to detect unsaved modifications.
 */
data class ProfileFormSnapshot(
    val title: String,
    val gunType: GunTypePreset,
    val caliber: CaliberPreset,
    val turret: TurretIncrement,
    val riser: RiserPreset,
    val ammoPreset: AmmoTrajectoryPreset?,
    val grain: String,
    val bc: String,
    val velocity: String,
    val isMps: Boolean,
    val isMetric: Boolean,
    val distance: String,
    val distanceUnit: DistanceUnit,
    val zeroDistance: String,
    val unit: MeasurementUnit,
    val notes: String,
    val imageUri: String?
)

/**
 * Helper object for creating form snapshots and checking dirty state (isModified).
 */
object ProfileFormSnapshotMapper {

    fun fromState(state: AddEditProfileUiState): ProfileFormSnapshot {
        return ProfileFormSnapshot(
            title = state.profileTitle,
            gunType = state.selectedGunType,
            caliber = state.selectedCaliber,
            turret = state.selectedTurret,
            riser = state.selectedRiser,
            ammoPreset = state.selectedAmmoPreset,
            grain = state.bulletGrain,
            bc = state.ballisticCoefficient,
            velocity = state.velocityValue,
            isMps = state.isVelocityMps,
            isMetric = state.isMetric,
            distance = state.distanceValue,
            distanceUnit = state.selectedDistanceUnit,
            zeroDistance = state.zeroDistanceValue,
            unit = state.selectedUnit,
            notes = state.notes,
            imageUri = state.selectedImageUri
        )
    }

    fun isModified(initial: ProfileFormSnapshot?, current: AddEditProfileUiState): Boolean {
        if (initial == null) {
            return current.profileTitle.isNotBlank() ||
                    current.bulletGrain.isNotBlank() ||
                    current.notes.isNotBlank() ||
                    current.selectedImageUri != null ||
                    current.selectedAmmoPreset != null
        }
        val currentSnapshot = fromState(current)
        return initial != currentSnapshot
    }
}

