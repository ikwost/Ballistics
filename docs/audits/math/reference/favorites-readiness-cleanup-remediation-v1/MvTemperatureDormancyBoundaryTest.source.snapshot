package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.*
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Existing profile-to-solver behavior is deliberately preserved; this is not thermal validation. */
class MvTemperatureDormancyBoundaryTest {
    @Test fun enabledAndDisabledStoredNodesDoNotAlterLiveProfileSolution() = runTest {
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        val profile = ShootingProfile(id="temperature-contract",title="Temperature contract",distanceYards=100f,
            caliberName="CAL_308_WIN",unitSymbol="INCHES",turretIncrementName="MIL_TENTH",
            rifleName="Reference",bulletGrain="175",velocityFps="2600",gunTypeName="BOLT_ACTION",
            dragModelName="G7",ballisticCoefficient=.243f,barrelTwistInches=10f,bulletLengthInches=1.25f,
            timestampEpochMillis=0L,powderTempSensitivityFpsPerF=.75f)
        val zero = ZeroConditions(zeroDistanceMeters=100f,temperatureCelsius=15f,stationPressureHpa=1013.25f)
        val atmosphere = AtmosphericConditions.standardSeaLevel().copy(temperatureCelsius=25f)
        val target = SniperTargetInput(distanceMeters=500f,lookAngleDegrees=0f,cantAngleDegrees=0f,
            targetSpeedMps=0f,targetHeadingDegrees=90f,azimuthHeadingDegrees=0f,latitudeDegrees=0f)
        val wind = WindBracket(speedAverageMps=5f,speedGustMps=6f,directionClockHour=3f)
        val expected = useCase(profile,zero,atmosphere,target,wind)
        val raw = listOf(MvTempNode(35f,3100f),MvTempNode(-10f,2400f))
        for(enabled in listOf(false,true)) for(table in listOf(emptyList(),raw)) {
            val variant = profile.copy(mvTempTable=table,isMvTempTableEnabled=enabled)
            assertEquals(expected,useCase(variant,zero,atmosphere,target,wind))
            assertEquals(table,variant.mvTempTable)
            assertEquals(enabled,variant.isMvTempTableEnabled)
        }
    }
}
