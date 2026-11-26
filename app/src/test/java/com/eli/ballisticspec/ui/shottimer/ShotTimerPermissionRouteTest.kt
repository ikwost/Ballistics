package com.eli.ballisticspec.ui.shottimer

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.core.app.ActivityOptionsCompat
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import com.eli.ballisticspec.shottimer.ui.*
import com.eli.ballisticspec.shottimer.ui.state.ShotTimerServiceCoordinator
import io.mockk.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Invokes the actual route and its registered Android result callback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-xhdpi")
class ShotTimerPermissionRouteTest {
    @get:Rule val compose = createComposeRule()
    private val restoration = StateRestorationTester(compose)
    private val registry = PermissionRegistry()
    private val vm = mockk<ShotTimerViewModel>(relaxed = true)
    private val bridge = mockk<ShotTimerServiceCoordinator>(relaxed = true)
    private val controller = mockk<ShotTimerController>(relaxed = true)
    private val messages = AppSnackbarManager()
    private lateinit var context: PermissionContext
    private var bound = true
    private var showRationale = false
    private var mounted by mutableStateOf(true)
    private var recomposition by mutableStateOf(0)
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }
    private val actions = mutableListOf<ShotTimerUiAction>()

    @Before fun setup() {
        mockkStatic(ActivityCompat::class)
        every { ActivityCompat.shouldShowRequestPermissionRationale(any(), any()) } answers { showRationale }
        every { vm.uiState } returns MutableStateFlow(state())
        every { vm.liveRmsFlow } returns MutableStateFlow(0f)
        every { vm.serviceCoordinator } returns bridge
        every { bridge.timerController } answers { if (bound) controller else null }
        every { vm.onAction(any()) } answers { actions += firstArg<ShotTimerUiAction>() }
        restoration.setContent {
            val base = LocalContext.current
            val wrapped = remember(base) { PermissionContext(base).also { context = it } }
            recomposition
            CompositionLocalProvider(LocalContext provides wrapped, LocalActivityResultRegistryOwner provides registry, LocalLifecycleOwner provides owner) {
                if (mounted) MaterialTheme { ShotTimerRoute({}, {}, viewModel = vm, appSnackbarManager = messages) }
            }
        }
    }

    @After fun teardown() { unmockkAll() }

    @Test fun notificationOnlyDenialUsesCurrentMicrophoneGrant() {
        compose.onNodeWithContentDescription("START").performClick()
        compose.runOnIdle {
            val launch = registry.launches.single()
            assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), (launch.input as Array<*>).toList())
            registry.dispatchResult(launch.code, mapOf(Manifest.permission.POST_NOTIFICATIONS to false))
        }
        compose.runOnIdle {
            assertEquals("notification denial cannot veto authorized microphone start", listOf(ShotTimerUiAction.StartTimer), actions)
            assertEquals(1, context.foregroundStarts)
            assertTrue(messages.messages.value.isEmpty())
        }
    }

    @Test fun notificationOnlyAllowedUsesCurrentMicrophoneGrant() {
        start()
        result(mapOf(Manifest.permission.POST_NOTIFICATIONS to true))
        assertStarted()
    }

    @Test fun notificationOnlyEmptyResultUsesCurrentMicrophoneGrant() {
        start(); result(emptyMap()); assertStarted()
    }

    @Test fun notificationsAreNotSolicitedAgainOnNextStart() {
        start(); result(mapOf(Manifest.permission.POST_NOTIFICATIONS to false))
        start()
        compose.runOnIdle { assertEquals(1, registry.launches.size); assertEquals(2, context.foregroundStarts) }
    }

    @Test fun alreadyGrantedPermissionsStartWithoutRequest() {
        compose.runOnIdle { context.notifications = true }
        start(); assertStarted()
        compose.runOnIdle { assertTrue(registry.launches.isEmpty()) }
    }

    @Test fun initialDeniedMicrophoneRequestsWithNoSettingsTrapAndGrantStarts() {
        compose.runOnIdle { context.microphone = false }
        start()
        compose.runOnIdle {
            assertEquals(listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS), (registry.launches.single().input as Array<*>).toList())
            context.microphone = true
        }
        result(mapOf(Manifest.permission.RECORD_AUDIO to true, Manifest.permission.POST_NOTIFICATIONS to false))
        assertStarted()
    }

    @Test fun ordinaryDenialShowsFeedbackThenRationaleCancelStartsNothing() {
        compose.runOnIdle { context.microphone = false }
        start()
        compose.runOnIdle { showRationale = true }
        result(mapOf(Manifest.permission.RECORD_AUDIO to false))
        start()
        compose.onNodeWithText(text(R.string.shot_timer_permission_rationale)).assertExists()
        compose.onNodeWithText(text(R.string.btn_cancel)).performClick()
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts); assertEquals(1, registry.launches.size) }
        assertMessage(AppSnackbar.ShotTimer.MicPermissionRequired)
    }

    @Test fun rationaleContinueRequestsPermissionAndGrantStarts() {
        compose.runOnIdle { context.microphone = false; showRationale = true }
        start()
        compose.onNodeWithText(text(R.string.btn_continue)).performClick()
        compose.runOnIdle { context.microphone = true }
        result(mapOf(Manifest.permission.RECORD_AUDIO to true))
        assertStarted()
    }

    @Test fun repeatedDenialOffersExplicitSettingsAndReturnRequiresNewAction() {
        blockMicrophone()
        compose.onNodeWithText(text(R.string.shot_timer_permission_settings)).assertExists()
        compose.runOnIdle { assertNull(context.settingsIntent) }
        compose.onNodeWithText(text(R.string.shot_timer_permission_open_settings)).performClick()
        compose.runOnIdle {
            assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, context.settingsIntent?.action)
            assertEquals("package:${context.packageName}", context.settingsIntent?.dataString)
            owner.lifecycle.currentState = Lifecycle.State.CREATED
            context.microphone = true
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
        }
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts) }
        start(); assertStarted()
    }

    @Test fun settingsUnavailableShowsFeedbackAndKeepsRouteUsable() {
        blockMicrophone()
        compose.runOnIdle { context.settingsUnavailable = true }
        compose.onNodeWithText(text(R.string.shot_timer_permission_open_settings)).performClick()
        assertMessage(AppSnackbar.ShotTimer.MicPermissionRequired)
        start()
        compose.onNodeWithText(text(R.string.shot_timer_permission_settings)).assertExists()
        compose.runOnIdle { assertTrue(actions.isEmpty()) }
    }

    @Test fun emptyDeniedResultAllowsFreshRequest() {
        compose.runOnIdle { context.microphone = false }
        start(); result(emptyMap()); start()
        compose.runOnIdle { assertEquals(2, registry.launches.size); assertTrue(actions.isEmpty()) }
        compose.onNodeWithText(text(R.string.shot_timer_permission_settings)).assertDoesNotExist()
    }

    @Test fun rapidTapsRecompositionAndDuplicateCallbackDispatchOnce() {
        start(); start()
        compose.runOnIdle { recomposition++ }
        result(mapOf(Manifest.permission.POST_NOTIFICATIONS to false))
        result(mapOf(Manifest.permission.POST_NOTIFICATIONS to false))
        assertStarted()
        compose.runOnIdle { assertEquals(1, registry.launches.size) }
    }

    @Test fun sensitivityUsesSamePermissionCallbackWithoutStartingTimer() {
        compose.runOnIdle { context.microphone = false }
        compose.onNodeWithText(text(R.string.shot_timer_chip_sens), substring = true).performClick()
        compose.runOnIdle {
            assertEquals(listOf(Manifest.permission.RECORD_AUDIO), (registry.launches.single().input as Array<*>).toList())
            context.microphone = true
        }
        result(mapOf(Manifest.permission.RECORD_AUDIO to true))
        compose.runOnIdle {
            assertTrue(ShotTimerUiAction.StartTimer !in actions)
            assertTrue(ShotTimerUiAction.StartSensitivityTest in actions)
            assertEquals(0, context.foregroundStarts)
        }
    }

    @Test fun disposedRequestCannotStartAfterLateCallback() {
        start()
        compose.runOnIdle { mounted = false }
        result(mapOf(Manifest.permission.POST_NOTIFICATIONS to false))
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts) }
    }

    @Test fun delayedBinderRechecksRevokedMicrophone() {
        compose.runOnIdle { bound = false; context.notifications = true }
        start()
        compose.runOnIdle { context.microphone = false; connect() }
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts) }
        assertMessage(AppSnackbar.ShotTimer.MicPermissionRequired)
    }

    @Test fun delayedBinderMayDispatchWhileStartedWithoutResumed() {
        compose.runOnIdle { bound = false; context.notifications = true }
        start()
        compose.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.STARTED; connect() }
        assertStarted()
    }

    @Test fun stoppedRouteDiscardsDelayedBinderStart() {
        compose.runOnIdle { bound = false; context.notifications = true }
        start()
        compose.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED; connect(); owner.lifecycle.currentState = Lifecycle.State.RESUMED; connect() }
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts) }
    }

    @Test fun disposedRouteDiscardsDelayedBinderWithoutForegroundService() {
        compose.runOnIdle { bound = false; context.notifications = true }
        start()
        lateinit var oldConnection: ServiceConnection
        compose.runOnIdle { oldConnection = context.connection!!; mounted = false }
        compose.runOnIdle {
            val binder = object : android.os.Binder(), ShotTimerController by controller {}
            oldConnection.onServiceConnected(ComponentName(context.packageName, "Timer"), binder)
            assertTrue(actions.isEmpty())
            assertEquals(0, context.foregroundStarts)
        }
    }

    @Test fun synchronousForegroundFailureClearsPendingStartAndReportsStartFailure() {
        compose.runOnIdle { bound = false; context.notifications = true; context.startFailure = IllegalStateException("private platform details") }
        start()
        compose.runOnIdle { connect(); assertTrue(actions.isEmpty()) }
        assertMessage(AppSnackbar.ShotTimer.RecordingStartFailed)
    }

    @Test fun securityFailureWithMicrophoneGrantIsNotPermissionDenial() {
        compose.runOnIdle { context.notifications = true; context.startFailure = SecurityException("other service policy") }
        start()
        assertMessage(AppSnackbar.ShotTimer.RecordingStartFailed)
    }

    @Test fun restoredPendingRequestCannotAutomaticallyStart() {
        start()
        restoration.emulateSavedInstanceStateRestore()
        result(mapOf(Manifest.permission.POST_NOTIFICATIONS to false))
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts) }
        start(); assertStarted()
    }

    @Test fun restoredDenialHintOffersRecoveryFromFreshSensitivityAction() {
        blockMicrophone()
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { context.microphone = false }
        compose.onNodeWithText(text(R.string.shot_timer_permission_settings)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.shot_timer_chip_sens), substring = true).performClick()
        compose.onNodeWithText(text(R.string.shot_timer_permission_settings)).assertExists()
        compose.runOnIdle { assertEquals(1, registry.launches.size); assertTrue(actions.isEmpty()) }
    }

    @Test fun controllerDispatchFailureReportsStartFailure() {
        compose.runOnIdle {
            context.notifications = true
            every { vm.onAction(ShotTimerUiAction.StartTimer) } throws SecurityException("non microphone restriction")
        }
        start()
        assertMessage(AppSnackbar.ShotTimer.RecordingStartFailed)
    }

    @Test fun callbackMapCannotOverrideActualRevokedMicrophone() {
        start()
        compose.runOnIdle { context.microphone = false }
        result(mapOf(Manifest.permission.RECORD_AUDIO to true, Manifest.permission.POST_NOTIFICATIONS to true))
        compose.runOnIdle { assertTrue(actions.isEmpty()); assertEquals(0, context.foregroundStarts) }
        assertMessage(AppSnackbar.ShotTimer.MicPermissionRequired)
    }

    @Test fun falseBindingReportsFailureOnStartAndNeverUnbindsUnregisteredConnection() {
        remountWithFailedBinding(false)
        compose.runOnIdle { assertTrue(messages.messages.value.isEmpty()) }
        start(); start()
        assertMessage(AppSnackbar.ShotTimer.RecordingStartFailed)
        val previousUnbinds = context.unbinds
        compose.runOnIdle { mounted = false }
        compose.runOnIdle {
            assertEquals(previousUnbinds, context.unbinds)
            assertTrue(actions.isEmpty())
            assertEquals(0, context.foregroundStarts)
        }
    }

    @Test fun synchronousBindingSecurityFailureIsReportedOnlyOnExplicitStart() {
        remountWithFailedBinding(true)
        compose.runOnIdle { assertTrue(messages.messages.value.isEmpty()) }
        start()
        assertMessage(AppSnackbar.ShotTimer.RecordingStartFailed)
        compose.runOnIdle { assertEquals(0, context.foregroundStarts); assertTrue(actions.isEmpty()) }
    }

    @Test fun onStopStopsActiveSensitivityMonitoringAndDismissesDialog() {
        compose.onNodeWithText(text(R.string.shot_timer_chip_sens), substring = true).performClick()
        compose.onNodeWithText(text(R.string.shot_timer_dialog_mic_title)).assertIsDisplayed()
        compose.runOnIdle {
            assertTrue(ShotTimerUiAction.StartSensitivityTest in actions)
            owner.lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        compose.onNodeWithText(text(R.string.shot_timer_dialog_mic_title)).assertDoesNotExist()
        compose.runOnIdle {
            assertTrue(ShotTimerUiAction.StopSensitivityTest in actions)
        }
    }

    @Test fun delayedBinderDispatchesPendingSensitivityTest() {
        compose.runOnIdle { bound = false }
        compose.onNodeWithText(text(R.string.shot_timer_chip_sens), substring = true).performClick()
        compose.runOnIdle {
            assertTrue(ShotTimerUiAction.StartSensitivityTest !in actions)
            bound = true
            connect()
        }
        compose.runOnIdle {
            assertTrue(ShotTimerUiAction.StartSensitivityTest in actions)
        }
    }

    @Test fun nonControllerBinderClearsPendingStart() {
        compose.runOnIdle { bound = false; context.notifications = true }
        start()
        compose.runOnIdle {
            context.connection?.onServiceConnected(ComponentName(context.packageName, "Timer"), android.os.Binder())
            bound = true
            connect()
        }
        compose.runOnIdle {
            assertTrue(actions.isEmpty())
            assertEquals(0, context.foregroundStarts)
        }
    }

    private fun remountWithFailedBinding(throws: Boolean) {
        compose.runOnIdle { mounted = false }
        compose.runOnIdle {
            context.bindSucceeds = false
            context.notifications = true
            if (throws) context.bindFailure = SecurityException("binding restriction")
            mounted = true
        }
    }

    private fun start() { compose.onNodeWithContentDescription("START").performClick() }
    private fun text(id: Int) = context.getString(id)
    private fun result(value: Map<String, Boolean>) { compose.runOnIdle { registry.dispatchResult(registry.launches.last().code, value) } }
    private fun assertStarted() { compose.runOnIdle { assertEquals(listOf(ShotTimerUiAction.StartTimer), actions); assertEquals(1, context.foregroundStarts) } }
    private fun assertMessage(expected: com.eli.ballisticspec.core.ui.UiSnackbar) { compose.runOnIdle { assertEquals(listOf(expected), messages.messages.value.map { it.snackbar }) } }
    private fun blockMicrophone() {
        compose.runOnIdle { context.microphone = false }
        start(); result(mapOf(Manifest.permission.RECORD_AUDIO to false))
    }
    private fun connect() {
        val binder = object : android.os.Binder(), ShotTimerController by controller {}
        context.connection?.onServiceConnected(ComponentName(context.packageName, "Timer"), binder)
    }

    private class PermissionRegistry : ActivityResultRegistry(), ActivityResultRegistryOwner {
        data class Launch(val code: Int, val input: Any?)
        val launches = mutableListOf<Launch>()
        override val activityResultRegistry get() = this
        override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
            launches += Launch(requestCode, input)
        }
    }

    private class PermissionContext(base: Context) : ContextWrapper(base) {
        var microphone = true
        var notifications = false
        var foregroundStarts = 0
        var startFailure: RuntimeException? = null
        var settingsIntent: Intent? = null
        var settingsUnavailable = false
        var bindSucceeds = true
        var bindFailure: RuntimeException? = null
        var unbinds = 0
        var connection: ServiceConnection? = null
        override fun checkPermission(permission: String, pid: Int, uid: Int) = when (permission) {
            Manifest.permission.RECORD_AUDIO -> if (microphone) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
            Manifest.permission.POST_NOTIFICATIONS -> if (notifications) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
            else -> super.checkPermission(permission, pid, uid)
        }
        override fun checkSelfPermission(permission: String) = checkPermission(permission, 0, 0)
        override fun bindService(service: Intent, conn: ServiceConnection, flags: Int): Boolean { bindFailure?.let { throw it }; connection = if (bindSucceeds) conn else null; return bindSucceeds }
        override fun unbindService(conn: ServiceConnection) { unbinds++; connection = null }
        override fun startForegroundService(service: Intent): ComponentName { foregroundStarts++; startFailure?.let { throw it }; return ComponentName(packageName, "Timer") }
        override fun startActivity(intent: Intent) {
            if (settingsUnavailable) throw ActivityNotFoundException()
            settingsIntent = intent
        }
    }

    private fun state() = ShotTimerUiState.Ready(
        timerState = TimerState.Idle, activeProfile = null, displayRifleName = null,
        displayCaliberName = null, isCustomRifle = false, sensitivityThreshold = .8f,
        echoLockoutMs = 100, delayMode = StartDelayMode.RANDOM_1_3S, parTimeMillis = null,
        rangeEnvironment = RangeEnvironment.OUTDOOR_FAST, operatingMode = TimerOperatingMode.LIVE_FIRE,
        highVisHud = false, splits = persistentListOf(),
        metrics = CalculateShotSplitsUseCase.SplitMetrics(0, 0, 0, 0, 0)
    )
}
