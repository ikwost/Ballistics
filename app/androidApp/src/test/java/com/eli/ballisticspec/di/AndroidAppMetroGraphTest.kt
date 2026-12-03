package com.eli.ballisticspec.di

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.BallisticSpecApplication
import com.eli.ballisticspec.MainActivityViewModel
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorViewModel
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementViewModel
import com.eli.ballisticspec.shottimer.ui.ShotTimerViewModel
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryViewModel
import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.favorites.AddEditProfileViewModel
import com.eli.ballisticspec.ui.favorites.FavoritesViewModel
import com.eli.ballisticspec.ui.settings.SettingsViewModel
import com.eli.ballisticspec.ui.target.TargetAnalysisViewModel
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import kotlin.coroutines.ContinuationInterceptor
import kotlin.reflect.KClass

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class AndroidAppMetroGraphTest {
    @Before
    fun stopAnyApplicationKoin() {
        GlobalContext.getOrNull()?.getOrNull<kotlinx.coroutines.CoroutineScope>(
            org.koin.core.qualifier.named("ApplicationScope"),
        )?.cancel()
        GlobalContext.stopKoin()
    }

    @After
    fun ensureKoinStaysStopped() {
        GlobalContext.stopKoin()
    }

    @Test
    fun androidAppGraphResolvesAll11ViewModelsSavedStateHandleAndServiceDependenciesWithoutKoin() {
        assertNull("Koin must not be active during Metro graph test", GlobalContext.getOrNull())
        val application = ApplicationProvider.getApplicationContext<BallisticSpecApplication>()
        val isolatedContext: Context = ContextWrapper(application)
        val graph = createGraphFactory<AndroidAppGraph.Factory>().create(isolatedContext)
        val owners = mutableListOf<ActivityController<ComponentActivity>>()
        try {
            assertSame(Dispatchers.IO, graph.ioDispatcher)
            assertSame(Dispatchers.Default, graph.defaultDispatcher)
            assertSame(graph.applicationScope, graph.applicationScope)
            val job = graph.applicationScope.coroutineContext[Job]
            assertNotNull(job)
            assertTrue("ApplicationScope Job must be active", job!!.isActive)
            assertSame(Dispatchers.IO, graph.applicationScope.coroutineContext[ContinuationInterceptor])

            assertSame(graph.targetDatabase, graph.targetDatabase)
            assertSame(graph.targetRepository, graph.targetRepository)
            assertSame(graph.userSettingsRepository, graph.userSettingsRepository)
            assertNotSame(graph.imageAcquisitionRepository, graph.imageAcquisitionRepository)

            assertNotNull(graph.favoritesUseCases)
            assertNotNull(graph.settingsUseCases)
            assertNotNull(graph.ballisticUseCases)
            assertNotNull(graph.addEditProfileUseCases)
            assertNotNull(graph.targetUseCases)
            assertNotNull(graph.shotTimerRepository)
            assertNotNull(graph.calculateShotSplitsUseCase)
            assertEquals(
                "com.eli.ballisticspec.feature.sniper.ui.AndroidStageCountdownClock",
                graph.stageCountdownClock.javaClass.name,
            )

            fun owner(sensitivity: String): ComponentActivity {
                val intent = Intent(application, ComponentActivity::class.java).putExtra(
                    "shot_timer_config",
                    "{\"sensitivityThreshold\":$sensitivity}",
                )
                val controller = Robolectric.buildActivity(ComponentActivity::class.java, intent)
                owners += controller
                return controller.setup().get()
            }

            val firstOwner = owner("0.37")
            val roots: List<KClass<out ViewModel>> = listOf(
                MainActivityViewModel::class,
                TargetAnalysisViewModel::class,
                BallisticTableViewModel::class,
                FavoritesViewModel::class,
                AddEditProfileViewModel::class,
                SettingsViewModel::class,
                ShotTimerViewModel::class,
                ShotTimerHistoryViewModel::class,
                HitFactorViewModel::class,
                SniperViewModel::class,
                MatchManagementViewModel::class,
            )

            val instances = roots.associateWith { type ->
                val key = "metro-graph:${type.qualifiedName}"
                val first = resolve(graph, firstOwner, type, key)
                assertSame(type.qualifiedName, first, resolve(graph, firstOwner, type, key))
                first
            }
            assertEquals(11, instances.size)

            val sniper = instances.getValue(SniperViewModel::class) as SniperViewModel
            val injectedClock = SniperViewModel::class.java.getDeclaredField("stageCountdownClock")
                .apply { isAccessible = true }
            assertSame(graph.stageCountdownClock, injectedClock.get(sniper))
            val injectedMessages = SniperViewModel::class.java.getDeclaredField("appSnackbarManager")
                .apply { isAccessible = true }
            assertSame(graph.appSnackbarManager, injectedMessages.get(sniper))
            assertTrue(injectedMessages.get(sniper) is AppSnackbarManager)
            val injectedTargetRepo = SniperViewModel::class.java.getDeclaredField("targetRepository")
                .apply { isAccessible = true }
            assertSame(graph.targetRepository, injectedTargetRepo.get(sniper))

            val timer = instances.getValue(ShotTimerViewModel::class) as ShotTimerViewModel
            val timerKey = "metro-graph:${ShotTimerViewModel::class.qualifiedName}"
            assertSensitivity(timer, 0.37f)
            val differentKeyTimer = resolve(graph, firstOwner, ShotTimerViewModel::class, "$timerKey:other")
            assertNotSame(timer, differentKeyTimer)
            assertSensitivity(differentKeyTimer, 0.37f)

            val secondOwner = owner("0.61")
            val secondOwnerTimer = resolve(graph, secondOwner, ShotTimerViewModel::class, timerKey)
            assertNotSame(timer, secondOwnerTimer)
            assertNotSame(differentKeyTimer, secondOwnerTimer)
            assertSame(secondOwnerTimer, resolve(graph, secondOwner, ShotTimerViewModel::class, timerKey))
            assertSensitivity(secondOwnerTimer, 0.61f)
            assertSensitivity(timer, 0.37f)

            assertFactoryDispatcher { graph.calculateSniperSolutionUseCase }
            assertFactoryDispatcher { graph.simulateWezHitProbabilityUseCase }
            assertFactoryDispatcher { graph.validateTrajectoryTruingUseCase }

            assertNull("Koin must still be absent", GlobalContext.getOrNull())
        } finally {
            try {
                owners.asReversed().forEach { it.pause().stop().destroy() }
            } finally {
                graph.applicationScope.cancel()
            }
        }
    }

    private fun <T : ViewModel> resolve(
        graph: AndroidAppGraph,
        owner: ComponentActivity,
        type: KClass<T>,
        key: String,
    ): T = ViewModelProvider.create(
        owner = owner,
        factory = graph.metroViewModelFactory,
        extras = owner.defaultViewModelCreationExtras,
    )[key, type]

    private fun assertSensitivity(timer: ShotTimerViewModel, expected: Float) {
        assertEquals(expected, timer.configManager.config.sensitivityThreshold, 0f)
        assertEquals(expected, timer.configManager.configFlow.value.sensitivityThreshold, 0f)
    }

    private fun assertFactoryDispatcher(resolve: () -> Any) {
        val first = resolve()
        val second = resolve()
        assertNotSame(first.javaClass.simpleName, first, second)
        for (instance in listOf(first, second)) {
            val dispatcher = instance.javaClass.getDeclaredField("defaultDispatcher")
                .apply { isAccessible = true }
            assertSame(instance.javaClass.simpleName, Dispatchers.Default, dispatcher.get(instance))
        }
    }
}
