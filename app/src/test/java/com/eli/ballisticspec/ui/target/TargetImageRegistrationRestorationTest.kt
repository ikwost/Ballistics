package com.eli.ballisticspec.ui.target

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale
import io.mockk.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-xhdpi")
@OptIn(ExperimentalCoroutinesApi::class)
class TargetImageRegistrationRestorationTest {
    @get:Rule val rule = createEmptyComposeRule()
    private lateinit var f: TargetCallerVmFixture
    private lateinit var h: TargetImageLifecycleFixture
    private lateinit var locale: Locale
    @Before fun setup() {
        locale = Locale.getDefault(); Locale.setDefault(Locale.US)
        val scheduler = TestCoroutineScheduler(); Dispatchers.setMain(StandardTestDispatcher(scheduler))
        f = TargetCallerVmFixture(scheduler); h = TargetImageLifecycleFixture(rule, f); h.mount()
    }
    @After fun teardown() {
        println("LIFECYCLE_TRACE ${h.trace} RAW ${h.registry.raw} STATE ${f.snapshot()}")
        h.close(); Dispatchers.resetMain(); Locale.setDefault(locale)
    }
    @Test fun galleryRestoredRegistrationControl() { val a = gallery(); h.recreate(a); h.deliver(a, result = android.app.Activity.RESULT_CANCELED); assertTrue(h.boundaries.copies.isEmpty()) }
    @Test fun galleryPendingAcrossConfigurationSelectsAndCachesOnce() = restoredGallery(false)
    @Test fun fallbackPendingAcrossConfigurationSelectsAndCachesOnce() = restoredGallery(true)
    private fun restoredGallery(fallback: Boolean) {
        h.registry.failPicker = fallback
        val a = gallery(); h.recreate(a); h.deliver(a, Intent().setData(Uri.parse(A)))
        assertEquals("REG valid original gallery result survives configuration", A, f.state().targetImageUri)
        assertEquals(1, h.trace.count { it.startsWith("action:SelectAuthorizedTargetImage:") })
        rule.waitUntil(5000) { h.boundaries.copies.size == 1 }
        val copy = h.boundaries.copies.single(); assertEquals("target_photo_", copy.prefix)
        h.boundaries.release(copy, CACHE); assertEquals(CACHE, f.transientUri())
    }
    @Test fun scannerDataPendingAcrossConfigurationSelectsResetsNotifiesAndCachesOnce() = restoredScanner(false)
    @Test fun scannerClipPendingAcrossConfigurationSelectsResetsNotifiesAndCachesOnce() = restoredScanner(true)
    private fun restoredScanner(clip: Boolean) {
        f.edited(B); val a = scanner(); h.recreate(a)
        val data = if (clip) Intent().apply { clipData = ClipData.newRawUri("reg", Uri.parse(A)) } else Intent().setData(Uri.parse(A))
        h.deliver(a, data)
        assertEquals("REG valid scanner result survives configuration", A, f.state().targetImageUri)
        assertNull(f.state().calibration.referenceP1)
        assertEquals(1, h.trace.count { it.startsWith("action:SelectAuthorizedTargetImage:") })
        assertEquals(1, h.boundaries.attempted.size)
        rule.waitUntil(5000) { h.boundaries.copies.size == 1 }
        val copy = h.boundaries.copies.single(); assertEquals("scanned_target_", copy.prefix)
        h.boundaries.release(copy, CACHE); assertEquals(CACHE, f.transientUri())
    }
    @Test fun permissionGrantedAcrossConfigurationCreatesAndLaunchesOneCamera() {
        val a = permission(); h.recreate(a); h.deliver(a, permissionData(true))
        assertEquals("REG valid permission survives configuration", 1, h.registry.launches.count { it.contract is ActivityResultContracts.TakePicture })
        io.mockk.verify(exactly = 1) { anyConstructed<com.eli.ballisticspec.data.util.TargetImageFileHelper>().createCameraTempUri() }
    }
    @Test fun permissionDeniedAcrossConfigurationNotifiesOnceWithoutFile() {
        val a = permission(); h.recreate(a); h.deliver(a, permissionData(false))
        assertEquals("REG denied permission still notifies", 1, h.boundaries.attempted.size)
        io.mockk.verify(exactly = 0) { anyConstructed<com.eli.ballisticspec.data.util.TargetImageFileHelper>().createCameraTempUri() }
        assertTrue(h.registry.launches.isEmpty())
    }
    @Test fun cameraRestoredRegistrationRawDeliveryControlRecoveryPolicyOpen() {
        val p = permission(); h.deliver(p, permissionData(true))
        val camera = h.registry.latest<ActivityResultContracts.TakePicture>(); h.recreate(camera); h.deliver(camera)
        // No URI success oracle: historical remember-only temp camera URI recovery is POLICY_OPEN.
        assertEquals(1, h.registry.raw.size); assertTrue(h.registry.launches.isEmpty())
    }
    @Test fun galleryClearBeforeConfigurationPreservesFullState() = obsolete("gallery", false)
    @Test fun galleryReplacementAfterConfigurationPreservesFullState() = obsolete("gallery", true)
    @Test fun scannerClearBeforeConfigurationPreservesFullState() = obsolete("scanner", false)
    @Test fun scannerReplacementAfterConfigurationPreservesFullState() = obsolete("scanner", true)
    @Test fun permissionClearBeforeConfigurationCannotCreateNotifyOrMutate() = obsolete("permission", false)
    @Test fun permissionReplacementAfterConfigurationCannotCreateNotifyOrMutate() = obsolete("permission", true)
    private fun obsolete(kind: String, after: Boolean) {
        val a = when (kind) { "scanner" -> scanner(); "permission" -> permission(); else -> gallery() }
        if (after) { h.recreate(a); f.edited(B) } else { f.action(TargetAnalysisUiAction.ClearTargetImage); h.recreate(a) }
        val expected = f.snapshot(); val notices = h.boundaries.attempted.size
        h.deliver(a, if (kind == "permission") permissionData(true) else Intent().setData(Uri.parse(A)))
        f.assertPreserved(expected); assertEquals(notices, h.boundaries.attempted.size)
        assertTrue(h.boundaries.copies.isEmpty()); assertTrue(h.registry.launches.isEmpty())
        io.mockk.verify(exactly = 0) { anyConstructed<com.eli.ballisticspec.data.util.TargetImageFileHelper>().createCameraTempUri() }
    }
    @Test fun ordinaryScreenExitInvalidatesOldScannerTaskWithRetainedVm() {
        h.main { h.holder.onLaunchMlKitScanner() }; val task = h.boundaries.scannerTasks.single()
        h.main { h.visible = false }; f.edited(B); val expected = f.snapshot()
        task.setException(IllegalStateException("obsolete exited screen")); h.settle()
        assertEquals(false, h.activity.isChangingConfigurations); assertTrue(h.registry.launches.isEmpty())
        assertTrue(h.boundaries.attempted.isEmpty()); f.assertPreserved(expected)
    }
    @Test fun ordinaryScreenExitCancelsActualCopyAndPreservesNewSelection() {
        val a = gallery(); h.deliver(a, Intent().setData(Uri.parse(A)))
        rule.waitUntil(5000) { h.boundaries.copies.size == 1 }; val copy = h.boundaries.copies.single()
        h.main { h.visible = false }; f.edited(B); val expected = f.snapshot()
        copy.answer.complete(Uri.parse(CACHE)); h.settle(); f.assertPreserved(expected); assertFalse(copy.completed)
    }
    private fun gallery(): LifecycleRegistry.Launch {
        h.main { h.holder.onPickGalleryPhoto() }
        return if (h.registry.failPicker) h.registry.latest<ActivityResultContracts.GetContent>() else h.registry.latest<ActivityResultContracts.PickVisualMedia>()
    }
    private fun permission(): LifecycleRegistry.Launch { h.main { h.holder.onTakeCameraPhoto() }; return h.registry.latest<ActivityResultContracts.RequestPermission>() }
    private fun scanner(): LifecycleRegistry.Launch {
        h.main { h.holder.onLaunchMlKitScanner() }; val task = h.boundaries.scannerTasks.last()
        val sender = h.boundaries.intentSender(h.activity)
        val worker = Thread { task.setResult(sender) }; worker.start(); worker.join(5000); assertFalse(worker.isAlive)
        h.settle(); return h.registry.latest<ActivityResultContracts.StartIntentSenderForResult>()
    }
    private fun permissionData(granted: Boolean) = Intent()
        .putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSIONS, arrayOf(Manifest.permission.CAMERA))
        .putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS, intArrayOf(if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED))
    companion object { const val A = "content://reg/lifecycle-A"; const val B = "content://reg/lifecycle-B"; const val CACHE = "file:///reg/lifecycle-cache.jpg" }
}
