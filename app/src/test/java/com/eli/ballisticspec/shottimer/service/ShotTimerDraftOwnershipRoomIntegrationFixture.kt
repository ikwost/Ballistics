package com.eli.ballisticspec.shottimer.service

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.repository.OfflineFirstShotTimerRepository
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.*
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.shottimer.audio.*
import com.eli.ballisticspec.shottimer.ui.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import java.util.Collections

internal class RoomIntegrationDraftWriteGate(val matches: (ShotTimerSession) -> Boolean) {
    val entered = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    val completed = CompletableDeferred<Unit>()
}

/** Boundary recorder only: current unconditional replacement remains visible. */
internal class RoomIntegrationRecordingDraftRepository : ShotTimerRepository {
    val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TargetDatabase::class.java).allowMainThreadQueries().build()
    val real = OfflineFirstShotTimerRepository(db.shotTimerDao(), Dispatchers.IO)
    val entries = Collections.synchronizedList(mutableListOf<ShotTimerSession>())
    val commits = Collections.synchronizedList(mutableListOf<ShotTimerSession>())
    val saved = Collections.synchronizedList(mutableListOf<ShotTimerSession>())
    val trace = Collections.synchronizedList(mutableListOf<String>())
    val gates = Collections.synchronizedList(mutableListOf<RoomIntegrationDraftWriteGate>())
    private val progress = MutableStateFlow(0)
    var clearGate: RoomIntegrationDraftWriteGate? = null
    var saveGate: RoomIntegrationDraftWriteGate? = null
    var clears = 0
        private set
    override fun getLatestDraftStream(): Flow<ShotTimerSession?> = real.getLatestDraftStream()
    override fun getSessionsStream(): Flow<List<ShotTimerSession>> = real.getSessionsStream()
    override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> = real.getSessionByIdStream(sessionId)
    override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
        val immutable = session.copy(shots = session.shots.toList())
        entries += immutable; trace += "draft-enter:${session.id}:${session.shots.firstOrNull()?.sessionId}"
        synchronized(this) { progress.value++ }
        val gate = synchronized(gates) { gates.firstOrNull { it.matches(session) } }
        if (gate != null) { gate.entered.complete(Unit); withContext(NonCancellable) { gate.release.await() } }
        val result = real.saveDraft(immutable); if (result is Result.Success) commits += immutable
        trace += "draft-complete:${session.id}:$result"; synchronized(this) { progress.value++ }
        gate?.completed?.complete(Unit)
        return result
    }
    override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> {
        trace += "clear-enter"
        clearGate?.let { it.entered.complete(Unit); withContext(NonCancellable) { it.release.await() } }
        val result = real.clearDraft(); if (result is Result.Success) clears++; trace += "clear-complete:$result"; synchronized(this) { progress.value++ }
        return result
    }
    override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
        saved += session.copy(shots = session.shots.toList()); trace += "saved-enter:${session.id}"
        saveGate?.let { it.entered.complete(Unit); withContext(NonCancellable) { it.release.await() } }
        val result = real.saveSession(session); trace += "saved-complete:${session.id}:$result"; return result
    }
    override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    fun awaitEntries(count: Int) = runBlocking { withTimeout(5000) { progress.first { entries.size >= count } } }
    fun awaitCommits(count: Int) = runBlocking { withTimeout(5000) { progress.first { commits.size >= count } } }
    fun releaseAll() { synchronized(gates) { gates.forEach { it.release.complete(Unit) } }; clearGate?.release?.complete(Unit); saveGate?.release?.complete(Unit) }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class ShotTimerDraftOwnershipRoomIntegrationFixture : AutoCloseable {
    val scheduler = TestCoroutineScheduler()
    val repo = RoomIntegrationRecordingDraftRepository()
    val capture = mockk<AudioCaptureManager>(relaxed = true)
    val buzzer = mockk<BuzzerPlayer>(relaxed = true)
    private val controller = Robolectric.buildService(ShotTimerService::class.java)
    val service = controller.get()
    val binder: ShotTimerService.LocalBinder
    val detector: ShotDetector
    private val stores = mutableListOf<ViewModelStore>()
    private val observers = mutableSetOf<Job>()
    private val viewModels = mutableListOf<ShotTimerViewModel>()
    private val collectors = mutableListOf<Job>()
    val uiTrace = Collections.synchronizedList(mutableListOf<TimerState>())
    private val perViewModelTrace = mutableMapOf<ShotTimerViewModel, MutableList<TimerState>>()
    var vm: ShotTimerViewModel
    init {
        Dispatchers.setMain(StandardTestDispatcher(scheduler)); stopKoin()
        startKoin { modules(module {
            single<ShotTimerRepository> { repo }
            single<TargetRepository> { mockk(relaxed = true) }
            single<UserSettingsRepository> { mockk(relaxed = true) }
            single<ActiveSessionRepository> { mockk(relaxed = true) }
            single { CalculateShotSplitsUseCase() }
            single { SaveShotTimerSessionUseCase(get()) }
            single { SaveShotTimerDraftUseCase(get()) }
            single { ClearShotTimerDraftUseCase(get()) }
            single { ObserveLatestShotTimerDraftUseCase(get()) }
            single { ObserveShotTimerSessionsUseCase(get()) }
            single { DeleteShotTimerSessionUseCase(get()) }
            single { ObserveActiveProfileUseCase(get()) }
            single { ObserveUserSettingsUseCase(get()) }
            single { GetShootingProfilesUseCase(get()) }
            single { SelectActiveProfileUseCase(get(), get(), get()) }
            single { FormatShotTimerReportUseCase() }
        }) }
        every { capture.startCapture(any()) } returns true
        // Only hardware resource delegates are replaced. Detector and its event stream remain real.
        setDelegate("audioCaptureManager\$delegate", lazy { capture }); setDelegate("buzzerPlayer\$delegate", lazy { buzzer })
        detector = read("shotDetector") as ShotDetector
        controller.create(); binder = service.onBind(null) as ShotTimerService.LocalBinder
        vm = newViewModel(); scheduler.runCurrent()
    }
    fun newViewModel(bind: Boolean = true): ShotTimerViewModel {
        val target = mockk<TargetRepository>(relaxed = true)
        val settings = mockk<UserSettingsRepository>(relaxed = true)
        val active = mockk<ActiveSessionRepository>(relaxed = true)
        every { target.activeProfile } returns flowOf(null)
        every { target.getShootingProfiles() } returns flowOf(emptyList())
        every { settings.userSettings } returns flowOf(UserSettings())
        val useCases = ShotTimerUseCases(SaveShotTimerSessionUseCase(repo), SaveShotTimerDraftUseCase(repo),
            ClearShotTimerDraftUseCase(repo), ObserveLatestShotTimerDraftUseCase(repo), CalculateShotSplitsUseCase(),
            SelectActiveProfileUseCase(target, settings, active), GetShootingProfilesUseCase(target),
            ObserveActiveProfileUseCase(target), ObserveUserSettingsUseCase(settings), ObserveShotTimerSessionsUseCase(repo),
            DeleteShotTimerSessionUseCase(repo))
        val result = ShotTimerViewModel(useCases, AppSnackbarManager(), SavedStateHandle())
        val store = ViewModelStore(); store.put("timer", result); stores += store
        if (bind) result.bindController(binder)
        val ownedTrace = mutableListOf<TimerState>(); perViewModelTrace[result] = ownedTrace
        collectors += CoroutineScope(SupervisorJob() + Dispatchers.Main).launch { result.uiState.collect {
            val state = (it as ShotTimerUiState.Ready).timerState; uiTrace += state; ownedTrace += state
        } }
        scheduler.runCurrent(); observers += result.viewModelScope.coroutineContext[Job]!!.children.toList(); viewModels += result; return result
    }
    fun config() {
        vm.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.INSTANT_0S))
        vm.onAction(ShotTimerUiAction.SelectDrillPreset(DrillPreset.FREE_PRACTICE))
        vm.onAction(ShotTimerUiAction.SelectParTime(800)); scheduler.runCurrent()
    }
    fun tick(ms: Long) { ShadowSystemClock.advanceBy(Duration.ofMillis(ms)); scheduler.advanceTimeBy(ms); scheduler.runCurrent() }
    fun begin(): Long {
        config(); vm.onAction(ShotTimerUiAction.StartTimer); scheduler.runCurrent()
        val beep = SystemClock.elapsedRealtimeNanos(); tick(400)
        assertTrue(service.timerState.value is TimerState.Recording); verify { capture.startCapture(any()) }; return beep
    }
    fun stage(a: Boolean = true): List<ShotRecord> {
        val beep = begin(); val anchors = if (a) listOf(600L, 900L) else listOf(700L, 1100L)
        var relative = 400L
        for (anchor in anchors) {
            tick(anchor - relative); relative = anchor
            // Finite PCM at AudioCaptureManager-to-detector ingress, not AudioRecord/device evidence.
            detector.processChunk(FloatArray(256) { i ->
                val k = i - 128
                when {
                    k < 0 -> .01f
                    k < 12 -> kotlin.math.cos((kotlin.math.PI / 2.0) * (k.toDouble() / 12.0)).toFloat()
                    k < 32 -> (-0.65 * kotlin.math.sin(kotlin.math.PI * ((k - 12 + 1).toDouble() / 21.0))).toFloat()
                    else -> .01f
                }
            }, 256, beep + anchor * 1_000_000, 48000)
            scheduler.runCurrent()
        }
        val shots = (service.timerState.value as TimerState.Recording).currentSplits.toList()
        assertEquals(2, shots.size); assertEquals(if (a) listOf(602L, 902L) else listOf(702L, 1102L), shots.map { it.absoluteTimeMillis })
        assertEquals(if (a) listOf(602L, 300L) else listOf(702L, 400L), shots.map { it.splitTimeMillis })
        assertEquals(listOf(1, 2), shots.map { it.shotNumber }); assertEquals(2, shots.map { it.id }.toSet().size)
        assertTrue(shots.all { it.id.isNotBlank() && it.sessionId.isNotBlank() }); assertEquals(1, shots.map { it.sessionId }.toSet().size)
        assertEquals(listOf(false, true), shots.map { it.isLate }); assertEquals(if (a) listOf(-198L, 102L) else listOf(-98L, 302L), shots.map { it.deltaToParMillis })
        return shots
    }
    fun holdStage(id: String, vmOnly: Boolean = false): RoomIntegrationDraftWriteGate = RoomIntegrationDraftWriteGate {
        it.shots.firstOrNull()?.sessionId == id && (!vmOnly || it.id != id)
    }.also { repo.gates += it }
    fun stopService() { binder.stopTimerStage(); scheduler.runCurrent() }
    fun stopVm() { vm.onAction(ShotTimerUiAction.StopTimer); scheduler.runCurrent() }
    fun reset() {
        vm.onAction(ShotTimerUiAction.ResetTimer)
        assertEquals("Reset synchronously invalidates service owner", TimerState.Idle, service.timerState.value)
        assertEquals("Reset synchronously invalidates coordinator owner", TimerState.Idle, vm.serviceCoordinator.serviceState.value.timerState)
        scheduler.runCurrent()
    }
    fun ready() = vm.uiState.value as ShotTimerUiState.Ready
    fun currentViewModelTrace() = perViewModelTrace.getValue(vm).toList()
    fun destroyViewModels() { stores.forEach { it.clear() }; scheduler.runCurrent() }
    fun evidence(label: String) { println("boundary=$label; service=${service.timerState.value}; currentVM=${ready().timerState}; successfulClears=${repo.clears}; trace=${repo.trace}") }
    fun drain() { scheduler.runCurrent() }
    /** Wait for actual operation Jobs, never for a fixed number of writes. */
    fun settle() {
        val scope = read("serviceScope") as CoroutineScope
        val deadline = System.nanoTime() + 5_000_000_000L
        do {
            scheduler.runCurrent()
            val operations = scope.coroutineContext[Job]!!.children.filter { it !== read("stageJob") }.toList() +
                viewModels.flatMap { it.viewModelScope.coroutineContext[Job]!!.children.toList() }.filter { it !in observers }
            if (operations.all { it.isCompleted }) { scheduler.runCurrent(); return }
            check(System.nanoTime() < deadline) { "Operation quiescence timeout: ${repo.trace}" }
            Thread.yield()
        } while (true)
    }
    fun awaitGate(gate: RoomIntegrationDraftWriteGate) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (!gate.entered.isCompleted) {
            scheduler.runCurrent()
            check(System.nanoTime() < deadline) { "Gate entry timeout: ${repo.trace}" }
            Thread.yield()
        }
    }
    fun read(name: String): Any? = ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.get(service)
    private fun setDelegate(name: String, value: Any) { ShotTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.set(service, value) }
    override fun close() {
        try {
            repo.releaseAll(); binder.stopTimerStage(); scheduler.runCurrent(); settle()
            collectors.forEach { it.cancel() }; stores.forEach { it.clear() }; controller.destroy()
            scheduler.runCurrent(); settle()
            println("ownership trace=${repo.trace}; entries=${repo.entries.map { it.id to it.shots.map { s -> s.sessionId } }}; commits=${repo.commits.map { it.id }}; UI=$uiTrace")
        } finally {
            repo.db.close(); Dispatchers.resetMain(); stopKoin()
        }
    }
    fun awaitDraftCompletion(gate: RoomIntegrationDraftWriteGate) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (!gate.completed.isCompleted) {
            scheduler.runCurrent()
            check(System.nanoTime() < deadline) { "Draft completion timeout: ${repo.trace}" }
            Thread.yield()
        }
        scheduler.runCurrent()
    }
}
