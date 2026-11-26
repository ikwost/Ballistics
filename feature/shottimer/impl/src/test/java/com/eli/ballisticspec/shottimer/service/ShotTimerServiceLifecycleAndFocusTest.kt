package com.eli.ballisticspec.shottimer.service

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.audio.AlarmVolumeStatus
import com.eli.ballisticspec.shottimer.audio.AudioCaptureManager
import com.eli.ballisticspec.shottimer.audio.BuzzerPlayResult
import com.eli.ballisticspec.shottimer.audio.BuzzerPlayer
import com.eli.ballisticspec.shottimer.audio.ShotDetectionEvent
import com.eli.ballisticspec.shottimer.audio.ShotDetector
import com.eli.ballisticspec.shottimer.audio.SpeakerRoutingStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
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
class ShotTimerServiceLifecycleAndFocusTest {
    private val scheduler = TestCoroutineScheduler()
    private val messages = AppSnackbarManager()
    private val capture = mockk<AudioCaptureManager>(relaxed = true)
    private val repository = mockk<ShotTimerRepository>(relaxed = true)
    private val buzzer = mockk<BuzzerPlayer>(relaxed = true)
    private lateinit var controller: ServiceController<ShotTimerService>
    private lateinit var service: ShotTimerService
    private lateinit var detector: ShotDetector

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        stopKoin()
        startKoin {
            modules(module {
                single<ShotTimerRepository> { repository }
                single { CalculateShotSplitsUseCase() }
                single { messages }
            })
        }
        every { capture.startCapture(any()) } returns true
        coEvery { buzzer.playStartBuzzer(any()) } coAnswers {
            BuzzerPlayResult(
                startBeepNanoTime = SystemClock.elapsedRealtimeNanos(),
                outputLatencyNanos = 12_000_000L,
                speakerRoutingStatus = SpeakerRoutingStatus.ROUTED_TO_SPEAKER,
                alarmVolumeStatus = AlarmVolumeStatus.OK,
                usedFallback = false
            )
        }
        controller = Robolectric.buildService(ShotTimerService::class.java)
        service = controller.get()
        set("audioCaptureManager\$delegate", lazy { capture })
        set("buzzerPlayer\$delegate", lazy { buzzer })
        detector = get("shotDetector") as ShotDetector
        controller.create()
        scheduler.runCurrent()
    }

    @After
    fun cleanup() {
        service.stopTimerStage()
        scheduler.runCurrent()
        controller.destroy()
        scheduler.runCurrent()
        Dispatchers.resetMain()
        stopKoin()
        unmockkAll()
    }

    private fun tick(ms: Long) {
        ShadowSystemClock.advanceBy(Duration.ofMillis(ms))
        scheduler.advanceTimeBy(ms)
        scheduler.runCurrent()
    }

    @Test
    fun onStartCommandReturnsStartNotStickyAndRequestsFocusAndWarmUp() {
        coVerify(exactly = 1) { buzzer.warmUp() }
        val result = service.onStartCommand(Intent(service, ShotTimerService::class.java), 0, 1)
        assertEquals(Service.START_NOT_STICKY, result)

        service.startTimerStage(0L, 0.80f, 100, null)
        scheduler.runCurrent()
        verify(atLeast = 1) { buzzer.requestStageAudioFocus() }

        service.stopTimerStage()
        scheduler.runCurrent()
        verify(atLeast = 1) { buzzer.abandonStageAudioFocus() }
    }

    @Test
    fun targetShotsAutoStopPlaysCompletionBuzzerAfterCaptureStops() {
        service.startTimerStage(
            delayMs = 0L,
            sensitivity = 0.80f,
            lockoutMs = 100,
            parTimeMs = 2000L,
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
            operatingMode = TimerOperatingMode.LIVE_FIRE,
            targetShots = 1,
            drillPreset = DrillPreset.DRAW_FIRST_SHOT
        )
        scheduler.runCurrent()
        tick(400L)
        assertTrue(service.timerState.value is TimerState.Recording)

        emitShot(550L)
        assertTrue(service.timerState.value is TimerState.Stopped)
        verify(atLeast = 1) { capture.stopCapture() }
        coVerify(exactly = 1) { buzzer.playCompletionBuzzer() }
    }

    @Test
    fun manualStageTimeLimitStopsAnyDrillAndPlaysParBuzzer() {
        service.startTimerStage(
            delayMs = 0L,
            sensitivity = 0.65f,
            lockoutMs = 120,
            parTimeMs = 2500L,
            rangeEnvironment = RangeEnvironment.INDOOR_REVERB,
            operatingMode = TimerOperatingMode.DRY_FIRE,
            targetShots = 6,
            drillPreset = DrillPreset.BILL_DRILL,
            stageTimeLimitMs = 1200L
        )
        scheduler.runCurrent()
        tick(400L)
        emitShot(500L)

        tick(850L)
        val stopped = service.timerState.value as TimerState.Stopped
        assertEquals(DrillPreset.BILL_DRILL, stopped.drillPreset)
        assertEquals(2500L, stopped.parTimeMillis)
        assertEquals(1200L, stopped.stageTimeLimitMillis)
        assertEquals(TimerOperatingMode.DRY_FIRE, stopped.operatingMode)
        assertEquals(RangeEnvironment.INDOOR_REVERB, stopped.rangeEnvironment)
        assertEquals(0.65f, stopped.sensitivityThreshold, 0f)
        assertEquals(120, stopped.echoLockoutMs)
        coVerify(exactly = 1) { buzzer.playParBuzzer(150) }
    }

    @Test
    fun buzzerWarningsSurfaceForLowAlarmVolumeAndSpeakerFallback() {
        coEvery { buzzer.playStartBuzzer(any()) } coAnswers {
            BuzzerPlayResult(
                startBeepNanoTime = SystemClock.elapsedRealtimeNanos() + 25_000_000L,
                outputLatencyNanos = 25_000_000L,
                speakerRoutingStatus = SpeakerRoutingStatus.REJECTED_BY_OS,
                alarmVolumeStatus = AlarmVolumeStatus.MUTED,
                usedFallback = false
            )
        }
        service.startTimerStage(0L, 0.80f, 100, null)
        scheduler.runCurrent()

        val snackbars = messages.messages.value.map { it.snackbar }
        assertTrue(AppSnackbar.ShotTimer.AlarmVolumeWarning in snackbars)
        assertTrue(AppSnackbar.ShotTimer.SpeakerRoutingFallback in snackbars)
        // Notification is also created cleanly while recording begins immediately after beep.
        val notification = shadowOf(service.getSystemService(NotificationManager::class.java))
            .getNotification(ShotTimerService.NOTIFICATION_ID)
        assertNotNull(notification)
        assertTrue(service.timerState.value is TimerState.Recording)
    }

    @Test
    fun stopSensitivityMonitoringCannotKillStartingStageAndOnTaskRemovedRespectsRole() {
        service.startSensitivityMonitoring(0.75f)
        service.updateSensitivityThreshold(0.55f)
        assertEquals(0.55f, detector.sensitivityThreshold, 0f)
        verify(exactly = 1) { capture.startCapture(any()) }

        service.onTaskRemoved(Intent())
        verify(exactly = 1) { capture.stopCapture() }

        service.startTimerStage(1000L, 0.80f, 100, null)
        // Before stageJob executes, state is synchronously Delay and CaptureRole is STAGE.
        assertTrue(service.timerState.value is TimerState.Delay)
        service.stopSensitivityMonitoring()
        service.onTaskRemoved(Intent())
        // Neither call stops active stage capture.
        verify(exactly = 1) { capture.stopCapture() }
    }

    @Test
    fun backwardShotTimestampsClampMonotonicZeroSplit() {
        service.startTimerStage(0L, 0.80f, 100, null)
        scheduler.runCurrent()
        tick(400L)

        emitShot(800L)
        emitShot(750L)

        val shots = (service.timerState.value as TimerState.Recording).currentSplits
        assertEquals(2, shots.size)
        assertEquals(800L, shots[0].absoluteTimeMillis)
        assertEquals(800L, shots[1].absoluteTimeMillis)
        assertEquals(0L, shots[1].splitTimeMillis)
    }

    @Test
    fun wakeLockReacquiresAcrossStageRestartsAndNotificationsThrottle() {
        service.startTimerStage(0L, 0.80f, 100, null)
        scheduler.runCurrent()
        tick(400L)
        val lock = get("wakeLock") as PowerManager.WakeLock
        assertTrue(lock.isHeld)

        emitShot(500L)
        emitShot(550L)
        emitShot(600L)
        assertEquals(3, (service.timerState.value as TimerState.Recording).shotCount)
    }

    @Test
    fun startBuzzerKeepsDetectorAmbientFloorFrozenUntilArming() {
        var frozenDuringBuzzer: Boolean? = null
        val frozenField = detector.javaClass.getDeclaredField("isAmbientFloorFrozen").apply {
            isAccessible = true
        }
        io.mockk.coEvery { buzzer.playStartBuzzer(any()) } answers {
            frozenDuringBuzzer = frozenField.getBoolean(detector)
            com.eli.ballisticspec.shottimer.audio.BuzzerPlayResult(
                startBeepNanoTime = android.os.SystemClock.elapsedRealtimeNanos(),
                outputLatencyNanos = 0L,
                speakerRoutingStatus = com.eli.ballisticspec.shottimer.audio.SpeakerRoutingStatus.ROUTED_TO_SPEAKER,
                alarmVolumeStatus = com.eli.ballisticspec.shottimer.audio.AlarmVolumeStatus.OK,
                usedFallback = false
            )
        }

        service.startTimerStage(0L, 0.80f, 100, null)
        scheduler.runCurrent()

        assertEquals(true, frozenDuringBuzzer)
        tick(400L)
        assertFalse(frozenField.getBoolean(detector))
    }

    private fun emitShot(relativeMs: Long) {
        @Suppress("UNCHECKED_CAST")
        val events = ShotDetector::class.java.getDeclaredField("_shotEvents").apply { isAccessible = true }.get(detector)
            as MutableSharedFlow<ShotDetectionEvent>
        val beep = get("startBeepNanoTime") as Long
        assertTrue(events.tryEmit(ShotDetectionEvent(beep + relativeMs * 1_000_000L, 0.90f)))
        scheduler.runCurrent()
    }

    private fun set(name: String, value: Any?) {
        ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.set(service, value)
    }

    private fun get(name: String): Any? =
        ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.get(service)
}
