package com.eli.ballisticspec.ui.ballistics

import android.content.res.Configuration
import android.os.LocaleList as AndroidLocaleList
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList as TextLocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.robolectric.RuntimeEnvironment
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
    private val previousFormatLocale = Locale.getDefault(Locale.Category.FORMAT)
    private val previousDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY)
    private val previousAndroidLocales = AndroidLocaleList.getDefault()
    @After fun restoreLocale() {
        AndroidLocaleList.setDefault(previousAndroidLocales)
        Locale.setDefault(previousLocale)
        Locale.setDefault(Locale.Category.DISPLAY, previousDisplayLocale)
        Locale.setDefault(Locale.Category.FORMAT, previousFormatLocale)
    }
    private val density = mutableStateOf(Density(1f, 1f))
    private val direction = mutableStateOf(LayoutDirection.Ltr)
    private val context = RuntimeEnvironment.getApplication()
    private val resolver = mutableStateOf(createFontFamilyResolver(context))
    private fun resources(locale: Locale) = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocale(locale) }
    ).resources
    private val localizedResources = mutableStateOf(resources(Locale.US))
    private var observedTextLocales: TextLocaleList? = null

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
        AndroidLocaleList.setDefault(AndroidLocaleList(Locale.US))
        Locale.setDefault(Locale.US)
        rule.setContent {
            val data = currentComposer.compositionData
            val rendered = current.value
            val correctionUnit = correction.value
            val textLocales = TextLocaleList.current
            SideEffect { composition = data; composedResult = rendered; observedTextLocales = textLocales }
            CompositionLocalProvider(
                LocalDensity provides density.value,
                LocalLayoutDirection provides direction.value,
                LocalFontFamilyResolver provides resolver.value,
                LocalResources provides localizedResources.value
            ) {
            MaterialTheme(colorScheme = lightColorScheme(onSurfaceVariant = if (changedStyle.value) Color.Red else Color.Blue)) {
                key("W15_ACTUAL_CHART_ONLY") {
                    if (shown.value) BallisticTrajectoryChart(rendered, Modifier.width(400.dp), correctionUnit)
                }
            }
            }
        }
    }

    private data class Snapshot(val map: Map<*, *>, val keys: Set<String>, val losKey: String, val provenance: String) {
        val identity get() = System.identityHashCode(map)
    }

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

    private fun drawAndRead(epoch: Int, imperial: Boolean = false, axisLabels: Set<String> = labels(epoch, imperial), losText: String = "Line of Sight (LOS)"): Snapshot {
        rule.waitForIdle()
        // Cached Robolectric forceRedraw is a no-op: capture alone is not redraw evidence.
        // Fresh actual map + current layouts, or a unique new maximum-X key, qualify a draw.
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
            assertEquals("Localized LOS must be independently expected", "los_$losText", los)
            axisLabels.forEach { key ->
                assertTrue("NOT_REACHED: actual draw missing current cohort label $key", keys.contains(key))
                assertEquals("NOT_REACHED: key/layout mismatch", key, (map[key] as TextLayoutResult).layoutInput.text.text)
            }
            assertEquals("Only the current analytic cohort may be retained", axisLabels + los, keys)
            assertTrue("The analytic cohort has at most five Y + five X + one LOS entries", keys.size <= 11)
            map.values.forEach { value ->
                val input = (value as TextLayoutResult).layoutInput
                assertEquals(density.value.density, input.density.density, 0f)
                assertEquals(density.value.fontScale, input.density.fontScale, 0f)
                assertEquals(direction.value, input.layoutDirection)
                assertSame(resolver.value, input.fontFamilyResolver)
            }
            Snapshot(map, keys, los, provenance)
        }
    }

    private fun log(epoch: Int, snapshot: Snapshot, imperial: Boolean = false) {
        println("W15_CACHE epoch=$epoch imperial=$imperial identity=${snapshot.identity} count=${snapshot.keys.size} obsolete=${(snapshot.keys - labels(epoch, imperial) - snapshot.losKey).sorted()} keys=${snapshot.keys.sorted()} source=${snapshot.provenance}")
    }

    private fun cohorts(): List<Pair<Int, Snapshot>> {
        val observations = mutableListOf<Pair<Int, Snapshot>>()
        setup()
        var previous: Snapshot? = null
        for (epoch in 0..64) {
            if (epoch > 0) rule.runOnIdle { current.value = result(epoch) }
            val snapshot = drawAndRead(epoch)
            previous?.let { assertNotSame("Every changed result must replace the actual map", it.map, snapshot.map) }
            previous = snapshot
            if (epoch in setOf(0, 1, 8, 32, 64)) { log(epoch, snapshot); observations += epoch to snapshot }
        }
        return observations
    }

    @Test fun recordsActualCurrentCacheAcross64ResultUpdates() {
        val observations = cohorts()
        assertEquals(listOf(0, 1, 8, 32, 64), observations.map { it.first })
        assertEquals("Changed result cohorts must have fresh actual maps", 5, observations.map { it.second.identity }.toSet().size)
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
            assertSame(before.map, after.map); assertEquals(before.keys, after.keys)
        }
        log(0, before)
    }

    @Test fun distinctResultsWithIdenticalFormattedAxisLabelsDoNotGrowCache() {
        setup(); val before = drawAndRead(0)
        repeat(8) {
            rule.runOnIdle { current.value = result(0).copy(apexDistance = 101f + it) }
            val after = drawAndRead(0)
            assertNotSame(before.map, after.map); assertEquals(before.keys, after.keys)
        }
        log(0, before)
    }

    @Test fun styleReplacementCreatesFreshCurrentLabelCache() {
        setup(); drawAndRead(0)
        rule.runOnIdle { current.value = result(8) }; val old = drawAndRead(8)
        rule.runOnIdle { changedStyle.value = true }; val fresh = drawAndRead(8)
        assertNotSame(old.map, fresh.map)
        assertEquals(labels(8) + fresh.losKey, fresh.keys)
        log(8, old); log(8, fresh)
    }

    @Test fun disposalAndRemountCreateFreshCacheWithoutClaimingGarbageCollection() {
        setup(); val old = drawAndRead(0)
        rule.runOnIdle { shown.value = false }; rule.waitForIdle()
        rule.runOnIdle { assertTrue("Disposed cache must leave composition slots", actualMaps().isEmpty()) }
        rule.runOnIdle { current.value = result(8); shown.value = true }
        val fresh = drawAndRead(8)
        assertNotSame(old.map, fresh.map)
        assertEquals(labels(8) + fresh.losKey, fresh.keys)
        log(0, old); log(8, fresh)
    }

    @Test fun metricImperialReplacementDrawsActualUnitLabels() {
        setup(); val metric = drawAndRead(0)
        rule.runOnIdle { current.value = result(0, imperial = true) }
        val imperial = drawAndRead(0, imperial = true)
        assertNotSame(metric.map, imperial.map)
        assertEquals(current.value.denseCurvePoints, result(0).denseCurvePoints)
        log(0, metric); log(0, imperial, imperial = true)
    }
    @Test fun densityFontScaleDirectionAndResolverInvalidateSameResultLayouts() {
        setup()
        val exact = current.value
        var before = drawAndRead(0)
        val mutations: List<() -> Unit> = listOf(
            { density.value = Density(1.25f, 1f) },
            { density.value = Density(1.25f, 1.4f) },
            { direction.value = LayoutDirection.Rtl },
            { resolver.value = createFontFamilyResolver(context) }
        )
        mutations.forEachIndexed { index, mutate ->
            rule.runOnIdle { mutate() }
            val fresh = drawAndRead(0)
            assertSame(exact, current.value)
            assertNotSame("Environment mutation $index must replace the actual map", before.map, fresh.map)
            log(0, fresh)
            before = fresh
        }
    }

    @Test fun localizedResourceLosChangesIndependentlyOfUsNumericLocale() {
        setup()
        val exact = current.value
        val old = drawAndRead(0)
        rule.runOnIdle { localizedResources.value = resources(Locale.FRANCE) }
        assertEquals(Locale.US, Locale.getDefault(Locale.Category.FORMAT))
        val french = drawAndRead(0, losText = "Ligne de vis\u00e9e (LOS)")
        assertSame(exact, current.value)
        assertNotSame(old.map, french.map)
        assertFalse(french.keys.contains(old.losKey))
        log(0, french)
    }

    @Test fun textAndNumericLocalesIndependentlyInvalidateSameResultAndResources() {
        setup()
        val exact = current.value
        val exactResources = localizedResources.value
        val old = drawAndRead(0)
        rule.runOnIdle {
            AndroidLocaleList.setDefault(AndroidLocaleList(Locale.FRANCE))
            Locale.setDefault(Locale.Category.FORMAT, Locale.US)
            assertEquals("fr-FR", AndroidLocaleList.getDefault()[0].toLanguageTag())
            correction.value = AngularCorrectionUnit.MIL // force composition to sample non-state platform defaults
        }
        val frenchText = drawAndRead(0)
        assertEquals("fr-FR", observedTextLocales!![0].toLanguageTag())
        assertEquals(Locale.US, Locale.getDefault(Locale.Category.FORMAT))
        assertNotSame(old.map, frenchText.map)
        rule.runOnIdle {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("ar-EG"))
            correction.value = AngularCorrectionUnit.MOA
        }
        // Independent literal digit oracle: only formatted Y labels localize; X uses Int.toString.
        val arabicLabels = setOf("-\u0665\u0664", "-\u0662\u0667", "0 cm", "+\u0662\u0667", "+\u0665\u0664", "0m", "100m", "200m", "300m", "400m")
        val arabicNumeric = drawAndRead(0, axisLabels = arabicLabels)
        assertEquals("fr-FR", observedTextLocales!![0].toLanguageTag())
        assertSame(exact, current.value)
        assertSame(exactResources, localizedResources.value)
        assertNotSame(frenchText.map, arabicNumeric.map)
        assertFalse(arabicNumeric.keys.contains("+54"))
        log(0, frenchText); log(0, arabicNumeric)
    }

}
