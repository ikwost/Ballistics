package com.eli.ballisticspec.ui.target

import android.content.Intent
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
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-xhdpi")
@OptIn(ExperimentalCoroutinesApi::class)
class TargetImageLaunchOccurrenceTest {
    @get:Rule val rule = createEmptyComposeRule()
    private lateinit var f: TargetCallerVmFixture
    private lateinit var h: TargetImageLifecycleFixture
    @Before fun setup() {
        val scheduler = TestCoroutineScheduler(); Dispatchers.setMain(StandardTestDispatcher(scheduler))
        f = TargetCallerVmFixture(scheduler); h = TargetImageLifecycleFixture(rule, f); h.mount()
    }
    @After fun teardown() { println("OCCURRENCE_TRACE ${h.trace} RAW ${h.registry.raw} STATE ${f.snapshot()}"); h.close(); Dispatchers.resetMain() }
    @Test fun twoLaunchesBeforeResultsReverseDeliveryProtocolProbe() = probe(true, false)
    @Test fun twoLaunchesBeforeResultsForwardDeliveryProtocolProbe() = probe(false, false)
    @Test fun equalUriReverseDeliveryStillHasDistinctLaunchOrdinalsProtocolProbe() = probe(true, true)
    @Test fun equalUriForwardDeliveryStillHasDistinctLaunchOrdinalsProtocolProbe() = probe(false, true)
    private fun probe(reverse: Boolean, equal: Boolean) {
        h.main { h.holder.onPickGalleryPhoto() }; val a = h.registry.latest<ActivityResultContracts.PickVisualMedia>()
        h.main { h.holder.onPickGalleryPhoto() }; val b = h.registry.latest<ActivityResultContracts.PickVisualMedia>()
        assertNotEquals(a.ordinal, b.ordinal); assertEquals("CONTROL same contract code carries no origin ID", a.code, b.code)
        assertEquals(2, h.registry.launches.size); assertTrue(h.boundaries.copies.isEmpty())
        val first = if (reverse) b else a; val second = if (reverse) a else b
        val firstUri = if (equal || !reverse) A else B
        val secondUri = if (equal || reverse) A else B
        h.deliver(first, Intent().setData(Uri.parse(firstUri)))
        rule.waitUntil(5000) { h.boundaries.copies.size == 1 }
        val firstCopy = h.boundaries.copies.single()
        h.boundaries.release(firstCopy, if (reverse) CACHE_B else CACHE_A)
        val stateAfterFirst = f.snapshot()
        h.deliver(second, Intent().setData(Uri.parse(secondUri)))
        // This records the current latest-slot behavior; it does not claim arbitrary origin association is implementable.
        assertEquals("PROTOCOL_AMBIGUITY_OPEN second raw result is delivered but slot consumed", 1, h.boundaries.copies.size)
        f.assertPreserved(stateAfterFirst)
        println("PROTOCOL_AMBIGUITY_OPEN reverse=$reverse equal=$equal firstRawOrdinal=${first.ordinal} actualCopy=$firstCopy secondRawOrdinal=${second.ordinal}")
    }
    @Test fun clearBetweenLaunchAndResultIsSeparateObsoleteControl() {
        h.main { h.holder.onPickGalleryPhoto() }; val a = h.registry.latest<ActivityResultContracts.PickVisualMedia>()
        f.action(TargetAnalysisUiAction.ClearTargetImage); val expected = f.snapshot()
        h.deliver(a, Intent().setData(Uri.parse(A))); f.assertPreserved(expected); assertTrue(h.boundaries.copies.isEmpty())
    }
    @Test fun replacementBetweenLaunchAndResultIsSeparateObsoleteControl() {
        h.main { h.holder.onPickGalleryPhoto() }; val a = h.registry.latest<ActivityResultContracts.PickVisualMedia>()
        f.edited(B); val expected = f.snapshot()
        h.deliver(a, Intent().setData(Uri.parse(A))); f.assertPreserved(expected); assertTrue(h.boundaries.copies.isEmpty())
    }
    @Test fun publicWorkerVmActionMainAffinityDiagnosticPolicyOpen() {
        val failure = AtomicReference<Throwable?>()
        val worker = Thread { try { f.vm.onAction(TargetAnalysisUiAction.SetTargetImageUri(A)) } catch (t: Throwable) { failure.set(t) } }
        worker.start(); worker.join(5000); assertFalse(worker.isAlive); f.drain()
        println("MAIN_AFFINITY_DIAGNOSTIC_POLICY_OPEN failure=${failure.get()} state=${f.snapshot()}")
        // Capture actual public entry behavior without choosing a new worker-entry or marshal policy.
    }
    companion object { const val A = "content://reg/occurrence-A"; const val B = "content://reg/occurrence-B"; const val CACHE_A = "file:///reg/occurrence-A.jpg"; const val CACHE_B = "file:///reg/occurrence-B.jpg" }
}
