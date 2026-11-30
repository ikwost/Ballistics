package com.eli.ballisticspec.di

import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository

import org.koin.android.ext.koin.androidContext
import io.mockk.*
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.MainActivityViewModel
import com.eli.ballisticspec.BallisticSpecApplication
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorViewModel
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.StageCountdownClock
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementViewModel
import com.eli.ballisticspec.shottimer.ui.ShotTimerViewModel
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryViewModel
import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.favorites.AddEditProfileViewModel
import com.eli.ballisticspec.ui.favorites.FavoritesViewModel
import com.eli.ballisticspec.ui.settings.SettingsViewModel
import com.eli.ballisticspec.ui.target.TargetAnalysisViewModel
import kotlin.coroutines.ContinuationInterceptor
import kotlin.reflect.KClass
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.Koin
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.context.GlobalContext
import org.koin.core.qualifier.named
import org.koin.viewmodel.resolveViewModel
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = BallisticSpecApplication::class)
@LooperMode(LooperMode.Mode.PAUSED)
@OptIn(KoinInternalApi::class)
class AppModuleRuntimeGraphTest {

    @Test
    fun application_graph_resolves_roots_with_real_owner_saved_state_and_binding_lifetimes() {
        val application = ApplicationProvider.getApplicationContext<BallisticSpecApplication>()
        // BallisticSpecApplication owns startup and its asynchronous warmup; retain that graph.
        val koin = GlobalContext.get()
        val owners = mutableListOf<ActivityController<ComponentActivity>>()
        var applicationScope: CoroutineScope? = null
        try {
            assertSame(application, koin.get<Context>())
            assertSame(Dispatchers.IO, koin.get<CoroutineDispatcher>())
            assertSame(Dispatchers.IO, koin.get<CoroutineDispatcher>(named("IoDispatcher")))
            assertSame(Dispatchers.Default, koin.get<CoroutineDispatcher>(named("DefaultDispatcher")))

            val scope = koin.get<CoroutineScope>(named("ApplicationScope"))
            applicationScope = scope
            assertSame(scope, koin.get<CoroutineScope>(named("ApplicationScope")))
            val job = scope.coroutineContext[Job]
            assertNotNull(job)
            assertTrue("ApplicationScope Job must be active", job!!.isActive)
            assertSame(Dispatchers.IO, scope.coroutineContext[ContinuationInterceptor])

            val sensor = koin.get<com.eli.ballisticspec.domain.sensor.DeviceSensorRepository>()
            assertEquals("com.eli.ballisticspec.data.sensor.AndroidDeviceSensorDataSource", sensor.javaClass.name)
            assertSame(sensor, koin.get<com.eli.ballisticspec.domain.sensor.DeviceSensorRepository>())
            val weather = koin.get<com.eli.ballisticspec.domain.repository.WeatherRepository>()
            assertEquals("com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource", weather.javaClass.name)
            assertSame(weather, koin.get<com.eli.ballisticspec.domain.repository.WeatherRepository>())
            val ble = koin.get<com.eli.ballisticspec.domain.ble.BlePeripheralRepository>()
            assertEquals("com.eli.ballisticspec.data.ble.AndroidBlePeripheralDataSource", ble.javaClass.name)
            assertSame(ble, koin.get<com.eli.ballisticspec.domain.ble.BlePeripheralRepository>())
            val externalScope = ble.javaClass.getDeclaredField("externalScope").apply { isAccessible = true }
            assertSame(scope, externalScope.get(ble))
            val firstAcquisition = koin.get<com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository>()
            val secondAcquisition = koin.get<com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository>()
            assertEquals("com.eli.ballisticspec.data.repository.AndroidImageAcquisitionRepository", firstAcquisition.javaClass.name)
            assertNotSame(firstAcquisition, secondAcquisition)
            val helperField = firstAcquisition.javaClass.getDeclaredField("imageFileHelper").apply { isAccessible = true }
            val firstHelper = helperField.get(firstAcquisition)
            val secondHelper = helperField.get(secondAcquisition)
            assertNotSame(firstHelper, secondHelper)
            val helperDispatcher = firstHelper.javaClass.getDeclaredField("ioDispatcher").apply { isAccessible = true }
            assertSame(koin.get<CoroutineDispatcher>(named("IoDispatcher")), helperDispatcher.get(firstHelper))
            assertSame(koin.get<CoroutineDispatcher>(named("IoDispatcher")), helperDispatcher.get(secondHelper))

            fun owner(sensitivity: String): ComponentActivity {
                val intent = Intent(application, ComponentActivity::class.java).putExtra(
                    "shot_timer_config", "{\"sensitivityThreshold\":$sensitivity}"
                )
                // Intent defaults must exist before ComponentActivity creates its SavedState owner.
                val controller = Robolectric.buildActivity(ComponentActivity::class.java, intent)
                owners += controller
                return controller.setup().get()
            }

            val firstOwner = owner("0.37")
            val roots = listOf(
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
                MatchManagementViewModel::class
            )
            val instances = roots.associateWith { type ->
                val key = "runtime-graph:${type.qualifiedName}"
                val first = resolve(koin, firstOwner, type, key)
                assertSame(type.qualifiedName, first, resolve(koin, firstOwner, type, key))
                first
            }
            assertEquals(11, instances.size)

            val countdownClock = koin.get<StageCountdownClock>()
            assertSame(countdownClock, koin.get<StageCountdownClock>())
            assertEquals("com.eli.ballisticspec.feature.sniper.ui.AndroidStageCountdownClock", countdownClock.javaClass.name)
            val beforeClockRead = android.os.SystemClock.elapsedRealtime()
            val countdownNow = countdownClock.elapsedRealtimeMillis()
            val afterClockRead = android.os.SystemClock.elapsedRealtime()
            assertTrue("Countdown adapter uses Android elapsed realtime", countdownNow in beforeClockRead..afterClockRead)
            val sniper = instances.getValue(SniperViewModel::class) as SniperViewModel
            val injectedClock = SniperViewModel::class.java.getDeclaredField("stageCountdownClock")
            injectedClock.isAccessible = true
            assertSame("Real root receives singleton countdown clock", countdownClock, injectedClock.get(sniper))
            val injectedMessages = SniperViewModel::class.java.getDeclaredField("appSnackbarManager")
            injectedMessages.isAccessible = true
            assertSame("Sniper failures reach the root snackbar queue",
                koin.get<com.eli.ballisticspec.core.ui.AppSnackbarManager>(), injectedMessages.get(sniper))

            val timer = instances.getValue(ShotTimerViewModel::class) as ShotTimerViewModel
            val timerKey = "runtime-graph:${ShotTimerViewModel::class.qualifiedName}"
            assertSensitivity(timer, 0.37f)
            val differentKeyTimer = resolve(koin, firstOwner, ShotTimerViewModel::class, "$timerKey:other")
            assertNotSame(timer, differentKeyTimer)
            assertSensitivity(differentKeyTimer, 0.37f)

            val secondOwner = owner("0.61")
            val secondOwnerTimer = resolve(koin, secondOwner, ShotTimerViewModel::class, timerKey)
            assertNotSame(timer, secondOwnerTimer)
            assertNotSame(differentKeyTimer, secondOwnerTimer)
            assertSame(secondOwnerTimer, resolve(koin, secondOwner, ShotTimerViewModel::class, timerKey))
            assertSensitivity(secondOwnerTimer, 0.61f)
            assertSensitivity(timer, 0.37f)
            assertSensitivity(differentKeyTimer, 0.37f)

            assertFactoryDispatcher {
                koin.get<CalculateSniperSolutionUseCase>()
            }
            assertFactoryDispatcher {
                koin.get<SimulateWezHitProbabilityUseCase>()
            }
            assertFactoryDispatcher {
                koin.get<ValidateTrajectoryTruingUseCase>()
            }
            println("runtime graph: 11 roots retained per owner/key; timer keys/owners isolated; " +
                "SavedState config 0.37/0.61; dispatcher/scope bindings; 3 Default-dispatched factories")
        } finally {
            // Cleanup starts after assertions. Do not close the DB shared with unjoinable warmup.
            try {
                owners.asReversed().forEach { it.pause().stop().destroy() }
            } finally {
                applicationScope?.cancel()
                GlobalContext.stopKoin()
            }
        }
    }

    @Test
    fun resolving_real_repositories_does_not_activate_sensor_ble_or_network_work() {
        // Actual appModule definitions and repositories; external services are guarded fixtures.
        val application = ApplicationProvider.getApplicationContext<BallisticSpecApplication>()
        val sensors = mockk<android.hardware.SensorManager>(relaxed = true)
        val bluetooth = mockk<android.bluetooth.BluetoothManager>()
        val adapter = mockk<android.bluetooth.BluetoothAdapter>()
        every { bluetooth.adapter } returns adapter
        every { adapter.bluetoothLeScanner } throws AssertionError("Resolution must not request a BLE scanner")
        val context = object : android.content.ContextWrapper(application) {
            override fun getSystemService(name: String): Any? = when (name) {
                Context.SENSOR_SERVICE -> sensors
                Context.BLUETOOTH_SERVICE -> bluetooth
                else -> super.getSystemService(name)
            }
        }
        val previousProxy = java.net.ProxySelector.getDefault()
        val networkAttempts = java.util.concurrent.atomic.AtomicInteger()
        java.net.ProxySelector.setDefault(object : java.net.ProxySelector() {
            override fun select(uri: java.net.URI): List<java.net.Proxy> {
                networkAttempts.incrementAndGet()
                throw AssertionError("Resolution must not fetch weather: $uri")
            }
            override fun connectFailed(uri: java.net.URI, address: java.net.SocketAddress, error: java.io.IOException) = Unit
        })
        val graph = org.koin.dsl.koinApplication {
            androidContext(context)
            modules(com.eli.ballisticspec.appModule)
        }
        var scope: CoroutineScope? = null
        try {
            verify { sensors wasNot Called }
            verify(exactly = 0) { bluetooth.adapter }
            scope = graph.koin.get(named("ApplicationScope"))
            val scopeJob = requireNotNull(scope.coroutineContext[Job])
            assertTrue(scopeJob.children.none())
            val appearance = graph.koin.get<AppearancePreferencesRepository>()
            assertSame(appearance, graph.koin.get<AppearancePreferencesRepository>())
            assertEquals("com.eli.ballisticspec.data.repository.AndroidAppearancePreferencesRepository",
                appearance.javaClass.name)
            graph.koin.get<com.eli.ballisticspec.domain.sensor.DeviceSensorRepository>()
            graph.koin.get<com.eli.ballisticspec.domain.repository.WeatherRepository>()
            val ble = graph.koin.get<com.eli.ballisticspec.domain.ble.BlePeripheralRepository>()
            graph.koin.get<com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository>()
            graph.koin.get<com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository>()
            verify { sensors wasNot Called }
            verify(exactly = 1) { bluetooth.adapter }
            verify(exactly = 0) { adapter.bluetoothLeScanner }
            assertEquals(com.eli.ballisticspec.domain.ble.BleConnectionState.DISCONNECTED, ble.connectionState.value)
            assertEquals(null, ble.liveData.value)
            assertTrue("Resolution must not launch ApplicationScope work", scopeJob.children.none())
            assertEquals("Resolution must not fetch weather", 0, networkAttempts.get())
        } finally {
            scope?.cancel()
            graph.close()
            java.net.ProxySelector.setDefault(previousProxy)
            // Each Robolectric method creates a new application; do not retain this method's global graph.
            GlobalContext.getOrNull()?.get<CoroutineScope>(named("ApplicationScope"))?.cancel()
            GlobalContext.stopKoin()
        }
    }

    private fun assertSensitivity(timer: ShotTimerViewModel, expected: Float) {
        // uiState has its own initial value until collection; inspect restored config directly.
        assertEquals(expected, timer.configManager.config.sensitivityThreshold, 0f)
        assertEquals(expected, timer.configManager.configFlow.value.sensitivityThreshold, 0f)
    }

    private fun assertFactoryDispatcher(resolve: () -> Any) {
        val first = resolve()
        val second = resolve()
        assertNotSame(first.javaClass.simpleName, first, second)
        for (instance in listOf(first, second)) {
            // This single constructor field has no observable value without running calculations.
            val dispatcher = instance.javaClass.getDeclaredField("defaultDispatcher")
            dispatcher.isAccessible = true
            assertSame(instance.javaClass.simpleName, Dispatchers.Default, dispatcher.get(instance))
        }
    }

    private fun <T : ViewModel> resolve(
        koin: Koin,
        owner: ComponentActivity,
        type: KClass<T>,
        key: String
    ): T = resolveViewModel(
        vmClass = type,
        viewModelStore = owner.viewModelStore,
        key = key,
        extras = owner.defaultViewModelCreationExtras,
        scope = koin.scopeRegistry.rootScope
    )
}
