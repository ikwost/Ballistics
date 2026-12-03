package com.eli.ballisticspec.domain.favorites

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MvTempNode
import com.eli.ballisticspec.core.model.StabilityClassification
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.util.StabilityCalculator
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlin.math.roundToInt

data class StabilityReadout(
    val factor: Float?,
    val classification: StabilityClassification?
)

data class ProfileVelocityToggleResult(
    val isVelocityMps: Boolean,
    val velocityValue: String,
    val conversionFailed: Boolean
)

data class ProfilePresetDefaults(
    val selectedCaliber: CaliberPreset,
    val selectedTurret: TurretIncrement?,
    val selectedAmmoPreset: AmmoTrajectoryPreset?,
    val velocityValue: String,
    val ballisticCoefficient: String,
    val bulletGrain: String,
    val barrelTwistInches: String,
    val bulletLengthInches: String,
    val stability: StabilityReadout
)

/**
 * Pure, stateless profile-form calculators, preset mappers, Miller stability evaluation,
 * and unit-toggle guards shared across Android form handlers and iOS TCA `@Reducer` features.
 */
object ProfileFormCalculator {
    const val DEFAULT_VELOCITY_FPS = 2800f
    const val DEFAULT_MV_NODE_TEMP_CELSIUS = 15f
    const val MV_NODE_TEMP_STEP_CELSIUS = 10f

    fun calculateStability(
        bulletGrain: String,
        caliberPreset: CaliberPreset,
        bulletLengthInches: String,
        barrelTwistInches: String,
        velocityValue: String,
        isVelocityMps: Boolean
    ): StabilityReadout {
        val grain = bulletGrain.toFloatOrNull() ?: return StabilityReadout(null, null)
        val length = bulletLengthInches.toFloatOrNull() ?: return StabilityReadout(null, null)
        val twist = barrelTwistInches.toFloatOrNull() ?: return StabilityReadout(null, null)
        val velocityFps = if (isVelocityMps) {
            velocityValue.toFloatOrNull()?.let { UnitConverterUtil.mpsToFps(it) } ?: DEFAULT_VELOCITY_FPS
        } else {
            velocityValue.toFloatOrNull() ?: DEFAULT_VELOCITY_FPS
        }
        val sg = StabilityCalculator.calculateStabilityFactor(
            bulletWeightGrains = grain,
            bulletDiameterInches = caliberPreset.diameterInches,
            bulletLengthInches = length,
            barrelTwistInches = twist,
            muzzleVelocityFps = velocityFps
        )
        return StabilityReadout(
            factor = sg,
            classification = StabilityCalculator.classify(sg)
        )
    }

    /** Node storage is Celsius/FPS even when the form velocity uses m/s. */
    fun defaultMvTemperatureNode(
        rawVelocity: String,
        isMps: Boolean,
        nodes: List<MvTempNode>
    ): MvTempNode {
        val fps = rawVelocity.toFloatOrNull()
            ?.let { if (isMps) UnitConverterUtil.mpsToFps(it) else it }
            ?: DEFAULT_VELOCITY_FPS
        val celsius = if (nodes.isEmpty()) {
            DEFAULT_MV_NODE_TEMP_CELSIUS
        } else {
            nodes.last().temperatureCelsius + MV_NODE_TEMP_STEP_CELSIUS
        }
        return MvTempNode(celsius, fps)
    }

    fun normalizeDefaultHundredDistanceText(value: String): String {
        val parsed = value.toFloatOrNull() ?: return value
        return if (UnitConverterUtil.isDefaultHundredDistance(parsed)) "100" else value
    }

    fun convertVelocityUnit(
        rawVelocity: String,
        currentIsMps: Boolean,
        targetIsMps: Boolean
    ): ProfileVelocityToggleResult {
        if (currentIsMps == targetIsMps) {
            return ProfileVelocityToggleResult(
                isVelocityMps = currentIsMps,
                velocityValue = rawVelocity,
                conversionFailed = false
            )
        }
        val converted = if (targetIsMps) {
            UnitConverterUtil.fpsToMpsString(rawVelocity)
        } else {
            UnitConverterUtil.mpsToFpsString(rawVelocity)
        }
        val conversionFailed = converted.isEmpty() && rawVelocity.toFloatOrNull() != null
        if (conversionFailed) {
            return ProfileVelocityToggleResult(
                isVelocityMps = currentIsMps,
                velocityValue = rawVelocity,
                conversionFailed = true
            )
        }
        return ProfileVelocityToggleResult(
            isVelocityMps = targetIsMps,
            velocityValue = converted,
            conversionFailed = false
        )
    }

    fun defaultsForGunType(
        preset: GunTypePreset,
        isVelocityMps: Boolean,
        currentVelocity: String,
        currentBc: String,
        currentGrain: String
    ): ProfilePresetDefaults = defaultsForCaliber(
        caliber = preset.defaultCaliber,
        isVelocityMps = isVelocityMps,
        currentVelocity = currentVelocity,
        currentBc = currentBc,
        currentGrain = currentGrain,
        selectedTurret = preset.defaultTurret
    )

    fun defaultsForCaliber(
        caliber: CaliberPreset,
        isVelocityMps: Boolean,
        currentVelocity: String,
        currentBc: String,
        currentGrain: String
    ): ProfilePresetDefaults = defaultsForCaliber(
        caliber = caliber,
        isVelocityMps = isVelocityMps,
        currentVelocity = currentVelocity,
        currentBc = currentBc,
        currentGrain = currentGrain,
        selectedTurret = null
    )

    private fun defaultsForCaliber(
        caliber: CaliberPreset,
        isVelocityMps: Boolean,
        currentVelocity: String,
        currentBc: String,
        currentGrain: String,
        selectedTurret: TurretIncrement?
    ): ProfilePresetDefaults {
        val matchingAmmo = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == caliber }
        val newVelocity = matchingAmmo?.let {
            if (isVelocityMps) it.defaultMuzzleVelocityMps.roundToInt().toString()
            else it.defaultMuzzleVelocityFps.roundToInt().toString()
        } ?: currentVelocity
        val newBc = matchingAmmo?.defaultBCG1?.toString() ?: currentBc
        val newGrain = matchingAmmo?.defaultGrain?.toString() ?: currentGrain
        val newTwist = caliber.defaultTwistInches.toString()
        val newLength = caliber.defaultBulletLengthInches.toString()
        val stability = calculateStability(
            bulletGrain = newGrain,
            caliberPreset = caliber,
            bulletLengthInches = newLength,
            barrelTwistInches = newTwist,
            velocityValue = newVelocity,
            isVelocityMps = isVelocityMps
        )
        return ProfilePresetDefaults(
            selectedCaliber = caliber,
            selectedTurret = selectedTurret,
            selectedAmmoPreset = matchingAmmo,
            velocityValue = newVelocity,
            ballisticCoefficient = newBc,
            bulletGrain = newGrain,
            barrelTwistInches = newTwist,
            bulletLengthInches = newLength,
            stability = stability
        )
    }

    fun defaultsForAmmoPreset(
        preset: AmmoTrajectoryPreset,
        isVelocityMps: Boolean
    ): ProfilePresetDefaults {
        val newVelocity = if (isVelocityMps) {
            preset.defaultMuzzleVelocityMps.roundToInt().toString()
        } else {
            preset.defaultMuzzleVelocityFps.roundToInt().toString()
        }
        val newGrain = preset.defaultGrain.toString()
        val newBc = preset.defaultBCG1.toString()
        val newTwist = preset.defaultCaliber.defaultTwistInches.toString()
        val newLength = preset.defaultCaliber.defaultBulletLengthInches.toString()
        val stability = calculateStability(
            bulletGrain = newGrain,
            caliberPreset = preset.defaultCaliber,
            bulletLengthInches = newLength,
            barrelTwistInches = newTwist,
            velocityValue = newVelocity,
            isVelocityMps = isVelocityMps
        )
        return ProfilePresetDefaults(
            selectedCaliber = preset.defaultCaliber,
            selectedTurret = null,
            selectedAmmoPreset = preset,
            velocityValue = newVelocity,
            ballisticCoefficient = newBc,
            bulletGrain = newGrain,
            barrelTwistInches = newTwist,
            bulletLengthInches = newLength,
            stability = stability
        )
    }
}
