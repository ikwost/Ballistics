package com.eli.ballisticspec.ui.navigation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.eli.ballisticspec.MainActivityUseCases
import com.eli.ballisticspec.MainActivityViewModel
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.LocalAppSnackbarManager
import com.eli.ballisticspec.core.ui.LocalImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.feature.hitfactor.ui.*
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

class HitFactorReentryActivity : ComponentActivity() {
    internal var configurationDestroy: Boolean? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val f = checkNotNull(current)
        f.trace("activity=${System.identityHashCode(this)} store=${System.identityHashCode(viewModelStore)}")
        setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalMetroViewModelFactory provides f.viewModelFactory,
                    LocalAppSnackbarManager provides f.snackbar,
                    LocalImageAcquisitionRepository provides mockk()
                ) {
                    AppScreenNavigation(
                        modifier = Modifier.semantics { contentDescription = "host-${f.recomposition}" },
                        startDestination = AppDestinations.ShotTimerHistory,
                        deepLinkEvents = f.events,
                        targetViewModel = f.target.vm,
                        tableViewModel = f.inertTable,
                        appSnackbarManager = f.snackbar
                    )
                }
            }
        }
    }
    override fun onDestroy() { configurationDestroy = isChangingConfigurations; super.onDestroy() }
    companion object { internal var current: HitFactorRouteReentryFixture? = null }
}

/** Real app navigation and scoring; only unrelated table VM is inert. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HitFactorRouteReentryFixture(val rule: ComposeTestRule) {
    private val oldLocale = Locale.getDefault()
    val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    val target: TargetCallerVmFixture
    val inertTable = mockk<BallisticTableViewModel>(relaxed = true)
    val snackbar = AppSnackbarManager()
    val constructed = mutableListOf<HitFactorViewModel>()
    val repositoryCalls = mutableListOf<String>()
    var recomposition by mutableIntStateOf(0)
    val routes = MutableSharedFlow<androidx.navigation3.runtime.NavKey>(extraBufferCapacity = 8)
    val resolver: MainActivityViewModel
    val events: Flow<androidx.navigation3.runtime.NavKey>
    val viewModelFactory: MetroViewModelFactory
    lateinit var controller: ActivityController<HitFactorReentryActivity>
    val activity get() = controller.get()
    private val repo = object : ShotTimerRepository {
        override fun getSessionsStream(): Flow<List<ShotTimerSession>> {
            repositoryCalls += "getSessionsStream"
            return MutableStateFlow(listOf(session("savedA", 12340, 6), session("savedB", 2500, 4)))
        }
        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> {
            repositoryCalls += "getSessionByIdStream:$sessionId"; error("H04 must not load by ID")
        }
        override fun getLatestDraftStream(): Flow<ShotTimerSession?> { repositoryCalls += "getLatestDraftStream"; error("unused") }
        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = error("unused")
        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = error("unused")
        override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> = error("unused")
        override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> = error("unused")
    }
    init {
        Locale.setDefault(Locale.US)
        Dispatchers.setMain(dispatcher)
        target = TargetCallerVmFixture(scheduler)
        resolver = MainActivityViewModel(MainActivityUseCases(ObserveUserSettingsUseCase(target.settings)))
        events = merge(routes, resolver.deepLinkEvents)
        val timerCases = ShotTimerUseCases(
            SaveShotTimerSessionUseCase(repo), SaveShotTimerDraftUseCase(repo), ClearShotTimerDraftUseCase(repo),
            ObserveLatestShotTimerDraftUseCase(repo), CalculateShotSplitsUseCase(),
            SelectActiveProfileUseCase(target.repo, target.settings, target.active), GetShootingProfilesUseCase(target.repo),
            ObserveActiveProfileUseCase(target.repo), ObserveUserSettingsUseCase(target.settings),
            ObserveShotTimerSessionsUseCase(repo), DeleteShotTimerSessionUseCase(repo)
        )
        val hitFactorUseCases = HitFactorUseCases(CalculateHitFactorUseCase(), CalculateTacticalBreakEvenUseCase())
        viewModelFactory = object : MetroViewModelFactory() {
            override val viewModelProviders: Map<KClass<out androidx.lifecycle.ViewModel>, () -> androidx.lifecycle.ViewModel> =
                mapOf(
                    HitFactorViewModel::class to {
                        HitFactorViewModel(hitFactorUseCases).also { constructed += it; trace("constructedVM=${System.identityHashCode(it)}") }
                    },
                    ShotTimerHistoryViewModel::class to { ShotTimerHistoryViewModel(timerCases, snackbar) }
                )
            override val assistedFactoryProviders: Map<KClass<out androidx.lifecycle.ViewModel>, () -> ViewModelAssistedFactory> =
                emptyMap()
            override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory> =
                emptyMap()
        }
    }
    fun trace(message: String) { println("H04_TRACE $message") }
    fun mount() {
        HitFactorReentryActivity.current = this
        controller = Robolectric.buildActivity(HitFactorReentryActivity::class.java).setup()
        settle()
    }
    fun settle() {
        repeat(4) {
            shadowOf(Looper.getMainLooper()).idle()
            scheduler.runCurrent()
            rule.mainClock.advanceTimeBy(500)
            rule.waitForIdle()
        }
    }
    /** Identify the owner through the rendered callback, independently of key design. */
    fun currentOwner(): HitFactorViewModel {
        settle()
        val before = rule.runOnIdle { constructed.associateWith { it.uiState.value as HitFactorUiState.Ready } }
        check(before.isNotEmpty()) { "FIXTURE_NOT_REACHED: no Ready owner" }
        rule.onNode(hasContentDescription("Increase C Zone", substring = true)).performScrollTo().performClick()
        settle()
        val after = rule.runOnIdle { constructed.associateWith { it.uiState.value as HitFactorUiState.Ready } }
        assertEquals("FIXTURE_NOT_REACHED: probe constructs no owner", before.keys, after.keys)
        val changed = before.keys.filter { before[it] != after[it] }
        assertEquals("FIXTURE_NOT_REACHED: exactly one callback owner", 1, changed.size)
        val owner = changed.single()
        val prior = before.getValue(owner)
        val updated = after.getValue(owner)
        assertEquals(prior.score.cHits + 1, updated.score.cHits)
        assertEquals(prior.score, updated.score.copy(cHits = prior.score.cHits))
        assertEquals(prior, updated.copy(score = prior.score, tacticalAnalysis = prior.tacticalAnalysis))
        before.keys.filter { it !== owner }.forEach { assertEquals(before[it], after[it]) }
        val keys = rule.runOnIdle { activity.viewModelStore.keys().filter { activity.viewModelStore[it] === owner } }
        assertEquals("FIXTURE_NOT_REACHED: Activity store membership", 1, keys.size)
        trace("observedOwner=${System.identityHashCode(owner)} activity=${System.identityHashCode(activity)} store=${System.identityHashCode(activity.viewModelStore)} actualKey=${keys.single()} peers=${before.keys.map { System.identityHashCode(it) }}")
        rule.onNode(hasContentDescription("Decrease C Zone", substring = true)).performScrollTo().performClick()
        settle()
        val restored = rule.runOnIdle { constructed.associateWith { it.uiState.value as HitFactorUiState.Ready } }
        assertEquals("FIXTURE_NOT_REACHED: restore all complete Ready states", before, restored)
        return owner
    }
    fun state(): HitFactorUiState.Ready {
        val owner = currentOwner()
        val ready = rule.runOnIdle { owner.uiState.value as HitFactorUiState.Ready }
        trace("vm=${System.identityHashCode(owner)} state=$ready repository=$repositoryCalls")
        return ready
    }
    fun semantics(label: String) { trace("render[$label]\n${rule.onRoot(useUnmergedTree = true).printToString()}") }
    fun route(time: Double = 12.34, count: Int = 6, id: String? = "savedA") {
        val dest = AppDestinations.HitFactor(time, count, id)
        trace("route=$dest rawBits=${time.toRawBits()} idIsNull=${id == null}")
        rule.runOnIdle { check(routes.tryEmit(dest)) }; settle()
    }
    fun exit() { rule.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }; settle() }
    fun history(id: String) {
        val card = hasTestTag("session_card_$id")
        val button = hasText("Calculate Hit Factor") and hasAnyAncestor(card)
        rule.onNode(card).performScrollTo()
        if (rule.onAllNodes(button).fetchSemanticsNodes().isEmpty()) {
            rule.onNode(card).performClick(); settle()
        }
        semantics("expanded-$id")
        rule.onAllNodes(button).assertCountEquals(1)
        rule.onNode(button).assertIsEnabled().performScrollTo().performClick()
        trace("actualHistoryDescendantClick=$id")
        settle()
    }
    fun edit(raw: String = "7.00", major: Boolean = true) {
        rule.onNode(hasSetTextAction()).performScrollTo().performTextReplacement(raw)
        settle()
        val label = if (state().score.powerFactor == ScoringPowerFactor.MINOR) "Increase C Zone (3 pts) count" else "Increase C Zone (4 pts) count"
        rule.onNodeWithContentDescription(label).performScrollTo().performClick(); settle()
        if (major) { rule.onNodeWithText("Major (5/4/2)").performScrollTo().performClick(); settle() }
    }
    fun assertFresh(time: Double, count: Int, id: String?, raw: String, timer: Double? = time) {
        val s = state(); semantics("fresh-expected-$id")
        assertEquals("transfer session", id, s.sessionId)
        assertEquals(count, s.initialShotsCount); assertEquals(timer, s.initialTimerSeconds)
        assertEquals(raw, s.rawTimeString); assertEquals(ScoringPowerFactor.MINOR, s.score.powerFactor)
        assertEquals(count, s.score.aHits)
        assertEquals(listOf(0,0,0,0,0), listOf(s.score.cHits,s.score.dHits,s.score.misses,s.score.noShoots,s.score.procedurals))
        assertEquals(time, s.score.stageTimeSeconds, 0.0); assertFalse(s.isTacticalExpanded)
    }
    fun assertB() {
        assertFresh(2.5,4,"savedB","2.50")
        val s = state(); assertEquals(20,s.score.rawPoints); assertEquals(8.0,s.score.hitFactor,0.0)
        val t = checkNotNull(s.tacticalAnalysis)
        assertEquals(8.0,t.hitFactor,0.0); assertEquals(ScoringPowerFactor.MINOR,t.powerFactor)
        assertEquals(.25,t.cToABreakEvenSeconds,0.0); assertEquals(1.875,t.missMakeupBreakEvenSeconds,0.0)
        assertEquals(0,t.majorVsMinorDeltaPoints); assertEquals(0.0,t.majorVsMinorDeltaHitFactor,0.0)
        rule.onNodeWithText("8.0000").assertExists()
        rule.onNodeWithText("20 / 20 pts",substring=true).assertExists()
        rule.onNodeWithText("2.50s",substring=true).assertExists()
        rule.onNode(hasSetTextAction()).assertTextContains("2.50")
    }
    fun assertEditedA() {
        val s=state(); assertEquals("savedA",s.sessionId); assertEquals(6,s.initialShotsCount)
        assertEquals(12.34,s.initialTimerSeconds!!,0.0); assertEquals("7.00",s.rawTimeString)
        assertEquals(6,s.score.aHits); assertEquals(1,s.score.cHits); assertEquals(ScoringPowerFactor.MAJOR,s.score.powerFactor)
        assertEquals(34,s.score.rawPoints); assertEquals(7.0,s.score.stageTimeSeconds,0.0)
        assertEquals(34.0/7.0,s.score.hitFactor,1e-12)
    }
    fun close() {
        if (::controller.isInitialized) { controller.pause().stop().destroy(); scheduler.runCurrent() }
        trace("finalRepository=$repositoryCalls constructed=${constructed.map { System.identityHashCode(it) }}")
        target.close(); Dispatchers.resetMain(); Locale.setDefault(oldLocale)
        HitFactorReentryActivity.current = null
    }
    private fun session(id:String,time:Long,count:Int) = ShotTimerSession(id,id,1000,time,count,100,100,100,100)
}
