package com.eli.ballisticspec.ui.ballistics

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.InternalComposeApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.currentComposer
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.tooling.CompositionData
import androidx.compose.runtime.tooling.CompositionGroup
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChart
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Locale
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Test-only read access to real remembered slots; no production observer or cache writes. */
@OptIn(InternalComposeApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticTrajectoryChartCacheRetentionTest {
    @get:Rule val rule = createComposeRule()
    private val previousLocale = Locale.getDefault()
    @After fun restoreLocale() { Locale.setDefault(previousLocale) }

    private val current = mutableStateOf(result(0))
    private val shown = mutableStateOf(true)
    private val changedStyle = mutableStateOf(false)
    private val correction = mutableStateOf(AngularCorrectionUnit.MOA)
    private lateinit var composition: CompositionData
    private var composedResult: BallisticTrajectoryResult? = null

    // Analytic fixture: metric deviations [-50s,+50s] give padded ticks
    // [-54s,-27s,0,+27s,+54s]; distance 400s gives ticks [0,100s,...,400s].
    // This independently states labels, never models map insertion/retention.
    private fun result(epoch: Int, imperial: Boolean = false): BallisticTrajectoryResult {
        val s = (epoch + 1).toFloat()
        val point = DenseTrajectoryPoint(0f, -50f*s, -50f*s, 555f, 1821f, 432f, 4.2f, 1.2f)
        return BallisticTrajectoryResult(
            BallisticTrajectoryParams(unitSystem = if (imperial) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC),
            emptyList(), listOf(point, point.copy(distance = 400f*s, deviationCm = 50f*s, deviationInches = 50f*s)),
            null, 100f, 50f, 0f
        )
    }

    private fun labels(epoch: Int, imperial: Boolean = false): Set<String> {
        val s = epoch + 1
        val distance = if (imperial) "yd" else "m"
        val deviation = if (imperial) "in" else "cm"
        return setOf("-${54*s}", "-${27*s}", "0 $deviation", "+${27*s}", "+${54*s}") +
            (0..4).map { "${it*100*s}$distance" }
    }

    private fun setup() {
        Locale.setDefault(Locale.US)
        rule.setContent {
            val data = currentComposer.compositionData
            val rendered = current.value
            SideEffect { composition = data; composedResult = rendered }
            MaterialTheme(colorScheme = lightColorScheme(onSurfaceVariant = if (changedStyle.value) Color.Red else Color.Blue)) {
                key("W15_ACTUAL_CHART_ONLY") {
                    if (shown.value) BallisticTrajectoryChart(rendered, Modifier.width(400.dp), correction.value)
                }
            }
        }
    }

    private data class Snapshot(val identity: Int, val keys: Set<String>, val losKey: String, val provenance: String)

    private fun actualMaps(): List<Pair<Map<*, *>, String>> {
        val seen = Collections.newSetFromMap(IdentityHashMap<Map<*, *>, Boolean>())
        val found = mutableListOf<Pair<Map<*, *>, String>>()
        fun visit(group: CompositionGroup, ancestors: String) {
            val source = ancestors + "/" + (group.sourceInfo ?: "group:${group.key}")
            group.data.forEach { slot ->
                if (slot is Map<*, *> && slot.isNotEmpty() && seen.add(slot) &&
                    slot.keys.all { it is String } && slot.values.all { it is TextLayoutResult } &&
                    slot.keys.any { (it as String).startsWith("los_") }) found += slot to source
            }
            group.compositionGroups.forEach { visit(it, source) }
        }
        composition.compositionGroups.forEach { visit(it, "root") }
        return found
    }

    private fun drawAndRead(epoch: Int, imperial: Boolean = false): Snapshot {
        rule.waitForIdle()
        // Native capture forces the actual production Canvas draw, not just a SideEffect.
        val image = rule.onNodeWithTag("trajectory_plot").captureToImage()
        assertTrue("NOT_REACHED: plot must be drawn", image.width > 0 && image.height > 0)
        return rule.runOnIdle {
            assertSame("NOT_REACHED: requested result did not compose", current.value, composedResult)
            val candidates = actualMaps()
            assertEquals("NOT_REACHED: require exactly one actual LOS/TextLayoutResult map", 1, candidates.size)
            val (map, provenance) = candidates.single()
            assertTrue("NOT_REACHED: cache slot lacks actual-chart-only keyed provenance: $provenance", provenance.contains("group:W15_ACTUAL_CHART_ONLY/"))
            val keys = map.keys.map { it as String }.toSet()
            val los = keys.single { it.startsWith("los_") }
            assertEquals("NOT_REACHED: LOS layout must contain its localized text", los.removePrefix("los_"), (map[los] as TextLayoutResult).layoutInput.text.text)
            labels(epoch, imperial).forEach { key ->
                assertTrue("NOT_REACHED: actual draw missing current cohort label $key", keys.contains(key))
                assertEquals("NOT_REACHED: key/layout mismatch", key, (map[key] as TextLayoutResult).layoutInput.text.text)
            }
            Snapshot(System.identityHashCode(map), keys, los, provenance)
        }
    }

    private fun log(epoch: Int, snapshot: Snapshot, imperial: Boolean = false) {
        println("W15_CACHE epoch=$epoch imperial=$imperial identity=${snapshot.identity} count=${snapshot.keys.size} obsolete=${(snapshot.keys - labels(epoch, imperial) - snapshot.losKey).sorted()} keys=${snapshot.keys.sorted()} source=${snapshot.provenance}")
    }

    private fun cohorts(): List<Pair<Int, Snapshot>> {
        val observations = mutableListOf<Pair<Int, Snapshot>>()
        setup()
        for (epoch in 0..64) {
            if (epoch > 0) rule.runOnIdle { current.value = result(epoch) }
            val snapshot = drawAndRead(epoch)
            if (epoch in setOf(0, 1, 8, 32, 64)) { log(epoch, snapshot); observations += epoch to snapshot }
        }
        return observations
    }

    @Test fun recordsActualCurrentCacheAcross64ResultUpdates() {
        val observations = cohorts()
        assertEquals(listOf(0, 1, 8, 32, 64), observations.map { it.first })
        assertEquals("Unchanged style must retain one actual cache identity", 1, observations.map { it.second.identity }.toSet().size)
    }

    @Test fun currentEpochCachePolicyRejectsObsoleteKeysAndMoreThan11Entries() {
        val observations = cohorts()
        val violations = observations.mapNotNull { (epoch, snapshot) ->
            val obsolete = snapshot.keys - labels(epoch) - snapshot.losKey
            if (snapshot.keys.size > 11 || obsolete.isNotEmpty()) "epoch=$epoch count=${snapshot.keys.size} obsolete=${obsolete.sorted()}" else null
        }
        assertTrue("Predeclared current-epoch software cache ownership policy: $violations", violations.isEmpty())
    }

    @Test fun repeatedSameResultDrawsDoNotInventLabels() {
        setup(); val before = drawAndRead(0)
        repeat(8) {
            rule.runOnIdle { correction.value = if (it % 2 == 0) AngularCorrectionUnit.MIL else AngularCorrectionUnit.MOA }
            val after = drawAndRead(0)
            assertEquals(before.identity, after.identity); assertEquals(before.keys, after.keys)
        }
        log(0, before)
    }

    @Test fun distinctResultsWithIdenticalFormattedAxisLabelsDoNotGrowCache() {
        setup(); val before = drawAndRead(0)
        repeat(8) {
            rule.runOnIdle { current.value = result(0).copy(apexDistance = 101f + it) }
            val after = drawAndRead(0)
            assertEquals(before.identity, after.identity); assertEquals(before.keys, after.keys)
        }
        log(0, before)
    }

    @Test fun styleReplacementCreatesFreshCurrentLabelCache() {
        setup(); drawAndRead(0)
        rule.runOnIdle { current.value = result(8) }; val old = drawAndRead(8)
        rule.runOnIdle { changedStyle.value = true }; val fresh = drawAndRead(8)
        assertNotEquals(old.identity, fresh.identity)
        assertEquals(labels(8) + fresh.losKey, fresh.keys)
        log(8, old); log(8, fresh)
    }

    @Test fun disposalAndRemountCreateFreshCacheWithoutClaimingGarbageCollection() {
        setup(); val old = drawAndRead(0)
        rule.runOnIdle { shown.value = false }; rule.waitForIdle()
        rule.runOnIdle { assertTrue("Disposed cache must leave composition slots", actualMaps().isEmpty()) }
        rule.runOnIdle { current.value = result(8); shown.value = true }
        val fresh = drawAndRead(8)
        assertNotEquals(old.identity, fresh.identity)
        assertEquals(labels(8) + fresh.losKey, fresh.keys)
        log(0, old); log(8, fresh)
    }

    @Test fun metricImperialReplacementDrawsActualUnitLabels() {
        setup(); val metric = drawAndRead(0)
        rule.runOnIdle { current.value = result(0, imperial = true) }
        val imperial = drawAndRead(0, imperial = true)
        assertEquals(metric.identity, imperial.identity)
        assertEquals(current.value.denseCurvePoints, result(0).denseCurvePoints)
        log(0, metric); log(0, imperial, imperial = true)
    }
}
