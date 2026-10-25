package com.eli.ballisticspec.shottimer.service

import android.app.NotificationManager
import android.os.PowerManager
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.audio.AudioCaptureFailure
import com.eli.ballisticspec.shottimer.audio.AudioCaptureManager
import com.eli.ballisticspec.shottimer.audio.BuzzerPlayer
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerCaptureFailureTest {
    private val scheduler = TestCoroutineScheduler()
    private val messages = AppSnackbarManager()
    private val capture = mockk<AudioCaptureManager>(relaxed = true)
    private val repository = mockk<ShotTimerRepository>(relaxed = true)
    private val buzzer = mockk<BuzzerPlayer>(relaxed = true)
    private val errors = slot<((AudioCaptureFailure) -> Unit)?>()
    private lateinit var controller: ServiceController<ShotTimerService>
    private lateinit var service: ShotTimerService
    @Before fun setup() {
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
        stopKoin(); startKoin { modules(module {
            single<ShotTimerRepository> { repository }
            single { CalculateShotSplitsUseCase() }; single { messages }
        }) }
        every { capture.onError = captureNullable(errors) } just Runs
        every { capture.startCapture(any()) } returns true
        controller = Robolectric.buildService(ShotTimerService::class.java)
        service = controller.get()
        set("audioCaptureManager\$delegate", lazy { capture }); set("buzzerPlayer\$delegate", lazy { buzzer })
        controller.create()
    }
    @After fun cleanup() {
        service.stopTimerStage(); scheduler.runCurrent(); controller.destroy(); scheduler.runCurrent()
        Dispatchers.resetMain(); stopKoin(); unmockkAll()
    }
    private fun set(name: String, value: Any?) { ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.set(service, value) }
    private fun get(name: String): Any? = ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.get(service)
    private fun begin() {
        service.startTimerStage(0, .8f, 100, null); scheduler.runCurrent()
        ShadowSystemClock.advanceBy(Duration.ofMillis(400)); scheduler.advanceTimeBy(400); scheduler.runCurrent()
        assertTrue(service.timerState.value is TimerState.Recording)
    }
    private fun clean() {
        assertNull(get("wakeLock")); assertFalse((get("stageJob") as? Job)?.isActive == true)
        assertNull(shadowOf(service.getSystemService(NotificationManager::class.java)).getNotification(ShotTimerService.NOTIFICATION_ID))
    }
    @Test fun runtimeFeedbackAndCleanup() {
        begin(); assertTrue((get("wakeLock") as PowerManager.WakeLock).isHeld)
        errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        clean(); assertTrue(service.timerState.value is TimerState.Stopped)
        assertEquals(1, messages.messages.value.size)
        assertEquals(R.string.shot_timer_recording_interrupted, messages.messages.value.single().snackbar.messageResId)
    }
    @Test fun startupAborts() {
        every { capture.startCapture(any()) } answers { errors.captured!!.invoke(AudioCaptureFailure.START_FAILED); false }
        service.startTimerStage(0, .8f, 100, null); scheduler.runCurrent()
        clean(); assertEquals(TimerState.Idle, service.timerState.value)
        coVerify(exactly = 0) { buzzer.playStartBuzzer(any()) }
        assertEquals(1, messages.messages.value.size)
        assertEquals(R.string.shot_timer_recording_start_failed, messages.messages.value.single().snackbar.messageResId)
    }
    @Test fun sensitivityPreservesResult() {
        val stopped = TimerState.Stopped(1200, 0, emptyList())
        (service.timerState as MutableStateFlow<TimerState>).value = stopped
        service.startSensitivityMonitoring(.8f)
        errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        assertEquals(stopped, service.timerState.value); clean()
        verify(exactly = 1) { capture.stopCapture() }
        assertEquals(1, messages.messages.value.size)
    }

    @Test fun repeatedFailureProducesOneFeedbackEvenAfterConsumption() {
        begin(); val callback = errors.captured!!
        callback(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        messages.onMessageConsumed(messages.messages.value.single().id)
        callback(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        assertTrue(messages.messages.value.isEmpty()); clean()
    }
    @Test fun explicitRetryRecordsAndOldQueuedFailureIsIgnored() {
        begin(); errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED)
        service.startTimerStage(0, .8f, 100, null); scheduler.runCurrent()
        ShadowSystemClock.advanceBy(Duration.ofMillis(400)); scheduler.advanceTimeBy(400); scheduler.runCurrent()
        assertTrue(service.timerState.value is TimerState.Recording)
        assertTrue(messages.messages.value.isEmpty())
        errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        assertEquals(1, messages.messages.value.size); clean()
        messages.onMessageConsumed(messages.messages.value.single().id)
        begin(); assertTrue(messages.messages.value.isEmpty())
    }
    @Test fun queuedFailureAfterStopIsIgnored() {
        begin(); errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED)
        service.stopTimerStage(); scheduler.runCurrent()
        assertTrue(messages.messages.value.isEmpty()); clean()
    }
    @Test fun queuedFailureAfterResetIsIgnored() {
        begin(); errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED)
        service.resetTimerStage(); scheduler.runCurrent()
        assertEquals(TimerState.Idle, service.timerState.value)
        assertTrue(messages.messages.value.isEmpty()); clean()
    }
    @Test fun queuedFailureAfterDestroyIsIgnored() {
        begin(); errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED)
        service.onDestroy(); scheduler.runCurrent()
        assertTrue(messages.messages.value.isEmpty()); clean()
    }
    @Test fun consumedFeedbackDoesNotReplayOnRebind() {
        begin(); errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        messages.onMessageConsumed(messages.messages.value.single().id)
        service.onBind(android.content.Intent()); scheduler.runCurrent()
        assertTrue(messages.messages.value.isEmpty())
    }
    @Test fun lateForegroundRequestAfterFailureRemovesNotification() {
        begin(); errors.captured!!.invoke(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        service.onStartCommand(android.content.Intent().setAction(ShotTimerService.ACTION_START_FOREGROUND), 0, 1)
        clean(); assertEquals(1, messages.messages.value.size)
    }

    @Test fun runtimeFailurePreservesShotsAndSavesSingleOrderedDraft() = runBlocking {
        val saved = CompletableDeferred<ShotTimerSession>()
        coEvery { repository.saveDraft(any()) } coAnswers {
            saved.complete(firstArg()); Result.Success(Unit)
        }
        begin()
        val shots = listOf(
            ShotRecord("one", "fixture", 1, 1200, 1200),
            ShotRecord("two", "fixture", 2, 250, 1450)
        )
        @Suppress("UNCHECKED_CAST")
        (get("shotsList") as java.util.concurrent.CopyOnWriteArrayList<ShotRecord>).addAll(shots)
        val callback = errors.captured!!
        callback(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        val stopped = service.timerState.value as TimerState.Stopped
        assertEquals(shots, stopped.splits); assertEquals(1450L, stopped.totalTimeMillis)
        val draft = withTimeout(5000) { saved.await() }
        assertEquals(shots, draft.shots); assertEquals(250L, draft.averageSplitMillis)
        callback(AudioCaptureFailure.INTERRUPTED); scheduler.runCurrent()
        coVerify(exactly = 1) { repository.saveDraft(any()) }
        clean(); assertEquals(1, messages.messages.value.size)
    }
}