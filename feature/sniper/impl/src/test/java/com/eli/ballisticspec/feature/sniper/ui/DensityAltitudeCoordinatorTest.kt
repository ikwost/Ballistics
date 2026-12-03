package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.sniper.DensityAltitudeResolution
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.Assert.*

class DensityAltitudeCoordinatorTest {
    private fun initial(humidity: Float = 50f) = SniperUiState(
        atmosphere = SniperBallisticsSolver.computeAtmosphere(1013.25f,20f,humidity),
        showDensityAltitudeDialog = true, humidityProvenance = DataProvenance.INTERNET_WEATHER)
    @Test fun literalW10W16PressureFixturesRetainHumidityAndProvenance() {
        for ((da,t,rh,p) in listOf(
            listOf(0f,30f,0f,1066.015f), listOf(0f,30f,50f,1074.0332f),
            listOf(0f,30f,100f,1082.0514f), listOf(1000f,30f,50f,975.386f),
            listOf(6096f,30f,50f,575.9962f), listOf(-609.6f,-30f,0f,906.19916f))) {
            val state = MutableStateFlow(initial(rh))
            assertTrue(DensityAltitudeCoordinator(state).apply(da,t))
            val after = state.value
            assertEquals(p,after.atmosphere.stationPressureHpa,0.002f)
            assertEquals(da,after.atmosphere.densityAltitudeMeters,0.02f)
            assertEquals(rh,after.atmosphere.relativeHumidityPercent,0f)
            assertEquals(DataProvenance.INTERNET_WEATHER,after.humidityProvenance)
            assertEquals(DataProvenance.CALCULATED_TOOL,after.pressureProvenance)
            assertEquals(DataProvenance.CALCULATED_TOOL,after.temperatureProvenance)
            assertFalse(after.showDensityAltitudeDialog)
            assertNull(after.densityAltitudeRejection)
        }
    }
    @Test fun allPhysicalCornersAndFloatEndpointsRemainAcceptedAndOutwardValuesReject() {
        for(t in listOf(-50f,60f)) for(rh in listOf(0f,100f)) for(p in listOf(300f,1200f)) {
            val da = SniperBallisticsSolver.computeAtmosphere(p,t,rh).densityAltitudeMeters
            val state = MutableStateFlow(initial(rh)); val coordinator = DensityAltitudeCoordinator(state)
            assertTrue("endpoint $p/$t/$rh",coordinator.apply(da,t))
            assertEquals(p,state.value.atmosphere.stationPressureHpa,0.001f)
            assertEquals(da,state.value.atmosphere.densityAltitudeMeters,0.02f)
            state.value = state.value.copy(showDensityAltitudeDialog=true)
            val before = state.value
            val outside = da + if(p == 300f) 0.1f else -0.1f
            assertFalse(coordinator.apply(outside,t))
            assertEquals(before.copy(densityAltitudeRejection=DensityAltitudeRejection.UnsupportedCombination),state.value)
        }
    }
    @Test fun typedInvalidInputsPreserveStateAndRecover() {
        val state=MutableStateFlow(initial());val coordinator=DensityAltitudeCoordinator(state)
        for((da,t) in listOf(Float.NaN to 20f, Float.POSITIVE_INFINITY to 20f,
            Float.NEGATIVE_INFINITY to 20f,44330f to 20f,0f to Float.NaN,
            0f to Float.POSITIVE_INFINITY,0f to -50.001f,0f to 60.001f)) {
            val before=state.value
            assertFalse(coordinator.apply(da,t))
            assertEquals(before.copy(densityAltitudeRejection=DensityAltitudeRejection.InvalidInput),state.value)
        }
        for(rh in listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,-0.001f,100.001f)) {
            state.value=initial().let { it.copy(atmosphere=it.atmosphere.copy(relativeHumidityPercent=rh)) }; val before=state.value
            assertFalse(coordinator.apply(0f,30f))
            assertEquals(before.copy(densityAltitudeRejection=DensityAltitudeRejection.InvalidHumidity),state.value)
        }
        state.value=initial(100f)
        assertTrue(coordinator.apply(0f,30f))
        assertNull(state.value.densityAltitudeRejection)
    }
    @Test fun staleRejectionRetriesAndCommitsSuccessAgainstLatestHumidity() = contend(100f,0f,true)
    @Test fun staleSuccessRetriesAndCommitsRejectionAgainstLatestHumidity() = contend(0f,100f,false)
    private fun contend(firstRh:Float,nextRh:Float,success:Boolean) {
        val state=MutableStateFlow(initial(firstRh))
        val da=SniperBallisticsSolver.computeAtmosphere(1200f,30f,0f).densityAltitudeMeters
        var calls=0
        var concurrent:SniperUiState?=null
        val resolutions=mutableListOf<Boolean>()
        val coordinator=DensityAltitudeCoordinator(state) { d,t,h ->
            calls++
            val result=resolveDensityAltitude(d,t,h)
            resolutions.add(result is DensityAltitudeResolution.Success)
            if(calls==1) {
                state.value=state.value.copy(atmosphere=SniperBallisticsSolver.computeAtmosphere(987f,10f,nextRh),
                    dialedElevationMil=7f, humidityProvenance=DataProvenance.DEVICE_BLE)
                concurrent=state.value
            }
            result
        }
        assertEquals(success,coordinator.apply(da,30f))
        assertEquals(2,calls)
        assertEquals(listOf(!success,success),resolutions)
        val expected=if(success) concurrent!!.copy(
            atmosphere=(resolveDensityAltitude(da,30f,nextRh) as DensityAltitudeResolution.Success).atmosphere,
            pressureProvenance=DataProvenance.CALCULATED_TOOL,temperatureProvenance=DataProvenance.CALCULATED_TOOL,
            showDensityAltitudeDialog=false,densityAltitudeRejection=null)
        else concurrent!!.copy(densityAltitudeRejection=DensityAltitudeRejection.UnsupportedCombination)
        assertEquals(expected,state.value)
    }
}
