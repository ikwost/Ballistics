package com.eli.ballisticspec.ui.target

import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import com.eli.ballisticspec.ui.target.util.TargetImageLaunchersHolder
import com.eli.ballisticspec.ui.target.util.rememberTargetImageLaunchers
import io.mockk.*
import org.junit.Assert.*
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.util.concurrent.CopyOnWriteArrayList

/** New external host: public registry restoration precedes the one-shot pre-composition hook. */
class TargetBindingActivity : ComponentActivity() {
    internal val controlled = LifecycleRegistry()
    internal var destroyedChangingConfigurations: Boolean? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getBundle("binding.registry")?.let(controlled::onRestoreInstanceState)
        val fixture = checkNotNull(current)
        if (viewModelStore["target"] == null) viewModelStore.put("target", fixture.f.vm)
        if (savedInstanceState != null) fixture.beforeContent?.also { fixture.beforeContent = null }?.invoke(this)
        setContent { MaterialTheme {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides controlled) {
                // Independent managed rememberSaveable registration keys, same retained actual VM.
                key("Root") { fixture.Arm(true) }
                key("Screen") { if (fixture.screenVisible) fixture.Arm(false) }
            }
        } }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBundle("binding.registry", controlled.saved())
    }
    override fun onDestroy() {
        destroyedChangingConfigurations = isChangingConfigurations
        super.onDestroy()
    }
    companion object { internal var current: TargetImageBindingFixture? = null }
}

internal class TargetImageBindingFixture(val rule: ComposeTestRule, val f: TargetCallerVmFixture) {
    private val boundaryRule = object : ComposeContentTestRule, ComposeTestRule by rule {
        override fun setContent(composable: @Composable () -> Unit) = error("External host owns content")
    }
    val boundaries = TargetLauncherHarness(boundaryRule, f)
    val trace = CopyOnWriteArrayList<String>()
    var screenVisible by mutableStateOf(true)
    var beforeContent: ((TargetBindingActivity) -> Unit)? = null
    lateinit var root: TargetImageLaunchersHolder
    lateinit var screen: TargetImageLaunchersHolder
    lateinit var controller: ActivityController<TargetBindingActivity>
    val activity get() = controller.get()
    val registry get() = activity.controlled
    init {
        mockkObject(f.saved)
        every { f.saved.set<String>(any(), any()) } answers {
            trace += "saved:${firstArg<String>()}:main=${Looper.myLooper() == Looper.getMainLooper()}:thread=${Thread.currentThread().name}"
            callOriginal()
        }
    }
    @Composable fun Arm(isRoot: Boolean) {
        val holder = rememberTargetImageLaunchers(onAction = {
            trace += "action:${if(isRoot) "Root" else "Screen"}:${it.javaClass.simpleName}:main=${Looper.myLooper() == Looper.getMainLooper()}"
            f.vm.onAction(it)
        }, appSnackbarManager = boundaries.app)
        SideEffect { if (isRoot) root = holder else screen = holder }
    }
    fun mount() {
        TargetBindingActivity.current = this
        controller = Robolectric.buildActivity(TargetBindingActivity::class.java).setup()
        settle()
        assertSame(f.vm, activity.viewModelStore["target"])
        assertEquals("two independent five-contract call sites", 10, registry.registrations().size)
    }
    fun settle() = boundaries.settle()
    fun main(block: () -> Unit) { rule.runOnIdle(block); settle() }
    fun recreate(hook: ((TargetBindingActivity) -> Unit)? = null) {
        val old = activity; val oldRegistry = registry; val store = old.viewModelStore
        val registrations = registry.registrations()
        beforeContent = hook
        main { controller.recreate() }
        assertNotSame(old, activity); assertNotSame(oldRegistry, registry)
        assertEquals(true, old.destroyedChangingConfigurations)
        assertSame("actual Activity store survives configuration", store, activity.viewModelStore)
        assertSame(f.vm, activity.viewModelStore["target"])
        assertEquals("managed IDs and raw request codes restored", registrations, registry.registrations())
        trace += "recreate:old=${System.identityHashCode(old)}:new=${System.identityHashCode(activity)}:store=${System.identityHashCode(store)}"
    }
    fun buffered(launch: LifecycleRegistry.Launch, data: android.content.Intent?, result: Int = android.app.Activity.RESULT_OK) {
        val key = registry.registrations().entries.single { it.value == launch.code }.key
        assertTrue(registry.saved().getStringArrayList("KEY_COMPONENT_ACTIVITY_LAUNCHED_KEYS")!!.contains(key))
        recreate { fresh ->
            val reg = fresh.controlled
            assertTrue(reg.saved().getStringArrayList("KEY_COMPONENT_ACTIVITY_LAUNCHED_KEYS")!!.contains(key))
            reg.deliver(launch, result, data)
            assertTrue("real raw buffer before managed registration", pending(reg).containsKey(key))
            trace += "buffer:key=$key:code=${launch.code}:present=true"
        }
        assertFalse("actual managed register drains raw buffer", pending(registry).containsKey(key))
        assertEquals("one raw dispatch and no replay", 1, registry.raw.size)
        // AndroidX register drains pendingResults but does not remove launchedKeys.
        // Buffer removal plus exactly one original-code dispatch is the drain oracle.
        trace += "buffer:key=$key:drained=true:raw=1"
    }
    private fun pending(reg: LifecycleRegistry) = reg.saved().getBundle("KEY_COMPONENT_ACTIVITY_PENDING_RESULT") ?: Bundle()
    fun close() {
        if (::controller.isInitialized) { controller.pause().stop().destroy(); shadowOf(Looper.getMainLooper()).idle() }
        boundaries.close(); unmockkObject(f.saved); TargetBindingActivity.current = null
    }
}
