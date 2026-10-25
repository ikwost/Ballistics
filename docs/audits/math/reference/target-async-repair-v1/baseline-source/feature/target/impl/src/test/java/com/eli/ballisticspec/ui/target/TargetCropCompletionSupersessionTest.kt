package com.eli.ballisticspec.ui.target

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.ui.target.TargetAsyncPublicationFixture.Companion.A
import com.eli.ballisticspec.ui.target.TargetAsyncPublicationFixture.Companion.B
import com.eli.ballisticspec.ui.target.TargetAsyncPublicationFixture.Companion.CROP_A
import com.eli.ballisticspec.ui.target.TargetAsyncPublicationFixture.Companion.CROP_B
import com.eli.ballisticspec.ui.target.TargetAsyncPublicationFixture.Companion.CACHE_A
import com.eli.ballisticspec.ui.target.TargetAsyncPublicationFixture.Companion.CACHE_B
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TargetCropCompletionSupersessionTest {
    private lateinit var f: TargetAsyncPublicationFixture
    @Before fun setup() { val scheduler = TestCoroutineScheduler(); Dispatchers.setMain(StandardTestDispatcher(scheduler)); f = TargetAsyncPublicationFixture(scheduler) }
    @After fun teardown() { f.close(); Dispatchers.resetMain() }
    @Test fun currentSuccessPublishesLiteralCrop() { val a=f.crop(); a.answer.complete(CROP_A); f.drain(); assertTrue(a.completed); assertEquals(CROP_A,f.state().targetImageUri); assertEquals(CROP_A,f.transientUri()); assertFalse(f.state().isScannerProcessing); assertFalse(f.state().isScannerMode) }
    @Test fun currentFailureAllowsFreshRetry() { val a=f.crop(); a.answer.completeExceptionally(IllegalArgumentException("crop failed")); f.drain(); assertFalse(f.state().isScannerProcessing); assertTrue(f.state().userMessages.isNotEmpty()); f.consumeMessages(); f.action(TargetAnalysisUiAction.ApproveScanner(100f,100f)); val retry=f.crops.last(); assertNotSame(a,retry); retry.answer.complete(CROP_B); f.drain(); assertEquals(CROP_B,f.state().targetImageUri) }
    @Test fun lateSuccessAfterClearCannotResurrectImage() { val a=f.crop(); f.action(TargetAnalysisUiAction.ClearTargetImage); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); assertTrue(a.completed); assertNull("clear authorizes no image",f.state().targetImageUri); f.assertPreserved(current) }
    @Test fun lateSuccessAfterClearCannotChangeSavedTransientUri() { val a=f.crop(); f.action(TargetAnalysisUiAction.ClearTargetImage); a.answer.complete(CROP_A); f.drain(); assertNull(f.transientUri()) }
    @Test fun lateSuccessAfterClearCannotNotify() { val a=f.crop(); f.action(TargetAnalysisUiAction.ClearTargetImage); a.answer.complete(CROP_A); f.drain(); assertTrue("obsolete success must not notify", f.state().userMessages.isEmpty()) }
    @Test fun lateSuccessAfterReplacementPreservesAllEditedBState() { val a=f.crop(); f.edited(); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); assertTrue(a.completed); f.assertPreserved(current) }
    @Test fun lateSuccessAfterDiscardCannotPublish() { val a=f.crop(); f.action(TargetAnalysisUiAction.DiscardScanner); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); f.assertPreserved(current) }
    @Test fun lateFailureAfterDiscardAndNewScannerKeepsBProcessing() { val a=f.crop(); f.action(TargetAnalysisUiAction.DiscardScanner); val b=f.crop(B); f.action(TargetAnalysisUiAction.ToggleMagicColor); f.action(TargetAnalysisUiAction.UpdateScannerCorner(0,PointF(15f,15f))); val current=f.snapshot(); assertTrue(current.ui.isScannerProcessing); a.answer.completeExceptionally(IllegalArgumentException("old A")); f.drain(); assertTrue(a.completed.not()); assertTrue("B remains processing",f.state().isScannerProcessing); f.assertPreserved(current); b.answer.complete(CROP_B) }
    @Test fun lateFailureAfterReplacementCannotNotify() { val a=f.crop(); f.edited(); val current=f.snapshot(); a.answer.completeExceptionally(IllegalArgumentException("old A")); f.drain(); assertEquals(current.ui.userMessages,f.state().userMessages) }
    @Test fun latestBSuccessThenOldASuccessKeepsB() { val a=f.crop(); val b=f.crop(B); b.answer.complete(CROP_B); f.drain(); f.consumeMessages(); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); f.assertPreserved(current) }
    @Test fun latestBSuccessThenOldAErrorKeepsB() { val a=f.crop(); val b=f.crop(B); b.answer.complete(CROP_B); f.drain(); f.consumeMessages(); val current=f.snapshot(); a.answer.completeExceptionally(IllegalArgumentException("old A")); f.drain(); f.assertPreserved(current) }
    @Test fun sameSourceDistinctSessionOldSuccessIsObsolete() { val a=f.crop(); f.action(TargetAnalysisUiAction.DiscardScanner); val b=f.crop(A); assertNotSame(a,b); b.answer.complete(CROP_B); f.drain(); f.consumeMessages(); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); f.assertPreserved(current) }
    @Test fun sameSourceDistinctSessionOldErrorIsObsolete() { val a=f.crop(); f.action(TargetAnalysisUiAction.DiscardScanner); val b=f.crop(A); b.answer.complete(CROP_B); f.drain(); f.consumeMessages(); val current=f.snapshot(); a.answer.completeExceptionally(IllegalArgumentException("old occurrence")); f.drain(); f.assertPreserved(current) }
    @Test fun nonCooperativeInterfaceLateSuccessAfterClearIsObsolete() { f.nonCooperativeCrop=true; val a=f.crop(); f.action(TargetAnalysisUiAction.ClearTargetImage); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); assertTrue(a.completed); f.assertPreserved(current) }
    @Test fun cooperativeEngineCancelsWhenVmOwnershipEnds() { val a=f.crop(); f.close(); assertTrue(a.cancelled); assertFalse(a.completed) }
    @Test fun freshCurrentAttemptCanSucceedAfterOldFailure() { val a=f.crop(); f.action(TargetAnalysisUiAction.ClearTargetImage); a.answer.completeExceptionally(IllegalArgumentException("old")); f.drain(); f.consumeMessages(); val b=f.crop(B); b.answer.complete(CROP_B); f.drain(); assertEquals(CROP_B,f.state().targetImageUri) }
}
