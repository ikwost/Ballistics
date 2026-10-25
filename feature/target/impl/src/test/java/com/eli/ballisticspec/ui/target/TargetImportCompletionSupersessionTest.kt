package com.eli.ballisticspec.ui.target

import com.eli.ballisticspec.core.model.*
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

/** ImportImage is an actual VM branch; current launchers copy directly and do not invoke it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TargetImportCompletionSupersessionTest {
    private lateinit var f: TargetAsyncPublicationFixture
    @Before fun setup() { val scheduler=TestCoroutineScheduler(); Dispatchers.setMain(StandardTestDispatcher(scheduler)); f=TargetAsyncPublicationFixture(scheduler) }
    @After fun teardown() { f.close(); Dispatchers.resetMain() }
    @Test fun currentSuccessPublishesLiteralCache() { val a=f.import(); a.answer.complete(Result.Success(CACHE_A)); f.drain(); assertTrue(a.completed); assertEquals(CACHE_A,f.state().targetImageUri); assertEquals(CACHE_A,f.transientUri()) }
    @Test fun currentFailureThenRetrySucceeds() { val a=f.import(); a.answer.complete(Result.Error(DataError.LocalDatabase.WRITE_FAILED)); f.drain(); assertTrue(f.state().userMessages.isNotEmpty()); f.consumeMessages(); val b=f.import(B); b.answer.complete(Result.Success(CACHE_B)); f.drain(); assertEquals(CACHE_B,f.state().targetImageUri) }
    @Test fun lateSuccessAfterClearCannotResurrect() { val a=f.import(); f.action(TargetAnalysisUiAction.ClearTargetImage); val current=f.snapshot(); a.answer.complete(Result.Success(CACHE_A)); f.drain(); assertTrue(a.completed); assertNull(f.state().targetImageUri); f.assertPreserved(current) }
    @Test fun lateSuccessAfterClearCannotChangeTransientUri() { val a=f.import(); f.action(TargetAnalysisUiAction.ClearTargetImage); a.answer.complete(Result.Success(CACHE_A)); f.drain(); assertNull(f.transientUri()) }
    @Test fun lateErrorAfterClearCannotNotify() { val a=f.import(); f.action(TargetAnalysisUiAction.ClearTargetImage); val current=f.snapshot(); a.answer.complete(Result.Error(DataError.LocalDatabase.WRITE_FAILED)); f.drain(); assertEquals(current.ui.userMessages,f.state().userMessages) }
    @Test fun lateSuccessAfterEditedReplacementPreservesFullState() { val a=f.import(); f.edited(); val current=f.snapshot(); a.answer.complete(Result.Success(CACHE_A)); f.drain(); f.assertPreserved(current) }
    @Test fun BCompletesBeforeAAndOldSuccessIsObsolete() { val a=f.import(); val b=f.import(B); b.answer.complete(Result.Success(CACHE_B)); f.drain(); val current=f.snapshot(); a.answer.complete(Result.Success(CACHE_A)); f.drain(); f.assertPreserved(current) }
    @Test fun BCompletesBeforeAAndOldErrorIsObsolete() { val a=f.import(); val b=f.import(B); b.answer.complete(Result.Success(CACHE_B)); f.drain(); val current=f.snapshot(); a.answer.complete(Result.Error(DataError.LocalDatabase.WRITE_FAILED)); f.drain(); f.assertPreserved(current) }
    @Test fun sameSourceDistinctImportOccurrencesKeepLatestCache() { val a=f.import(); val b=f.import(A); assertNotSame(a,b); b.answer.complete(Result.Success(CACHE_B)); f.drain(); val current=f.snapshot(); a.answer.complete(Result.Success(CACHE_A)); f.drain(); f.assertPreserved(current) }
    @Test fun sameSourceDistinctImportOldErrorCannotNotify() { val a=f.import(); val b=f.import(A); b.answer.complete(Result.Success(CACHE_B)); f.drain(); val current=f.snapshot(); a.answer.complete(Result.Error(DataError.LocalDatabase.WRITE_FAILED)); f.drain(); f.assertPreserved(current) }
    @Test fun oldImportSuccessCannotOverwriteNewCrop() { val a=f.import(); val b=f.crop(B); b.answer.complete(CROP_B); f.drain(); f.consumeMessages(); val current=f.snapshot(); a.answer.complete(Result.Success(CACHE_A)); f.drain(); f.assertPreserved(current) }
    @Test fun oldCropSuccessCannotOverwriteNewImport() { val a=f.crop(); val b=f.import(B); b.answer.complete(Result.Success(CACHE_B)); f.drain(); val current=f.snapshot(); a.answer.complete(CROP_A); f.drain(); f.assertPreserved(current) }
    @Test fun oldImportErrorCannotChangeNewScannerProcessingOrMessages() { val a=f.import(); f.crop(B); val current=f.snapshot(); a.answer.complete(Result.Error(DataError.LocalDatabase.WRITE_FAILED)); f.drain(); f.assertPreserved(current) }
    @Test fun authorizedSaveCompletesCapturedAOnceAfterReplacement() = saveAfter(false)
    @Test fun authorizedSaveCompletesCapturedAOnceAfterClear() = saveAfter(true)
    private fun saveAfter(clear:Boolean) { f.edited(A); val settled=f.state(); f.action(TargetAnalysisUiAction.SaveSession); assertEquals(1,f.saves.size); val save=f.saves.single(); assertEquals(settled.calibration,save.calibration); assertEquals(settled.result,save.result); assertEquals(settled.groups,save.groups); if(clear) f.action(TargetAnalysisUiAction.ClearTargetImage) else f.edited(B); save.answer.complete(Result.Success(Unit)); f.drain(); assertTrue(save.completed); assertEquals(1,f.saves.size); assertEquals(settled.calibration,save.calibration); assertEquals(settled.groups,save.groups) }
}
