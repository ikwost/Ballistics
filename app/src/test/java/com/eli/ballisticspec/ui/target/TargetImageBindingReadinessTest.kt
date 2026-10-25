package com.eli.ballisticspec.ui.target

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale

/** Literal REG expectations are frozen before native execution. Production remains unapproved. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-xhdpi")
@OptIn(ExperimentalCoroutinesApi::class)
class TargetImageBindingReadinessTest {
    @get:Rule val rule = createEmptyComposeRule()
    private lateinit var f: TargetCallerVmFixture
    private lateinit var h: TargetImageBindingFixture
    private lateinit var locale: Locale
    @Before fun setup() {
        locale = Locale.getDefault(); Locale.setDefault(Locale.US)
        val scheduler = TestCoroutineScheduler(); Dispatchers.setMain(StandardTestDispatcher(scheduler))
        f = TargetCallerVmFixture(scheduler); h = TargetImageBindingFixture(rule, f); h.mount()
    }
    @After fun teardown() {
        println("BINDING_TRACE ${h.trace} RAW ${h.registry.raw} LAUNCHES ${h.registry.launches} STATE ${f.snapshot()}")
        h.close(); Dispatchers.resetMain(); Locale.setDefault(locale)
    }
    @Test fun bufferedGallerySelectsAndStartsOneFreshCopy() = bufferedGallery(false)
    @Test fun bufferedFallbackSelectsAndStartsOneFreshCopy() = bufferedGallery(true)
    private fun bufferedGallery(fallback: Boolean) {
        h.registry.failPicker = fallback
        val launch = gallery(); h.buffered(launch, Intent().setData(Uri.parse(A)))
        assertTrue("no acquisition relaunch", h.registry.launches.isEmpty())
        assertEquals("LEGACY buffered valid result must select", A, f.state().targetImageUri)
        copyOnce("target_photo_")
    }
    @Test fun bufferedScannerDataSelectsResetsNotifiesAndCopiesOnce() = bufferedScanner(false)
    @Test fun bufferedScannerClipSelectsResetsNotifiesAndCopiesOnce() = bufferedScanner(true)
    private fun bufferedScanner(clip: Boolean) {
        f.edited(B); val launch = scanner()
        val data = if (clip) Intent().apply { clipData = ClipData.newRawUri("binding", Uri.parse(A)) } else Intent().setData(Uri.parse(A))
        h.buffered(launch, data)
        assertTrue(h.registry.launches.isEmpty())
        assertEquals("LEGACY scanner valid buffered result selects", A, f.state().targetImageUri)
        assertNull(f.state().calibration.referenceP1)
        assertEquals(1, h.boundaries.attempted.size)
        copyOnce("scanned_target_")
    }
    @Test fun bufferedPermissionGrantCreatesOneFileAndLaunchesNewCamera() {
        val launch = permission(); h.buffered(launch, permissionData(true))
        assertEquals("LEGACY permission grant handled during register", 1, h.registry.launches.count { it.contract is ActivityResultContracts.TakePicture })
        verify(exactly = 1) { anyConstructed<TargetImageFileHelper>().createCameraTempUri() }
        assertTrue(h.boundaries.attempted.isEmpty())
    }
    @Test fun bufferedPermissionDenialNotifiesOnceWithoutFile() {
        val launch = permission(); h.buffered(launch, permissionData(false))
        assertTrue(h.registry.launches.isEmpty())
        verify(exactly = 0) { anyConstructed<TargetImageFileHelper>().createCameraTempUri() }
        assertEquals("LEGACY permission denial handled during register", 1, h.boundaries.attempted.size)
    }
    @Test fun bufferedCancelledGalleryDrainsWithoutEffectsControl() {
        val launch = gallery(); val expected = f.snapshot()
        h.buffered(launch, null, Activity.RESULT_CANCELED)
        f.assertPreserved(expected); noEffects()
    }
    @Test fun bufferedGalleryClearIsObsolete() = bufferedObsolete("gallery", false)
    @Test fun bufferedGalleryReplacementIsObsolete() = bufferedObsolete("gallery", true)
    @Test fun bufferedScannerClearIsObsolete() = bufferedObsolete("scanner", false)
    @Test fun bufferedScannerReplacementIsObsolete() = bufferedObsolete("scanner", true)
    @Test fun bufferedPermissionClearIsObsolete() = bufferedObsolete("permission", false)
    @Test fun bufferedPermissionReplacementIsObsolete() = bufferedObsolete("permission", true)
    private fun bufferedObsolete(kind: String, replace: Boolean) {
        val launch = when(kind) { "scanner" -> scanner(); "permission" -> permission(); else -> gallery() }
        if (replace) f.edited(B) else f.action(TargetAnalysisUiAction.ClearTargetImage)
        val expected = f.snapshot()
        h.buffered(launch, if(kind == "permission") permissionData(true) else Intent().setData(Uri.parse(A)))
        f.assertPreserved(expected); noEffects()
    }
    @Test fun sdkSuccessAfterRecreationUsesOnlyNewReadyBindingRequestedPolicy() = sdk(false, false)
    @Test fun sdkFailureAfterRecreationNotifiesOnceRequestedPolicy() = sdk(true, false)
    @Test fun sdkSuccessBeforeNewRegistrationUsesOnlyNewReadyBindingRequestedPolicy() = sdk(false, true)
    @Test fun sdkFailureBeforeNewRegistrationNotifiesOnceRequestedPolicy() = sdk(true, true)
    private fun sdk(failure: Boolean, gap: Boolean) {
        f.edited(B); val expected = f.snapshot()
        h.main { h.root.onLaunchMlKitScanner() }
        val task = h.boundaries.scannerTasks.single(); val oldRegistry = h.registry
        val sender = h.boundaries.intentSender(h.activity)
        val finish = {
            worker { if(failure) task.setException(IllegalStateException("binding controlled SDK failure")) else task.setResult(sender) }
            shadowOf(Looper.getMainLooper()).idle()
        }
        if(gap) h.recreate { finish() } else { h.recreate(); finish(); h.settle() }
        assertTrue("old physical registry never launched", oldRegistry.launches.isEmpty())
        f.assertPreserved(expected)
        assertTrue(h.boundaries.copies.isEmpty())
        if(failure) {
            assertTrue(h.registry.launches.isEmpty())
            assertEquals("NEW_REQUESTED SDK failure survives genuine config gap once", 1, h.boundaries.attempted.size)
        } else {
            assertTrue(h.boundaries.attempted.isEmpty())
            assertEquals("NEW_REQUESTED SDK success survives genuine config gap once", 1, h.registry.launches.count { it.contract is ActivityResultContracts.StartIntentSenderForResult })
        }
    }
    @Test fun sdkClearBeforeRecreationRevokesPendingSuccess() = sdkObsolete("clear")
    @Test fun sdkReplacementBeforeRecreationRevokesPendingSuccess() = sdkObsolete("replacement")
    @Test fun sdkNewAcquisitionBeforeRecreationRevokesPendingSuccess() = sdkObsolete("acquisition")
    private fun sdkObsolete(kind: String) {
        h.main { h.root.onLaunchMlKitScanner() }; val task = h.boundaries.scannerTasks.single()
        when(kind) { "clear" -> f.action(TargetAnalysisUiAction.ClearTargetImage); "replacement" -> f.edited(B); else -> gallery(false) }
        val expected = f.snapshot(); val oldRegistry = h.registry; val oldCount = oldRegistry.launches.size
        val sender = h.boundaries.intentSender(h.activity)
        h.recreate { worker { task.setResult(sender) }; shadowOf(Looper.getMainLooper()).idle() }
        assertEquals(oldCount, oldRegistry.launches.size); f.assertPreserved(expected); noEffects()
    }
    @Test fun screenDisposeCannotRevokeRootPendingRequest() {
        val launch = gallery(true); h.main { h.screenVisible = false }
        h.main { h.registry.deliver(launch, data = Intent().setData(Uri.parse(A))) }
        assertEquals(A, f.state().targetImageUri); copyOnce("target_photo_")
    }
    @Test fun screenDisposeReentryRevokesScreenSdkWork() {
        h.main { h.screen.onLaunchMlKitScanner() }; val task = h.boundaries.scannerTasks.single()
        val sender = h.boundaries.intentSender(h.activity)
        h.main { h.screenVisible = false }; h.main { h.screenVisible = true }
        val expected = f.snapshot(); worker { task.setResult(sender) }; h.settle()
        f.assertPreserved(expected); noEffects()
    }
    @Test fun rootBufferedRequestSurvivesScreenDisposeDuringNewBindingRequestedPolicy() {
        val launch = gallery(true)
        h.beforeContent = null
        h.buffered(launch, Intent().setData(Uri.parse(A)))
        h.main { h.screenVisible = false }
        assertEquals("independent Root logical registration remains current", A, f.state().targetImageUri)
        copyOnce("target_photo_")
    }
    @Test fun rootThenScreenAcrossRecreationSupersedesOldRawResult() = crossCaller(true)
    @Test fun screenThenRootAcrossRecreationSupersedesOldRawResult() = crossCaller(false)
    private fun crossCaller(rootFirst: Boolean) {
        val old = gallery(rootFirst); h.recreate(); gallery(!rootFirst)
        f.edited(B); val expected = f.snapshot(); val launchCount = h.registry.launches.size
        h.main { h.registry.deliver(old, data = Intent().setData(Uri.parse(A))) }
        f.assertPreserved(expected); assertEquals(launchCount, h.registry.launches.size)
        assertTrue(h.boundaries.copies.isEmpty()); assertTrue(h.boundaries.attempted.isEmpty())
    }
    @Test fun enteredCooperativeOuterCopyCancelsOnRecreationWithoutLatePromotion() = enteredCopy(false)
    @Test fun enteredQualifiedNonCancellableBoundaryCannotLatePromoteAfterRecreation() = enteredCopy(true)
    private fun enteredCopy(nonCooperative: Boolean) {
        if(nonCooperative) coEvery { anyConstructed<TargetImageFileHelper>().copyUriToCacheFile(any(), any()) } coAnswers {
            val call = TargetLauncherHarness.Copy(firstArg(), secondArg()); h.boundaries.copies += call
            checkNotNull(currentCoroutineContext()[Job]).invokeOnCompletion { call.outerCompleted.complete(Unit) }
            withContext(NonCancellable) { call.answer.await().also { call.completed = true } }
        }
        val launch = gallery(); h.main { h.registry.deliver(launch, data = Intent().setData(Uri.parse(A))) }
        rule.waitUntil(5000) { h.boundaries.copies.size == 1 }
        val copy = h.boundaries.copies.single(); f.edited(A, establishSource = false); val expected = f.snapshot()
        h.recreate(); assertEquals("no replay or transfer of old IO", 1, h.boundaries.copies.size)
        copy.answer.complete(Uri.parse(CACHE)); rule.waitUntil(5000) { copy.outerCompleted.isCompleted }; h.settle()
        assertEquals(nonCooperative, copy.completed); f.assertPreserved(expected)
        assertTrue(h.registry.launches.isEmpty())
    }
    @Test fun mainPublicSetUriPublishesSavedStateBeforeReturn() {
        h.main {
            f.vm.onAction(TargetAnalysisUiAction.SetTargetImageUri(A))
            assertEquals("actual Main call writes immediately", A, f.transientUri())
        }
        assertTrue(h.trace.filter { it.startsWith("saved:") }.all { it.contains("main=true") })
    }
    @Test fun workerPublicSetUriWaitsForMainAndNeverWritesSavedStateOnWorkerRequestedPolicy() {
        val before = f.saved.get<String>("transient_state"); h.trace.clear()
        worker { f.vm.onAction(TargetAnalysisUiAction.SetTargetImageUri(A)) }
        // Observe the constructor-used handle before any scheduler/Main drain.
        assertEquals("NEW_REQUESTED worker action submits asynchronously", before, f.saved.get<String>("transient_state"))
        assertTrue("NEW_REQUESTED no worker SavedState/effect bundle write", h.trace.none { it.startsWith("saved:") })
        h.settle(); assertEquals(A, f.transientUri())
        assertTrue(h.trace.any { it.startsWith("saved:") && it.contains("main=true") })
        assertTrue(h.trace.filter { it.startsWith("saved:") }.all { it.contains("main=true") })
    }
    private fun copyOnce(prefix: String) {
        assertEquals(1, h.trace.count { it.contains(":SelectAuthorizedTargetImage:") })
        rule.waitUntil(5000) { h.boundaries.copies.size == 1 }
        val copy = h.boundaries.copies.single(); assertEquals(A, copy.source.toString()); assertEquals(prefix, copy.prefix)
        h.boundaries.release(copy, CACHE); assertEquals(CACHE, f.transientUri())
    }
    private fun noEffects() {
        assertTrue(h.registry.launches.isEmpty()); assertTrue(h.boundaries.copies.isEmpty()); assertTrue(h.boundaries.attempted.isEmpty())
        verify(exactly = 0) { anyConstructed<TargetImageFileHelper>().createCameraTempUri() }
    }
    private fun gallery(root: Boolean = true): LifecycleRegistry.Launch {
        h.main { (if(root) h.root else h.screen).onPickGalleryPhoto() }
        return if(h.registry.failPicker) h.registry.latest<ActivityResultContracts.GetContent>() else h.registry.latest<ActivityResultContracts.PickVisualMedia>()
    }
    private fun permission(): LifecycleRegistry.Launch { h.main { h.root.onTakeCameraPhoto() }; return h.registry.latest<ActivityResultContracts.RequestPermission>() }
    private fun scanner(): LifecycleRegistry.Launch {
        h.main { h.root.onLaunchMlKitScanner() }; val task = h.boundaries.scannerTasks.last(); val sender = h.boundaries.intentSender(h.activity)
        worker { task.setResult(sender) }; h.settle(); return h.registry.latest<ActivityResultContracts.StartIntentSenderForResult>()
    }
    private fun worker(block: () -> Unit) {
        val errors = java.util.concurrent.CopyOnWriteArrayList<Throwable>()
        val thread = Thread({ try { block() } catch(t: Throwable) { errors += t } }, "binding-controlled-worker")
        thread.start(); thread.join(5000); assertFalse("bounded worker completion", thread.isAlive)
        errors.firstOrNull()?.let { throw AssertionError("worker failed", it) }
    }
    private fun permissionData(granted: Boolean) = Intent()
        .putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSIONS, arrayOf(Manifest.permission.CAMERA))
        .putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS, intArrayOf(if(granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED))
    companion object { const val A = "content://reg/binding-A"; const val B = "content://reg/binding-B"; const val CACHE = "file:///reg/binding-cache.jpg" }
}
