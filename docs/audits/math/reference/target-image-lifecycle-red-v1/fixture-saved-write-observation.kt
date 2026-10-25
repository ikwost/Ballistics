package com.eli.ballisticspec.ui.target

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.core.app.ActivityOptionsCompat
import com.eli.ballisticspec.ui.target.util.TargetImageLaunchersHolder
import com.eli.ballisticspec.ui.target.util.rememberTargetImageLaunchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.*
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.util.concurrent.CopyOnWriteArrayList
import io.mockk.*

/** Externally hosted activity; the real saved-instance/nonconfig recreation path owns retention. */
class TargetLifecycleActivity : ComponentActivity() {
    internal val controlled = LifecycleRegistry()
    internal var destroyedChangingConfigurations: Boolean? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getBundle("controlled.registry")?.let(controlled::onRestoreInstanceState)
        val fixture = checkNotNull(current)
        if (viewModelStore["target"] == null) viewModelStore.put("target", fixture.f.vm)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides controlled) {
                    if (fixture.visible) {
                        val holder = rememberTargetImageLaunchers(onAction = {
                            fixture.trace += "action:${it.javaClass.simpleName}:main=${Looper.myLooper() == Looper.getMainLooper()}"
                            fixture.f.vm.onAction(it)
                        }, appSnackbarManager = fixture.boundaries.app)
                        SideEffect { fixture.holder = holder }
                    }
                }
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBundle("controlled.registry", controlled.saved())
    }
    override fun onDestroy() {
        destroyedChangingConfigurations = isChangingConfigurations
        super.onDestroy()
    }
    companion object { internal var current: TargetImageLifecycleFixture? = null }
}

internal class LifecycleRegistry : ActivityResultRegistry(), ActivityResultRegistryOwner {
    data class Launch(val ordinal: Int, val code: Int, val contract: ActivityResultContract<*, *>, val input: Any?)
    val launches = CopyOnWriteArrayList<Launch>()
    val raw = CopyOnWriteArrayList<String>()
    var failPicker = false
    override val activityResultRegistry: ActivityResultRegistry get() = this
    override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
        check(Looper.myLooper() == Looper.getMainLooper())
        launches += Launch(launches.size + 1, requestCode, contract, input)
        if (failPicker && contract is androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia)
            throw IllegalStateException("controlled picker unavailable")
    }
    fun saved() = Bundle().also(::onSaveInstanceState)
    inline fun <reified C : ActivityResultContract<*, *>> latest() = launches.last { it.contract is C }
    fun deliver(launch: Launch, result: Int = Activity.RESULT_OK, data: Intent? = null) {
        check(Looper.myLooper() == Looper.getMainLooper())
        raw += "ordinal=${launch.ordinal}:code=${launch.code}:result=$result:data=${data?.data}:clip=${data?.clipData}"
        assertTrue("actual registry must recognize restored request code", dispatchResult(launch.code, result, data))
    }
    @Suppress("DEPRECATION")
    fun registrations(): Map<String, Int> {
        val state = saved()
        val keys = checkNotNull(state.getStringArrayList("KEY_COMPONENT_ACTIVITY_REGISTERED_KEYS"))
        val codes = checkNotNull(state.getIntegerArrayList("KEY_COMPONENT_ACTIVITY_REGISTERED_RCS"))
        return keys.zip(codes).toMap()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class TargetImageLifecycleFixture(val rule: ComposeTestRule, val f: TargetCallerVmFixture) {
    // Reuse only boundary mocks and controlled copy completions; its composable arms are never mounted.
    private val boundaryRule = object : ComposeContentTestRule, ComposeTestRule by rule {
        override fun setContent(composable: @Composable () -> Unit) = error("External activity owns content")
    }
    val boundaries = TargetLauncherHarness(boundaryRule, f)
    val trace = CopyOnWriteArrayList<String>()
    init {
        // Instrument the exact handle already retained by the actual VM; every write calls through.
        mockkObject(f.saved)
        every { f.saved.set<String>(any(), any()) } answers {
            trace += "savedWrite:key=${firstArg<String>()}:main=${Looper.myLooper() == Looper.getMainLooper()}:thread=${Thread.currentThread().name}"
            callOriginal()
        }
    }
    var visible by mutableStateOf(true)
    lateinit var holder: TargetImageLaunchersHolder
    lateinit var controller: ActivityController<TargetLifecycleActivity>
    val activity get() = controller.get()
    val registry get() = activity.controlled
    fun mount() {
        TargetLifecycleActivity.current = this
        controller = Robolectric.buildActivity(TargetLifecycleActivity::class.java).setup()
        settle()
        assertSame(f.vm, activity.viewModelStore["target"])
    }
    fun settle() = boundaries.settle()
    fun main(block: () -> Unit) { rule.runOnIdle(block); settle() }
    fun recreate(pending: LifecycleRegistry.Launch) {
        val old = activity
        val oldRegistry = registry
        val oldStore = old.viewModelStore
        val registrations = oldRegistry.registrations()
        val originalKey = registrations.entries.single { it.value == pending.code }.key
        val launchedBefore = oldRegistry.saved().getStringArrayList("KEY_COMPONENT_ACTIVITY_LAUNCHED_KEYS")
        assertTrue("pending contract is publicly saved as launched", launchedBefore!!.contains(originalKey))
        main { controller.recreate() }
        assertNotSame("CONTROL distinct activity", old, activity)
        assertEquals("CONTROL genuine configuration destroy", true, old.destroyedChangingConfigurations)
        assertNotSame("CONTROL distinct registry", oldRegistry, registry)
        assertSame("CONTROL actual retained store", oldStore, activity.viewModelStore)
        assertSame("CONTROL retained actual VM", f.vm, activity.viewModelStore["target"])
        assertEquals("CONTROL stable saved registration", registrations, registry.registrations())
        assertTrue(registry.saved().getStringArrayList("KEY_COMPONENT_ACTIVITY_LAUNCHED_KEYS")!!.contains(originalKey))
        assertTrue("CONTROL no acquisition relaunch on restore", registry.launches.isEmpty())
        trace += "recreated:code=${pending.code}:key=$originalKey:storeRetained=true"
    }
    fun deliver(launch: LifecycleRegistry.Launch, data: Intent? = null, result: Int = Activity.RESULT_OK) {
        val before = registry.raw.size
        main { registry.deliver(launch, result, data) }
        assertEquals("CONTROL exactly one raw dispatch", before + 1, registry.raw.size)
    }
    fun close() {
        if (::controller.isInitialized) { controller.pause().stop().destroy(); shadowOf(Looper.getMainLooper()).idle() }
        boundaries.close()
        unmockkObject(f.saved)
        TargetLifecycleActivity.current = null
    }
}
