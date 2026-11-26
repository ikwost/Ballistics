package com.eli.ballisticspec.shottimer.service

import android.app.NotificationManager
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.audio.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerServiceInputBoundaryTest {
    private val scheduler = TestCoroutineScheduler()
    private lateinit var controller: ServiceController<ShotTimerService>
    private lateinit var service: ShotTimerService
    private lateinit var capture: AudioCaptureManager
    private lateinit var buzzer: BuzzerPlayer
    private lateinit var detector: ShotDetector
    private val repository = mockk<ShotTimerRepository>(relaxed = true)
    @Before fun setup() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        stopKoin()
        startKoin { modules(module {
            single<ShotTimerRepository> { repository }
            single { CalculateShotSplitsUseCase() }
        }) }
        capture = mockk(relaxed = true); buzzer = mockk(relaxed = true)
        every { capture.startCapture(any()) } returns true
        controller = Robolectric.buildService(ShotTimerService::class.java)
        service = controller.get()
        write("audioCaptureManager\$delegate", lazy { capture })
        write("buzzerPlayer\$delegate", lazy { buzzer })
        detector = read("shotDetector") as ShotDetector
        controller.create()
    }
    @After fun cleanup() {
        service.stopTimerStage(); scheduler.runCurrent(); controller.destroy(); scheduler.runCurrent()
        assertFalse((read("stageJob") as? Job)?.isActive == true)
        assertNull(read("wakeLock"))
        Dispatchers.resetMain(); stopKoin()
    }
    // SystemClock is advanced explicitly. Coroutine virtual time alone is not elapsed realtime.
    private fun tick(ms: Long) {
        ShadowSystemClock.advanceBy(Duration.ofMillis(ms))
        scheduler.advanceTimeBy(ms); scheduler.runCurrent()
    }
    private fun begin(par: Long? = 3000L, sensitivity: Float = .42f, lockout: Int = 123) {
        service.startTimerStage(0L, sensitivity, lockout, par)
        scheduler.runCurrent(); tick(detector.recommendedStartBlankingMs())
        assertTrue(service.timerState.value is TimerState.Recording)
        assertTrue((read("stageJob") as Job).isActive)
        assertTrue((read("wakeLock") as PowerManager.WakeLock).isHeld)
    }
    private fun emit(relativeMs: Long) {
        @Suppress("UNCHECKED_CAST")
        val events = ShotDetector::class.java.getDeclaredField("_shotEvents").apply { isAccessible = true }.get(detector)
            as MutableSharedFlow<ShotDetectionEvent>
        assertTrue(events.tryEmit(ShotDetectionEvent((read("startBeepNanoTime") as Long) + relativeMs * 1_000_000L, .9f)))
        scheduler.runCurrent()
    }
    private fun reject(route: Int, sensitivity: Float = .8f, lockout: Int = 100, par: Long? = 2500L) {
        begin(); emit(500L)
        val names = listOf("stageJob", "shotsList", "cachedSplitsSnapshot", "startBeepNanoTime", "currentSessionId",
            "currentParTimeMs", "currentTargetShots", "currentDrillPreset", "wakeLock")
        val before = names.associateWith { read(it) }
        val state = service.timerState.value
        val notificationManager = service.getSystemService(NotificationManager::class.java)
        val notification = shadowOf(notificationManager).getNotification(ShotTimerService.NOTIFICATION_ID)
        assertNotNull(notification)
        val binder = service.onBind(null) as ShotTimerService.LocalBinder
        when(route) {
            0 -> service.startTimerStage(0, sensitivity, lockout, par, RangeEnvironment.INDOOR_REVERB, TimerOperatingMode.DRY_FIRE, 7, DrillPreset.CUSTOM)
            1 -> binder.startTimerStage(0, sensitivity, lockout, par, RangeEnvironment.INDOOR_REVERB, TimerOperatingMode.DRY_FIRE, 7, DrillPreset.CUSTOM)
            2 -> service.onStartCommand(Intent(service, ShotTimerService::class.java).apply {
                action = ShotTimerService.ACTION_START_STAGE
                putExtra(ShotTimerService.EXTRA_SENSITIVITY, sensitivity)
                putExtra(ShotTimerService.EXTRA_LOCKOUT_MS, lockout)
                putExtra(ShotTimerService.EXTRA_PAR_TIME_MS, par!!)
                putExtra(ShotTimerService.EXTRA_RANGE_ENV, RangeEnvironment.INDOOR_REVERB.name)
                putExtra(ShotTimerService.EXTRA_OPERATING_MODE, TimerOperatingMode.DRY_FIRE.name)
                putExtra(ShotTimerService.EXTRA_TARGET_SHOTS, 7)
                putExtra(ShotTimerService.EXTRA_DRILL_PRESET, DrillPreset.CUSTOM.name)
            }, 0, 2)
        }
        assertSame(before["stageJob"], read("stageJob"))
        assertTrue((read("stageJob") as Job).isActive)
        for (name in names) assertEquals(name, before[name], read(name))
        assertSame(state, service.timerState.value)
        assertEquals(1, (service.timerState.value as TimerState.Recording).shotCount)
        assertEquals(.42f, detector.sensitivityThreshold, 0f); assertEquals(123, detector.echoLockoutMs)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, detector.rangeEnvironment)
        assertEquals(TimerOperatingMode.LIVE_FIRE, detector.operatingMode)
        assertSame(notification, shadowOf(notificationManager).getNotification(ShotTimerService.NOTIFICATION_ID))
        assertTrue((read("wakeLock") as PowerManager.WakeLock).isHeld)
        verify(exactly = 1) { capture.startCapture(any()) }
        verify(exactly = 0) { capture.stopCapture() }
    }
    @Test fun publicNaNRejected() = reject(0, Float.NaN)
    @Test fun publicPositiveInfinityRejected() = reject(0, Float.POSITIVE_INFINITY)
    @Test fun publicNegativeInfinityRejected() = reject(0, Float.NEGATIVE_INFINITY)
    @Test fun publicNegativeLockoutRejected() = reject(0, lockout = -1)
    @Test fun publicNegativeParRejected() = reject(0, par = -1)
    @Test fun binderNaNRejected() = reject(1, Float.NaN)
    @Test fun binderPositiveInfinityRejected() = reject(1, Float.POSITIVE_INFINITY)
    @Test fun binderNegativeInfinityRejected() = reject(1, Float.NEGATIVE_INFINITY)
    @Test fun binderNegativeLockoutRejected() = reject(1, lockout = -1)
    @Test fun binderNegativeParRejected() = reject(1, par = -1)
    @Test fun intentNaNRejected() = reject(2, Float.NaN)
    @Test fun intentPositiveInfinityRejected() = reject(2, Float.POSITIVE_INFINITY)
    @Test fun intentNegativeInfinityRejected() = reject(2, Float.NEGATIVE_INFINITY)
    @Test fun intentNegativeLockoutRejected() = reject(2, lockout = -1)
    @Test fun intentNegativeParRejected() = reject(2, par = -1)
    private fun rejectMonitor(value: Float, viaBinder: Boolean = false) {
        begin(); val job = read("stageJob"); val state = service.timerState.value
        if (viaBinder) (service.onBind(null) as ShotTimerService.LocalBinder).startSensitivityMonitoring(value)
        else service.startSensitivityMonitoring(value)
        assertEquals(.42f, detector.sensitivityThreshold, 0f)
        assertSame(job, read("stageJob")); assertSame(state, service.timerState.value)
        verify(exactly = 1) { capture.startCapture(any()) }
    }
    @Test fun monitorNaNRejected() = rejectMonitor(Float.NaN)
    @Test fun monitorPositiveInfinityRejected() = rejectMonitor(Float.POSITIVE_INFINITY)
    @Test fun monitorNegativeInfinityRejected() = rejectMonitor(Float.NEGATIVE_INFINITY)
    @Test fun binderMonitorNaNRejected() = rejectMonitor(Float.NaN, true)
    @Test fun maximumParUsesBoundedHorizonAndCancels() {
        begin(Long.MAX_VALUE); repeat(5) { tick(1000) }
        assertEquals(Long.MAX_VALUE, read("currentParTimeMs"))
        assertTrue(service.timerState.value is TimerState.Recording)
        coVerify(exactly = 0) { buzzer.playParBuzzer(any()) }
        service.stopTimerStage(); scheduler.runCurrent()
        assertFalse((read("stageJob") as Job).isActive)
        assertEquals(0, scheduler.runCurrent().let { (service.timerState.value as TimerState.Stopped).shotCount })
    }
    @Test fun zeroParNormalizesToNullWithoutParBuzzerOrLatePenalty() {
        begin(0L); tick(1000)
        assertNull(read("currentParTimeMs"))
        coVerify(exactly = 0) { buzzer.playParBuzzer(any()) }
        emit(1200L)
        val shot = (service.timerState.value as TimerState.Recording).currentSplits.single()
        assertFalse(shot.isLate)
        assertNull(shot.deltaToParMillis)
    }
    @Test fun zeroAndNegativeStageTimeLimitBoundariesHandledCleanly() {
        begin(); emit(500L)
        val beforeJob = read("stageJob")
        service.startTimerStage(0L, .8f, 100, 3000L, stageTimeLimitMs = -1L)
        assertSame(beforeJob, read("stageJob"))
        service.stopTimerStage(); scheduler.runCurrent()

        service.startTimerStage(0L, .8f, 100, null, stageTimeLimitMs = 0L)
        scheduler.runCurrent(); tick(400L)
        assertNull(read("currentStageTimeLimitMs"))
        assertTrue(service.timerState.value is TimerState.Recording)
    }
    @Test fun extremeFiniteSensitivityAndMaximumLockoutAccepted() {
        begin(null, -Float.MAX_VALUE, Int.MAX_VALUE)
        assertEquals(-Float.MAX_VALUE, detector.sensitivityThreshold, 0f); assertEquals(Int.MAX_VALUE, detector.echoLockoutMs)
    }
    @Test fun actualCollectorClassifies300msGrace() {
        begin(); emit(3300L)
        val shot = (service.timerState.value as TimerState.Recording).currentSplits.single()
        assertEquals(300L, shot.deltaToParMillis); assertTrue(shot.isWithinGraceWindow); assertFalse(shot.isOvertimePenalty)
    }
    @Test fun actualCollectorClassifies301msOvertime() {
        begin(); emit(3301L)
        val shot = (service.timerState.value as TimerState.Recording).currentSplits.single()
        assertEquals(301L, shot.deltaToParMillis); assertFalse(shot.isWithinGraceWindow); assertTrue(shot.isOvertimePenalty)
    }
    @Test fun maximumAdjacentModelAlgebraIsIndependentOfPhysicalNanoseconds() {
        val par = Long.MAX_VALUE - 400
        val grace = ShotRecord(sessionId="model", shotNumber=1, splitTimeMillis=0,
            absoluteTimeMillis=Long.MAX_VALUE-100, isLate=true, deltaToParMillis=(Long.MAX_VALUE-100)-par)
        val overtime = grace.copy(absoluteTimeMillis=Long.MAX_VALUE-99, deltaToParMillis=(Long.MAX_VALUE-99)-par)
        assertTrue(grace.isWithinGraceWindow); assertFalse(grace.isOvertimePenalty)
        assertFalse(overtime.isWithinGraceWindow); assertTrue(overtime.isOvertimePenalty)
    }
    @Test fun existingInactivityIsStrictlyGreaterThan180Seconds() {
        begin(null); val initialClock = SystemClock.elapsedRealtime()
        repeat(180) { tick(1000) }
        assertEquals(180_000L, SystemClock.elapsedRealtime()-initialClock)
        assertTrue(service.timerState.value is TimerState.Recording)
        tick(1000); assertTrue(service.timerState.value is TimerState.Stopped)
        assertFalse((read("stageJob") as Job).isActive); assertNull(read("wakeLock"))
    }
    private fun read(name: String): Any? = ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible=true }.get(service)
    private fun write(name: String, value: Any) = ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible=true }.set(service, value)
}
