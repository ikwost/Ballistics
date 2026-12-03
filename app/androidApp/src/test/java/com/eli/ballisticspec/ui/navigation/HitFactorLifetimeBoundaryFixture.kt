package com.eli.ballisticspec.ui.navigation

import android.os.Bundle
import android.os.Looper
import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.feature.hitfactor.ui.*
import androidx.compose.runtime.CompositionLocalProvider
import com.eli.ballisticspec.core.ui.LocalAppSnackbarManager
import com.eli.ballisticspec.core.ui.LocalImageAcquisitionRepository
import com.eli.ballisticspec.shottimer.ui.ShotTimerUseCases
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryViewModel
import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.target.TargetCallerVmFixture
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.util.Locale
import kotlin.reflect.KClass

class HitFactorLifetimeActivity : ComponentActivity() {
    internal var configurationDestroy: Boolean? = null
    internal var verifiedCompositionOwners = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val f = checkNotNull(current)
        setContent {
            val savedOwner = LocalSavedStateRegistryOwner.current
            val vmOwner = LocalViewModelStoreOwner.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val registry = LocalSaveableStateRegistry.current
            SideEffect {
                // Keep Compose's Android registry; verify that it belongs to this controller's Activity.
                assertSame(this@HitFactorLifetimeActivity, savedOwner)
                assertSame(this@HitFactorLifetimeActivity, vmOwner)
                assertSame(this@HitFactorLifetimeActivity, lifecycleOwner)
                assertNotNull(registry)
                verifiedCompositionOwners = true
            }
            MaterialTheme {
                CompositionLocalProvider(
                    LocalMetroViewModelFactory provides f.phase.viewModelFactory,
                    LocalAppSnackbarManager provides f.phase.snackbar,
                    LocalImageAcquisitionRepository provides mockk()
                ) {
                    AppScreenNavigation(
                        startDestination = AppDestinations.ShotTimerHistory,
                        deepLinkEvents = f.phase.routes,
                        targetViewModel = f.phase.target.vm,
                        tableViewModel = f.phase.inertTable,
                        appSnackbarManager = f.phase.snackbar
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        configurationDestroy = isChangingConfigurations
        super.onDestroy()
    }

    companion object { internal var current: HitFactorLifetimeBoundaryFixture? = null }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class HitFactorLifetimeBoundaryFixture(private val rule: ComposeTestRule) {
    private val oldLocale = Locale.getDefault()
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val repositoryCalls = mutableListOf<String>()
    private var restored = false
    internal lateinit var phase: Phase
        private set
    private lateinit var controller: ActivityController<HitFactorLifetimeActivity>
    private val activity get() = controller.get()

    internal class Phase(
        val target: TargetCallerVmFixture,
        val inertTable: BallisticTableViewModel,
        val snackbar: AppSnackbarManager,
        val routes: MutableSharedFlow<NavKey>,
        val constructed: MutableList<HitFactorViewModel>,
        val viewModelFactory: MetroViewModelFactory
    )

    private val repo = object : ShotTimerRepository {
        override fun getSessionsStream(): Flow<List<ShotTimerSession>> {
            repositoryCalls += "getSessionsStream"
            return flowOf(listOf(session("savedA", 12340, 6), session("savedB", 2500, 4)))
        }
        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> {
            repositoryCalls += "getSessionByIdStream:$sessionId"
            error("H04 lifetime transfer must not load by ID")
        }
        override fun getLatestDraftStream(): Flow<ShotTimerSession?> = error("unused")
        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = error("unused")
        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = error("unused")
        override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> = error("unused")
        override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> = error("unused")
    }

    init {
        Locale.setDefault(Locale.US)
        Dispatchers.setMain(dispatcher)
    }

    private fun createPhase(): Phase {
        val target = TargetCallerVmFixture(scheduler)
        val snackbar = AppSnackbarManager()
        val constructed = mutableListOf<HitFactorViewModel>()
        val timerCases = ShotTimerUseCases(
            SaveShotTimerSessionUseCase(repo), SaveShotTimerDraftUseCase(repo), ClearShotTimerDraftUseCase(repo),
            ObserveLatestShotTimerDraftUseCase(repo), CalculateShotSplitsUseCase(),
            SelectActiveProfileUseCase(target.repo, target.settings, target.active), GetShootingProfilesUseCase(target.repo),
            ObserveActiveProfileUseCase(target.repo), ObserveUserSettingsUseCase(target.settings),
            ObserveShotTimerSessionsUseCase(repo), DeleteShotTimerSessionUseCase(repo)
        )
        val hitFactorUseCases = HitFactorUseCases(CalculateHitFactorUseCase(), CalculateTacticalBreakEvenUseCase())
        val viewModelFactory = object : MetroViewModelFactory() {
            override val viewModelProviders: Map<KClass<out androidx.lifecycle.ViewModel>, () -> androidx.lifecycle.ViewModel> =
                mapOf(
                    HitFactorViewModel::class to {
                        HitFactorViewModel(hitFactorUseCases).also { constructed += it; trace("factoryVM=${identity(it)}") }
                    },
                    ShotTimerHistoryViewModel::class to { ShotTimerHistoryViewModel(timerCases, snackbar) }
                )
            override val assistedFactoryProviders: Map<KClass<out androidx.lifecycle.ViewModel>, () -> ViewModelAssistedFactory> =
                emptyMap()
            override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory> =
                emptyMap()
        }
        return Phase(target, mockk(relaxed = true), snackbar,
            MutableSharedFlow(replay = 0, extraBufferCapacity = 1), constructed, viewModelFactory)
    }

    fun mount() {
        phase = createPhase()
        HitFactorLifetimeActivity.current = this
        controller = Robolectric.buildActivity(HitFactorLifetimeActivity::class.java).setup()
        settle()
        assertTrue(activity.verifiedCompositionOwners)
    }

    fun settle() {
        repeat(4) {
            shadowOf(Looper.getMainLooper()).idle()
            scheduler.runCurrent()
            rule.mainClock.advanceTimeBy(500)
            rule.waitForIdle()
        }
    }

    /** Passive factory delta and actual identity membership; no expected key or scoring callback. */
    fun onlyNewOwner(previous: List<HitFactorViewModel>): HitFactorViewModel {
        settle()
        val owner = rule.runOnIdle {
            assertEquals(previous.size + 1, phase.constructed.size)
            previous.forEachIndexed { i, old -> assertSame(old, phase.constructed[i]) }
            phase.constructed.last().also { candidate ->
                assertTrue(candidate.uiState.value is HitFactorUiState.Ready)
                val store = activity.viewModelStore
                assertEquals(1, store.keys().count { store[it] === candidate })
            }
        }
        trace("passiveVM=${identity(owner)} activity=${identity(activity)} store=${identity(activity.viewModelStore)} factories=${phase.constructed.size}")
        return owner
    }

    fun ready(owner: HitFactorViewModel): HitFactorUiState.Ready =
        rule.runOnIdle { owner.uiState.value as HitFactorUiState.Ready }

    fun saveDestroyAndRestore() {
        check(!restored)
        val oldController = controller
        val oldActivity = activity
        val oldStore: ViewModelStore = oldActivity.viewModelStore
        val oldPhase = phase
        val bundle = Bundle()
        rule.runOnIdle { oldController.saveInstanceState(bundle) }
        assertFalse("Real Activity saved state must be present", bundle.isEmpty)
        val copy = parcelCopy(bundle)
        assertNotSame(bundle, copy)
        trace("parcelBundleKeys=${copy.keySet()} originalActivity=${identity(oldActivity)}")
        rule.runOnIdle { oldController.pause().stop().destroy() }
        scheduler.runCurrent()
        assertEquals(Lifecycle.State.DESTROYED, oldActivity.lifecycle.currentState)
        assertEquals(false, oldActivity.configurationDestroy)
        assertTrue("Destroyed Activity must clear its complete ViewModelStore", oldStore.keys().isEmpty())
        oldPhase.target.close()
        phase = createPhase()
        assertNotSame(oldPhase.viewModelFactory, phase.viewModelFactory)
        assertNotSame(oldPhase.target, phase.target)
        assertNotSame(oldPhase.routes, phase.routes)
        assertTrue(phase.routes.replayCache.isEmpty())
        restored = true
        // No non-configuration instance is transferred. Production navigation alone consumes Bundle state.
        controller = Robolectric.buildActivity(HitFactorLifetimeActivity::class.java).setup(copy)
        settle()
        assertNotSame(oldController, controller)
        assertNotSame(oldActivity, activity)
        assertNotSame(oldStore, activity.viewModelStore)
        assertTrue(activity.verifiedCompositionOwners)
        assertTrue(phase.routes.replayCache.isEmpty())
        oldPhase.constructed.forEach { old -> phase.constructed.forEach { assertNotSame(old, it) } }
    }

    private fun parcelCopy(bundle: Bundle): Bundle {
        val writer = Parcel.obtain()
        val bytes = try { writer.writeBundle(bundle); writer.marshall() } finally { writer.recycle() }
        val reader = Parcel.obtain()
        return try {
            reader.unmarshall(bytes, 0, bytes.size)
            reader.setDataPosition(0)
            checkNotNull(reader.readBundle(HitFactorLifetimeActivity::class.java.classLoader)).also {
                it.classLoader = HitFactorLifetimeActivity::class.java.classLoader
                it.keySet() // Force top-level decoding before handing it to a fresh Activity.
            }
        } finally { reader.recycle() }
    }

    fun history(id: String) {
        val card = hasTestTag("session_card_$id")
        val button = hasText("Calculate Hit Factor") and hasAnyAncestor(card)
        rule.onNode(card).performScrollTo()
        if (rule.onAllNodes(button).fetchSemanticsNodes().isEmpty()) {
            rule.onNode(card).performClick()
            settle()
        }
        rule.onAllNodes(button).assertCountEquals(1)
        rule.onNode(button).assertIsEnabled().performScrollTo().performClick()
        settle()
        trace("actualHistoryDescendantClick=$id")
    }

    fun emitInitialNullTransfer() {
        check(!restored)
        rule.runOnIdle { check(phase.routes.tryEmit(AppDestinations.HitFactor(12.34, 6, null))) }
        settle()
    }

    fun exit() {
        rule.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    fun edit(owner: HitFactorViewModel, raw: String) {
        rule.onNode(hasSetTextAction()).performScrollTo().performTextReplacement(raw)
        settle()
        rule.onNodeWithContentDescription("Increase C Zone (3 pts) count").performScrollTo().performClick()
        settle()
        rule.onNodeWithText("Major (5/4/2)").performScrollTo().performClick()
        settle()
        val state = ready(owner)
        assertEquals(raw, state.rawTimeString)
        assertEquals(ScoringPowerFactor.MAJOR, state.score.powerFactor)
        assertEquals(1, state.score.cHits)
        assertEquals(raw.toDouble(), state.score.stageTimeSeconds, 0.0)
    }

    fun assertOriginal(owner: HitFactorViewModel, id: String?, time: Double, count: Int, raw: String) {
        val s = ready(owner)
        assertEquals(id, s.sessionId)
        assertEquals(count, s.initialShotsCount)
        assertEquals(time, s.initialTimerSeconds!!, 0.0)
        assertEquals(raw, s.rawTimeString)
        assertEquals(time, s.score.stageTimeSeconds, 0.0)
        assertEquals(ScoringPowerFactor.MINOR, s.score.powerFactor)
        assertEquals(count, s.score.aHits)
        assertEquals(listOf(0, 0, 0, 0, 0), listOf(s.score.cHits, s.score.dHits, s.score.misses, s.score.noShoots, s.score.procedurals))
        assertEquals(count * 5, s.score.rawPoints)
        assertEquals(count * 5.0 / time, s.score.hitFactor, 1e-12)
        assertFalse(s.isTacticalExpanded)
        val t = checkNotNull(s.tacticalAnalysis)
        assertEquals(s.score.hitFactor, t.hitFactor, 1e-12)
        assertEquals(ScoringPowerFactor.MINOR, t.powerFactor)
        assertEquals(2.0 / s.score.hitFactor, t.cToABreakEvenSeconds, 1e-12)
        assertEquals(15.0 / s.score.hitFactor, t.missMakeupBreakEvenSeconds, 1e-12)
        assertEquals(0, t.majorVsMinorDeltaPoints)
        assertEquals(0.0, t.majorVsMinorDeltaHitFactor, 0.0)
        rule.onNode(hasSetTextAction()).assertTextContains(raw)
        rule.onNodeWithText(String.format(Locale.US, "%.4f", count * 5.0 / time)).assertExists()
        rule.onNodeWithText("${count * 5} / ${count * 5} pts", substring = true).assertExists()
        rule.onNodeWithText("${raw}s", substring = true).assertExists()
        trace("initialReady=$s\n${rule.onRoot(useUnmergedTree = true).printToString()}")
    }

    fun assertRenderedB() {
        rule.onNodeWithText("8.0000").assertExists()
        rule.onNodeWithText("20 / 20 pts", substring = true).assertExists()
        rule.onNodeWithText("2.50s", substring = true).assertExists()
    }

    fun assertNoIdLookup() {
        assertTrue(repositoryCalls.none { it.startsWith("getSessionByIdStream:") })
        trace("repositoryCalls=$repositoryCalls")
    }

    fun close() {
        if (::controller.isInitialized && activity.lifecycle.currentState != Lifecycle.State.DESTROYED) {
            controller.pause().stop().destroy()
            scheduler.runCurrent()
        }
        if (::phase.isInitialized) phase.target.close()
        Dispatchers.resetMain()
        Locale.setDefault(oldLocale)
        HitFactorLifetimeActivity.current = null
    }

    private fun session(id: String, time: Long, count: Int) = ShotTimerSession(id, id, 1000, time, count, 100, 100, 100, 100)
    private fun identity(value: Any) = System.identityHashCode(value)
    private fun trace(message: String) { println("H04_LIFETIME_TRACE $message") }
}
