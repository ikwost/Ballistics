package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.ble.*
import com.eli.ballisticspec.domain.sensor.*
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Observable actual VM regression; frozen expectations are in sniper-range-wind-red-v1/oracle.md. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(Parameterized::class)
class SniperRangeCardBoundaryTest(private val caseName: String, private val ingress: String, private val value: Float, private val accepted: Boolean) {
    private val dispatcher = StandardTestDispatcher()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private val sensors = MutableStateFlow(DeviceSensorSnapshot())
    private val peripheral = MutableStateFlow<BlePeripheralData?>(null)
    private lateinit var vm: SniperViewModel
    private val answer: SniperFiringSolution = mockk(relaxed = true)
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        val observe: ObserveActiveProfileUseCase = mockk()
        val sensor: DeviceSensorRepository = mockk()
        val ble: BlePeripheralRepository = mockk()
        every { observe() } returns flowOf(ShootingProfile(
            id="range-oracle-profile", title="Fixed software profile", distanceYards=100f,
            caliberName="308_WIN", unitSymbol="INCHES", turretIncrementName="MIL_TENTH",
            rifleName="Fixture", bulletGrain="175", velocityFps="2600", dragModelName="G7",
            ballisticCoefficient=.243f, zeroDistanceYards=100f, defaultReticleId="mil_dot"))
        every { sensor.observeSensors() } returns sensors
        every { ble.liveData } returns peripheral
        coEvery { calculate.invoke(profile=any(), zeroConditions=any(), currentAtmosphere=any(), targetInput=any(), windBracket=any()) } returns answer
        vm = SniperViewModel(observe, calculate, GetReticleDefinitionsUseCase(), sensor, mockk(relaxed=true), dispatcher, blePeripheralRepository=ble)
        vm.onAction(SniperUiAction.StartSensorStreaming)
    }
    @After fun teardown() { Dispatchers.resetMain() }
    private fun entry(id: String, d: Float=400f, angle: Float=0f, heading: Float=0f) = TargetEntry(id,"card",id,d,angle,heading,windSpeedMps=7f)
    // Test-only legacy state injection exercises actual consumption of previously stored invalid values.
    // No validator/solver arithmetic is duplicated or extracted into a test seam.
    private fun legacy(state: SniperUiState) {
        val field = SniperViewModel::class.java.getDeclaredField("_uiState").apply { isAccessible=true }
        @Suppress("UNCHECKED_CAST")
        (field.get(vm) as MutableStateFlow<SniperUiState>).value=state
    }
    private fun solverCalls(count: Int) = coVerify(exactly=count) {
        calculate.invoke(profile=any(), zeroConditions=any(), currentAtmosphere=any(), targetInput=any(), windBracket=any())
    }
    @Test fun actualBoundary() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateWindSpeed(4.5f,6.3f))
        vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(entry("first"),entry("second",600f))))
        advanceUntilIdle()
        if (ingress=="stepCurrent") legacy(vm.uiState.value.copy(targetInput=vm.uiState.value.targetInput.copy(distanceMeters=value)))
        if (ingress=="stepOverflowCurrent") legacy(vm.uiState.value.copy(targetInput=vm.uiState.value.targetInput.copy(distanceMeters=value)))
        if (ingress.startsWith("selectStage")) legacy(vm.uiState.value.copy(stageTargets=vm.uiState.value.stageTargets+StageTarget("legacy","Legacy",
            if(ingress=="selectStage") value else 400f,
            lookAngleDegrees=if(ingress=="selectStageIncline") value else 0f,
            azimuthHeadingDegrees=if(ingress=="selectStageAzimuth") value else 0f)))
        val before=vm.uiState.value
        clearMocks(calculate, answers=false)
        when(ingress) {
            "add" -> vm.onAction(SniperUiAction.AddRangeCardTarget("New",value))
            "distance" -> vm.onAction(SniperUiAction.UpdateDistance(value))
            "direct" -> { legacy(before.copy(activeTargetId=null)); vm.onAction(SniperUiAction.UpdateDistance(value)) }
            "match" -> vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(entry("valid"),entry("invalid",value),entry("tail",600f))))
            "ble" -> peripheral.value=BlePeripheralData("fixture",targetRangeMeters=value,timestampMillis=1L)
            "bleDirect" -> { legacy(before.copy(rangeCardTargets=emptyList(),activeTargetId=null)); peripheral.value=BlePeripheralData("fixture",targetRangeMeters=value,timestampMillis=1L) }
            "addStage" -> vm.onAction(SniperUiAction.AddStageTarget(StageTarget("new-stage","New",value)))
            "selectStage", "selectStageIncline", "selectStageAzimuth" -> vm.onAction(SniperUiAction.SelectStageTarget("legacy"))
            "step" -> vm.onAction(SniperUiAction.AdjustDistanceStep(value))
            "stepCurrent" -> vm.onAction(SniperUiAction.AdjustDistanceStep(10f))
            "stepOverflowCurrent" -> vm.onAction(SniperUiAction.AdjustDistanceStep(value))
            "addIncline" -> vm.onAction(SniperUiAction.AddRangeCardTarget("New",400f,value))
            "incline" -> vm.onAction(SniperUiAction.UpdateLookAngle(value))
            "azimuth" -> vm.onAction(SniperUiAction.UpdateAzimuthHeading(value))
            "matchIncline" -> vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(entry("good"),entry("bad",angle=value))))
            "matchAzimuth" -> vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(entry("good"),entry("bad",heading=value))))
            "addStageIncline" -> vm.onAction(SniperUiAction.AddStageTarget(StageTarget("new-stage","New",400f,lookAngleDegrees=value)))
            "addStageAzimuth" -> vm.onAction(SniperUiAction.AddStageTarget(StageTarget("new-stage","New",400f,azimuthHeadingDegrees=value)))
            "sensorIncline" -> sensors.value=DeviceSensorSnapshot(pitchInclineDegrees=value,rollCantDegrees=2f)
            "sensorAzimuth" -> sensors.value=DeviceSensorSnapshot(azimuthHeadingDegrees=value,rollCantDegrees=2f)
            "emptyMatch" -> vm.onAction(SniperUiAction.LoadMatchStageTargets(emptyList()))
            "orderedMatch" -> vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(entry("z",600f),entry("a",400f))))
            "cardCount" -> repeat(11) { vm.onAction(SniperUiAction.AddRangeCardTarget("Extra $it",400f)) }
            "wind" -> vm.onAction(SniperUiAction.UpdateWindSpeed(value,when(caseName){"stored7Low"->.7f;"storedZeroGust"->0f;"storedZeroAvg"->2f;else->0f}))
            else -> error(ingress)
        }
        runCurrent()
        val immediate=vm.uiState.value
        if (!accepted) {
            val expected=when(ingress){"direct"->before.copy(activeTargetId=null);"bleDirect"->before.copy(rangeCardTargets=emptyList(),activeTargetId=null);else->before}
            assertEquals("WHOLE state preserved for $caseName",expected,immediate)
            advanceTimeBy(31); runCurrent(); solverCalls(0)
            assertEquals("state still preserved after virtual debounce",expected,vm.uiState.value)
        } else {
            when(ingress) {
                "add" -> assertEquals(value,immediate.rangeCardTargets.last().distanceMeters,0f)
                "distance","direct" -> assertEquals(value,immediate.targetInput.distanceMeters,0f)
                "match" -> { assertEquals(listOf("valid","invalid","tail"),immediate.rangeCardTargets.map{it.id}); assertEquals(value,immediate.rangeCardTargets[1].distanceMeters,0f); assertEquals("valid",immediate.activeTargetId) }
                "ble" -> { assertEquals(value,immediate.rangeCardTargets[0].distanceMeters,0f); assertEquals("second",immediate.activeTargetId); assertEquals(600f,immediate.targetInput.distanceMeters,0f) }
                "bleDirect" -> assertEquals(value,immediate.targetInput.distanceMeters,0f)
                "addStage" -> assertEquals(value,immediate.stageTargets.last().distanceMeters,0f)
                "selectStage" -> { assertEquals(value,immediate.targetInput.distanceMeters,0f); assertEquals("legacy",immediate.activeStageTargetId) }
                "step" -> assertEquals(when(caseName){"stepPositiveOverflow"->3000f;"stepNegativeOverflow"->10f;"stepZero"->400f;else->410f},immediate.targetInput.distanceMeters,0f)
                "stepOverflowCurrent" -> assertEquals(if(caseName=="finiteAdditionPositiveOverflow") 3000f else 10f,immediate.targetInput.distanceMeters,0f)
                "addIncline" -> assertEquals(value,immediate.rangeCardTargets.last().lookAngleDegrees,0f)
                "incline","selectStageIncline" -> assertEquals(value,immediate.targetInput.lookAngleDegrees,0f)
                "azimuth","selectStageAzimuth" -> assertEquals(value,immediate.targetInput.azimuthHeadingDegrees,0f)
                "matchIncline" -> assertEquals(value,immediate.rangeCardTargets[1].lookAngleDegrees,0f)
                "matchAzimuth" -> assertEquals(value,immediate.rangeCardTargets[1].azimuthDegrees,0f)
                "addStageIncline" -> assertEquals(value,immediate.stageTargets.last().lookAngleDegrees,0f)
                "addStageAzimuth" -> assertEquals(value,immediate.stageTargets.last().azimuthHeadingDegrees,0f)
                "emptyMatch" -> { assertTrue(immediate.rangeCardTargets.isEmpty()); assertNull(immediate.activeTargetId); assertEquals(before.targetInput,immediate.targetInput) }
                "orderedMatch" -> { assertEquals(listOf("z","a"),immediate.rangeCardTargets.map{it.id}); assertEquals("z",immediate.activeTargetId); assertEquals(600f,immediate.targetInput.distanceMeters,0f) }
                "cardCount" -> assertEquals(13,immediate.rangeCardTargets.size)
                "wind" -> { assertEquals(value,immediate.windBracket.speedAverageMps,0f); assertEquals(when(caseName){"stored7Low"->.7f;"storedZeroGust"->0f;"storedZeroAvg"->2f;else->0f},immediate.windBracket.speedGustMps,0f) }
            }
            advanceTimeBy(31); runCurrent()
            if(ingress.startsWith("addStage")) solverCalls(0) else coVerify(atLeast=1) { calculate.invoke(profile=any(),zeroConditions=any(),currentAtmosphere=any(),targetInput=any(),windBracket=any()) }
        }
    }
    companion object {
        @JvmStatic @Parameterized.Parameters(name="{0}") fun cases(): List<Array<Any>> = buildList {
            fun row(name:String, kind:String, v:Float, ok:Boolean) { add(arrayOf(name,kind,v,ok)) }
            val invalid=listOf("NaN" to Float.NaN,"positiveInfinity" to Float.POSITIVE_INFINITY,"negativeInfinity" to Float.NEGATIVE_INFINITY,"positiveZero" to 0f,"negativeZero" to -0f,"negative" to -1f)
            for(kind in listOf("add","distance","direct","match","ble","bleDirect","addStage","selectStage")) {
                invalid.forEach{(n,v)->row("${kind}_$n",kind,v,false)}
                listOf(.5f,1f,400f,600f,100000f,Float.fromBits(1)).forEachIndexed{i,v->row("${kind}_positive$i",kind,v,true)}
            }
            for(kind in listOf("step","stepCurrent","addIncline","incline","azimuth","matchIncline","matchAzimuth","addStageIncline","addStageAzimuth","selectStageIncline","selectStageAzimuth","sensorIncline","sensorAzimuth")) {
                invalid.take(3).forEach{(n,v)->row("${kind}_$n",kind,v,false)}
                if(kind !in listOf("step","stepCurrent","sensorIncline","sensorAzimuth")) row("${kind}_finiteUncapped",kind,-720f,true)
            }
            row("stepPositiveOverflow","step",Float.MAX_VALUE,true); row("stepNegativeOverflow","step",-Float.MAX_VALUE,true)
            row("stepZero","step",0f,true); row("stepOrdinary","step",10f,true)
            row("finiteAdditionPositiveOverflow","stepOverflowCurrent",Float.MAX_VALUE,true)
            row("finiteAdditionNegativeOverflow","stepOverflowCurrent",-Float.MAX_VALUE,true)
            row("emptyMatch","emptyMatch",0f,true); row("orderedMatch","orderedMatch",0f,true); row("noVmCardCountCap","cardCount",0f,true)
            row("stored7Low","wind",7f,true); row("storedZeroGust","wind",7f,true); row("storedZeroAvg","wind",0f,true); row("storedCalm","wind",0f,true)
        }
    }
}
