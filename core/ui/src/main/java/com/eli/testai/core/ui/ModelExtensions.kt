package com.eli.testai.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.AngularCorrectionUnit
import com.eli.testai.domain.model.BallisticColumn
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.domain.model.TurretIncrement

val MeasurementUnit.label: String
    @Composable get() = stringResource(nameRes)

val TurretIncrement.displayName: String
    @Composable get() = stringResource(nameRes)

val GunTypePreset.displayName: String
    @Composable get() = stringResource(nameRes)

val DistanceUnit.displayName: String
    @Composable get() = stringResource(nameRes)

val TrajectoryUnitSystem.displayName: String
    @Composable get() = stringResource(nameRes)

val AngularCorrectionUnit.displayName: String
    @Composable get() = stringResource(nameRes)

val BallisticColumn.title: String
    @Composable get() = stringResource(titleRes)

val AmmoTrajectoryPreset.displayName: String
    @Composable get() = stringResource(nameRes)

val RiserPreset.label: String
    @Composable get() = stringResource(labelRes)
