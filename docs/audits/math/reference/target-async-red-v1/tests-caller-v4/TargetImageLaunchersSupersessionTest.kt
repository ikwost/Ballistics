package com.eli.ballisticspec.ui.target

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.MaterialTheme
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.model.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Focused two-function topology; actual AppScreenNavigation has its separate caller class. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w600dp-h1000dp-xhdpi")
@OptIn(ExperimentalCoroutinesApi::class)
class TargetImageLaunchersSupersessionTest {
    @get:Rule val rule=createComposeRule()
    private lateinit var f:TargetCallerVmFixture
    private lateinit var h:TargetLauncherHarness
    private lateinit var activity:Activity
    private lateinit var oldLocale:Locale
    @Before fun setup() {
        oldLocale=Locale.getDefault();Locale.setDefault(Locale.US)
        val scheduler=TestCoroutineScheduler();Dispatchers.setMain(StandardTestDispatcher(scheduler))
        f=TargetCallerVmFixture(scheduler);h=TargetLauncherHarness(rule,f)
        rule.setContent { val context=LocalContext.current; SideEffect { activity=context as Activity }; MaterialTheme { h.Arms() } };h.settle()
    }
    @After fun teardown() { h.close();Dispatchers.resetMain();Locale.setDefault(oldLocale) }
    @Test fun currentGalleryCopyPublishesDeclaredCache() { val a=h.gallery(true,A);h.release(a,CACHE_A);assertEquals(CACHE_A,f.state().targetImageUri);assertEquals(CACHE_A,f.transientUri()) }
    @Test fun galleryLateCacheAfterClearCannotResurrect() { val a=h.gallery(true,A);f.action(TargetAnalysisUiAction.ClearTargetImage);val current=f.snapshot();h.release(a,CACHE_A);assertNull(f.state().targetImageUri);f.assertPreserved(current) }
    @Test fun galleryLateCacheAfterEditedReplacementPreservesFullState() { val a=h.gallery(true,A);f.edited(B);val current=f.snapshot();h.release(a,CACHE_A);f.assertPreserved(current) }
    @Test fun drawerAThenScreenBReverseCopyCompletionKeepsB() = reverse(true,false)
    @Test fun screenAThenDrawerBReverseCopyCompletionKeepsB() = reverse(false,true)
    private fun reverse(first:Boolean,second:Boolean) { val a=h.gallery(first,A);val b=h.gallery(second,B);h.release(b,CACHE_B);val current=f.snapshot();h.release(a,CACHE_A);f.assertPreserved(current) }
    @Test fun sameUriDistinctGalleryOccurrencesKeepLatestCache() { val a=h.gallery(true,A);val b=h.gallery(true,A);assertNotSame(a,b);h.release(b,CACHE_B);val current=f.snapshot();h.release(a,CACHE_A);f.assertPreserved(current) }
    @Test fun fallbackGetContentCurrentCopyPublishesCache() { h.appRegistry.failPhotoPicker=true;val a=h.gallery(true,A);h.release(a,CACHE_A);assertEquals(CACHE_A,f.state().targetImageUri) }
    @Test fun fallbackGetContentOldCacheAfterClearIsObsolete() { h.appRegistry.failPhotoPicker=true;val a=h.gallery(true,A);f.action(TargetAnalysisUiAction.ClearTargetImage);val current=f.snapshot();h.release(a,CACHE_A);f.assertPreserved(current) }
    @Test fun fallbackGetContentOldCacheAfterReplacementIsObsolete() { h.appRegistry.failPhotoPicker=true;val a=h.gallery(true,A);f.edited(B);val current=f.snapshot();h.release(a,CACHE_A);f.assertPreserved(current) }
    @Test fun cacheReturningOriginalUriKeepsSourceAndEdits() { val a=h.gallery(true,A);f.edited(A);val current=f.snapshot();h.release(a,A);f.assertPreserved(current) }
    @Test fun nullGalleryResultLeavesStateUnchanged() { val current=f.snapshot();rule.runOnIdle { h.appHolder.onPickGalleryPhoto() };val launch=h.appRegistry.latest<ActivityResultContracts.PickVisualMedia>();rule.runOnIdle { h.appRegistry.result(launch,Activity.RESULT_CANCELED) };h.settle();f.assertPreserved(current);assertTrue(h.copies.isEmpty()) }
    @Test fun policyCurrentSourceToCachePromotionPreservesEdits() { val a=h.gallery(true,A);f.edited(A,establishSource=false);val current=f.snapshot();h.release(a,CACHE_A);assertEquals(CACHE_A,f.state().targetImageUri);assertEquals("POLICY_REGRESSION: current promotion geometry",current.ui.calibration,f.state().calibration);assertEquals(current.ui.groups,f.state().groups);assertEquals(current.ui.imageRotationDegrees,f.state().imageRotationDegrees,0f) }
    @Test fun currentScannerStartTaskLaunchesRealContract() { val t=h.task();t.setResult(h.intentSender(activity));h.settle();assertEquals(1,h.appRegistry.launches.count { it.contract is ActivityResultContracts.StartIntentSenderForResult }) }
    @Test fun oldScannerStartSuccessAfterClearCannotLaunch() { val t=h.task();f.action(TargetAnalysisUiAction.ClearTargetImage);t.setResult(h.intentSender(activity));h.settle();assertTrue("obsolete getStart task must not launch",h.appRegistry.launches.none { it.contract is ActivityResultContracts.StartIntentSenderForResult }) }
    @Test fun oldScannerStartSuccessAfterOtherArmReplacementCannotLaunch() { val t=h.task();val b=h.gallery(false,B);t.setResult(h.intentSender(activity));h.settle();assertTrue(h.appRegistry.launches.none { it.contract is ActivityResultContracts.StartIntentSenderForResult });b.answer.cancel() }
    @Test fun oldScannerStartFailureAfterClearCannotNotifyAttempt() { val t=h.task();f.action(TargetAnalysisUiAction.ClearTargetImage);val attempts=h.attempted.size;t.setException(IllegalStateException("old task"));h.settle();assertEquals("observe attempted manager calls despite deduplication",attempts,h.attempted.size) }
    @Test fun oldScreenScannerStartFailureAfterDisposalCannotDisplay() { val t=h.task(false);h.disposeScreen();t.setException(IllegalStateException("old screen"));h.settle();assertNull(h.screenHost.currentSnackbarData) }
    @Test fun currentScreenScannerFailureReachesActualHostState() { val t=h.task(false);t.setException(IllegalStateException("current task"));h.settle();rule.waitUntil(5000) { h.screenHost.currentSnackbarData!=null };assertTrue(h.screenHost.currentSnackbarData!!.visuals.message.contains("current task")) }
    @Test fun oldScreenScannerFailureAfterClearCannotReachHostState() { val t=h.task(false);f.action(TargetAnalysisUiAction.ClearTargetImage);t.setException(IllegalStateException("obsolete task"));h.settle();assertNull("actual local SnackbarHostState boundary",h.screenHost.currentSnackbarData) }
    @Test fun oldScreenScannerTaskAfterDisposeReentryCannotLaunch() { val t=h.task(false);h.disposeScreen();rule.runOnIdle { h.screenVisible=true };h.settle();val count=h.screenRegistry.launches.size;t.setResult(h.intentSender(activity));h.settle();assertEquals(count,h.screenRegistry.launches.size) }
    @Test fun disposedScreenGalleryCopyIsCooperativelyCancelled() { val a=h.gallery(false,A);h.disposeScreen();f.edited(B);val current=f.snapshot();a.answer.complete(Uri.parse(CACHE_A));h.settle();f.assertPreserved(current);assertFalse(a.completed) }
    @Test fun scannerDataFallbackCurrentResultPublishesAndCaches() { val copy=scannerResult(false);h.release(copy,CACHE_A);assertEquals(CACHE_A,f.state().targetImageUri);assertEquals(1,h.attempted.size) }
    @Test fun scannerClipFallbackCurrentResultPublishesAndCaches() { val copy=scannerResult(true);h.release(copy,CACHE_A);assertEquals(CACHE_A,f.state().targetImageUri) }
    @Test fun parserStubOrdinaryPageBranchTakesPriorityOverIntentData() { val parsed=mockk<com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult>();val page=mockk<com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult.Page>();every { page.imageUri } returns Uri.parse(A);every { parsed.pages } returns listOf(page);every { com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult.fromActivityResultIntent(any()) } returns parsed;val t=h.task();t.setResult(h.intentSender(activity));h.settle();val count=h.copies.size;rule.runOnIdle { h.appRegistry.result(h.appRegistry.latest<ActivityResultContracts.StartIntentSenderForResult>(),data=Intent().setData(Uri.parse(B))) };rule.waitUntil(5000) { h.copies.size>count };h.settle();val copy=h.copies.last();assertEquals(A,copy.source.toString());assertEquals("scanned_target_",copy.prefix);assertEquals(A,f.state().targetImageUri);h.release(copy,CACHE_A);assertEquals(CACHE_A,f.state().targetImageUri) }
    @Test fun scannerLateCacheAfterClearCannotResurrect() { val a=scannerResult(false);f.action(TargetAnalysisUiAction.ClearTargetImage);val current=f.snapshot();h.release(a,CACHE_A);f.assertPreserved(current) }
    @Test fun pendingScannerResultAfterClearCannotSelectResetOrNotify() { val t=h.task();t.setResult(h.intentSender(activity));h.settle();val launch=h.appRegistry.latest<ActivityResultContracts.StartIntentSenderForResult>();f.action(TargetAnalysisUiAction.ClearTargetImage);val current=f.snapshot();val attempts=h.attempted.size;rule.runOnIdle { h.appRegistry.result(launch,data=Intent().setData(Uri.parse(A))) };h.settle();assertEquals(current.ui.targetImageUri,f.state().targetImageUri);assertEquals(attempts,h.attempted.size);f.assertPreserved(current) }
    @Test fun cancelledScannerResultCannotNotifyOrSelect() { val t=h.task();t.setResult(h.intentSender(activity));h.settle();val current=f.snapshot();rule.runOnIdle { h.appRegistry.result(h.appRegistry.latest<ActivityResultContracts.StartIntentSenderForResult>(),Activity.RESULT_CANCELED) };h.settle();f.assertPreserved(current);assertTrue(h.attempted.isEmpty()) }
    @Test fun pendingCameraPermissionAfterClearCannotLaunchCamera() { rule.runOnIdle { h.appHolder.onTakeCameraPhoto() };val permission=h.appRegistry.latest<ActivityResultContracts.RequestPermission>();f.action(TargetAnalysisUiAction.ClearTargetImage);val count=h.appRegistry.launches.size;val result=Intent().putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSIONS,arrayOf(android.Manifest.permission.CAMERA)).putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS,intArrayOf(android.content.pm.PackageManager.PERMISSION_GRANTED));rule.runOnIdle { h.appRegistry.result(permission,data=result) };h.settle();assertEquals(count,h.appRegistry.launches.size) }
    @Test fun pendingCameraSuccessAfterReplacementCannotPublish() { cameraLaunch();val camera=h.appRegistry.latest<ActivityResultContracts.TakePicture>();f.edited(B);val current=f.snapshot();rule.runOnIdle { h.appRegistry.result(camera) };h.settle();f.assertPreserved(current) }
    @Test fun currentCameraSuccessPublishesOriginalFileUri() { cameraLaunch();rule.runOnIdle { h.appRegistry.result(h.appRegistry.latest<ActivityResultContracts.TakePicture>()) };h.settle();assertEquals(Uri.fromFile(h.cameraFile).toString(),f.state().targetImageUri) }
    private fun cameraLaunch() { rule.runOnIdle { h.appHolder.onTakeCameraPhoto() };val permission=h.appRegistry.latest<ActivityResultContracts.RequestPermission>();val result=Intent().putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSIONS,arrayOf(android.Manifest.permission.CAMERA)).putExtra(ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS,intArrayOf(android.content.pm.PackageManager.PERMISSION_GRANTED));rule.runOnIdle { h.appRegistry.result(permission,data=result) };h.settle() }
    private fun scannerResult(clip:Boolean):TargetLauncherHarness.Copy { val t=h.task();t.setResult(h.intentSender(activity));h.settle();val launch=h.appRegistry.latest<ActivityResultContracts.StartIntentSenderForResult>();val count=h.copies.size;val data=if(clip) Intent().apply { clipData=ClipData.newRawUri("reg",Uri.parse(A)) } else Intent().setData(Uri.parse(A));rule.runOnIdle { h.appRegistry.result(launch,data=data) };rule.waitUntil(5000) { h.copies.size>count };h.settle();assertEquals(A,f.state().targetImageUri);return h.copies.last().also { assertEquals("scanned_target_",it.prefix) } }
    companion object { const val A="content://reg/source-A";const val B="content://reg/source-B";const val CACHE_A="file:///reg/cache-A.jpg";const val CACHE_B="file:///reg/cache-B.jpg" }
}
