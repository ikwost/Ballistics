package com.eli.ballisticspec.shottimer.service

import android.app.Application
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class TestShotTimerDependenciesApplication :
    Application(),
    ShotTimerServiceDependenciesProvider {
    val testDependencies = object : ShotTimerServiceDependencies {
        override val appSnackbarManager = AppSnackbarManager()
        override val shotTimerRepository: ShotTimerRepository = FakeShotTimerRepository()
        override val calculateShotSplitsUseCase = CalculateShotSplitsUseCase()
    }

    override val shotTimerServiceDependencies: ShotTimerServiceDependencies
        get() = testDependencies

    private class FakeShotTimerRepository : ShotTimerRepository {
        override fun getSessionsStream(): Flow<List<ShotTimerSession>> = flowOf(emptyList())
        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> = flowOf(null)
        override fun getLatestDraftStream(): Flow<ShotTimerSession?> = flowOf(null)
        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestShotTimerDependenciesApplication::class)
class ShotTimerServiceMetroDependenciesTest {
    private val scheduler = TestCoroutineScheduler()

    @Before
    fun setUp() {
        stopKoin()
        Dispatchers.setMain(StandardTestDispatcher(scheduler))
    }

    @After
    fun tearDown() {
        scheduler.runCurrent()
        Dispatchers.resetMain()
        stopKoin()
    }

    @Test
    fun shotTimerServiceResolvesDependenciesFromApplicationProviderWithoutKoin() {
        assertNull("Koin must not be started in this test", GlobalContext.getOrNull())
        val app = RuntimeEnvironment.getApplication() as TestShotTimerDependenciesApplication
        val controller = Robolectric.buildService(ShotTimerService::class.java).create()
        val service = controller.get()
        try {
            val snackbarField = ShotTimerService::class.java
                .getDeclaredField("snackbarManager\$delegate")
                .apply { isAccessible = true }
            val repoField = ShotTimerService::class.java
                .getDeclaredField("shotTimerRepository\$delegate")
                .apply { isAccessible = true }

            val resolvedSnackbar = (snackbarField.get(service) as Lazy<*>).value
            val resolvedRepo = (repoField.get(service) as Lazy<*>).value
            val resolvedSplits = service.calculateShotSplits

            assertSame(app.testDependencies.appSnackbarManager, resolvedSnackbar)
            assertSame(app.testDependencies.shotTimerRepository, resolvedRepo)
            assertSame(app.testDependencies.calculateShotSplitsUseCase, resolvedSplits)
            assertNull("Koin must still remain unstarted", GlobalContext.getOrNull())
        } finally {
            controller.destroy()
            scheduler.runCurrent()
        }
    }
}
