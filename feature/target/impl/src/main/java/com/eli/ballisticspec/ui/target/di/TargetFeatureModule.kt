package com.eli.ballisticspec.ui.target.di

import com.eli.ballisticspec.ui.target.TargetAnalysisViewModel
import com.eli.ballisticspec.ui.target.TargetScannerManager
import com.eli.ballisticspec.ui.target.TargetUseCases
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val targetFeatureModule = module {
    factoryOf(::TargetScannerManager)

    single {
        TargetUseCases(
            calculateShotGroup = get(),
            rotateTargetImage = get(),
            observeActiveProfile = get(),
            getShootingProfiles = get(),
            selectActiveProfile = get(),
            saveTargetSession = get(),
            observeUserSettings = get(),
            updateUserSettings = get(),
            observeActiveCalibration = get(),
            updateActiveCalibration = get(),
            resetActiveCalibration = get(),
            changeTargetMeasurementUnit = get(),
            changeTargetDistanceUnit = get(),
            validateAnalysisModeTransition = get(),
            changeTargetTurretIncrement = get(),
            cropTargetDocument = get(),
            calculateRiserSightHeight = get(),
            changeTargetGunType = get(),
            addTargetImpact = get(),
            updateTargetImpact = get(),
            undoTargetImpact = get(),
            clearTargetImpacts = get(),
            setTargetAimPoint = get(),
            addTargetGroup = get(),
            importTargetImage = get(),
            placeCalibrationPoint = get()
        )
    }

    viewModel {
        TargetAnalysisViewModel(
            useCases = get(),
            scannerManager = get(),
            savedStateHandle = get(),
            defaultDispatcher = get(named("DefaultDispatcher"))
        )
    }
}
