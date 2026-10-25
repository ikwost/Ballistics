package com.eli.ballisticspec.ui.sniper

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit

/** Actual HUD modal coverage; Compose/Android frames leave VM debounce time at zero. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperRangeCardModalCoverageTest {
    @get:Rule val rule = createComposeRule()

    private data class HudFixture(
        val model: SniperViewModel,
        val before: SniperUiState,
        val added: MutableList<SniperUiAction.AddRangeCardTarget>,
        val scheduler: TestCoroutineScheduler,
        val metric: Boolean,
        val hudOwner: ViewRootForTest
    )

    private fun withHud(metric: Boolean = true, portrait: Boolean = true, check: (HudFixture) -> Unit) {
        rule.mainClock.autoAdvance = false
        val dispatcher = StandardTestDispatcher()
        val calculate = mockk<CalculateSniperSolutionUseCase>()
        val observe = mockk<ObserveActiveProfileUseCase>()
        val sensors = mockk<DeviceSensorRepository>()
        val settings = mockk<UserSettingsRepository>()
        every { observe() } returns flowOf(null)
        every { sensors.observeSensors() } returns emptyFlow()
        every { settings.userSettings } returns flowOf(UserSettings(distanceUnit = if (metric) DistanceUnit.METERS else DistanceUnit.YARDS))
        val added = mutableListOf<SniperUiAction.AddRangeCardTarget>()
        var vm: SniperViewModel? = null
        Dispatchers.setMain(dispatcher)
        try {
            val model = SniperViewModel(
                observe, calculate, GetReticleDefinitionsUseCase(), sensors,
                mockk(relaxed = true), dispatcher, userSettingsRepository = settings
            )
            vm = model
            // Leave the initial 30ms calculation pending: these modal assertions exercise no solver.
            dispatcher.scheduler.runCurrent()
            model.onAction(SniperUiAction.SetDisplayMode(ReticleDisplayMode.RANGE_CARD_VIEW))
            val before = model.uiState.value
            assertEquals(metric, before.isMetric)
            assertNull(before.activeProfile)
            assertTrue(before.rangeCardTargets.isEmpty())

            var density = Float.NaN
            var hudView: View? = null
            rule.setContent {
                val state by model.uiState.collectAsState()
                val scale = LocalDensity.current.density
                val view = LocalView.current
                SideEffect { density = scale; hudView = view }
                MaterialTheme {
                    SniperHudScreen(state, { action ->
                        if (action is SniperUiAction.AddRangeCardTarget) added.add(action)
                        model.onAction(action)
                    }, {})
                }
            }
            rule.mainClock.advanceTimeByFrame()
            val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
            println("MODAL_SMOKE_LAYOUT root=$root density=$density")
            assertTrue(density.isFinite() && density > 0f)
            assertTrue(root.width.isFinite() && root.height.isFinite() && root.width > 0f && root.height > 0f)
            assertEquals("measured actual HUD width branch", portrait, root.width / density <= 600f)

            val owner = requireNotNull(hudView) as? ViewRootForTest
            assertNotNull("actual HUD LocalView implements public ViewRootForTest", owner)
            check(HudFixture(model, before, added, dispatcher.scheduler, metric, requireNotNull(owner)))
            assertEquals("VM debounce time was not advanced by Compose frames", 0L, dispatcher.scheduler.currentTime)
            coVerify(exactly = 0) {
                calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any())
            }
        } finally {
            vm?.viewModelScope?.cancel()
            dispatcher.scheduler.runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun smokeCancelOpensAndDismissesActualHudDialog() = withHud { fixture ->
        openDialog(fixture)
        clickDialogControl(fixture, "Cancel")
        assertDismissed()
        assertUnchanged(fixture)
    }

    @Test fun nanDistanceRetainsDialogAndRecovers() = rejectAndRecover("NaN")
    @Test fun positiveInfinityDistanceRetainsDialogAndRecovers() = rejectAndRecover("Infinity")
    @Test fun negativeInfinityDistanceRetainsDialogAndRecovers() = rejectAndRecover("-Infinity")
    @Test fun positiveZeroDistanceRetainsDialogAndRecovers() = rejectAndRecover("0")
    @Test fun negativeZeroDistanceRetainsDialogAndRecovers() = rejectAndRecover("-0")
    @Test fun negativeDistanceRetainsDialogAndRecovers() = rejectAndRecover("-1")
    @Test fun nanInclineRetainsDialogAndRecovers() = rejectAndRecover(angle = "NaN")
    @Test fun positiveInfinityInclineRetainsDialogAndRecovers() = rejectAndRecover(angle = "Infinity")
    @Test fun negativeInfinityInclineRetainsDialogAndRecovers() = rejectAndRecover(angle = "-Infinity")

    @Test fun malformedFallbackPreservesRawName() = withHud { fixture ->
        openDialog(fixture)
        editField(fixture, "Target Name (e.g. T1, Alpha)", "  raw name  ")
        editField(fixture, distanceLabel(fixture), "bad")
        editField(fixture, "Look Angle / Incline (degrees)", "bad")
        clickDialogControl(fixture, "Add")
        assertAdded(fixture, "  raw name  ", 500f, 0f, "500m")
    }

    @Test fun imperialFiveHundredYardsEmitsCanonicalMetres() = withHud(metric = false) { fixture ->
        openDialog(fixture)
        editField(fixture, distanceLabel(fixture), "500")
        clickDialogControl(fixture, "Add")
        assertAdded(fixture, "T1", 457.2f, 0f, "500yd", 5e-5f)
    }

    @Test @Config(sdk = [34], qualifiers = "w1400dp-h900dp")
    fun landscapeValidAddUsesActualHudCallback() = withHud(portrait = false) { fixture ->
        openDialog(fixture)
        editField(fixture, distanceLabel(fixture), "400")
        clickDialogControl(fixture, "Add")
        assertAdded(fixture, "T1", 400f, 0f, "400m")
    }

    @Test @Config(sdk = [34], qualifiers = "w1400dp-h900dp")
    fun landscapeNanDistanceRetainsDialogAndRecovers() = rejectAndRecover("NaN", portrait = false)

    private fun rejectAndRecover(distance: String = "400", angle: String = "0", portrait: Boolean = true) = withHud(portrait = portrait) { fixture ->
        openDialog(fixture)
        editField(fixture, distanceLabel(fixture), distance)
        editField(fixture, "Look Angle / Incline (degrees)", angle)
        clickDialogControl(fixture, "Add")
        readUi {
            rule.onAllNodes(isDialog(), useUnmergedTree = true).assertCountEquals(1)
            rule.onNode(hasText("Add Target Stage") and hasAnyAncestor(isDialog()), useUnmergedTree = true).assertExists()
        }
        assertEditable(fixture, distanceLabel(fixture), distance)
        assertEditable(fixture, "Look Angle / Incline (degrees)", angle)
        assertEditable(fixture, "Target Name (e.g. T1, Alpha)", "T1")
        assertUnchanged(fixture)
        editField(fixture, distanceLabel(fixture), "400")
        editField(fixture, "Look Angle / Incline (degrees)", "0")
        clickDialogControl(fixture, "Add")
        assertAdded(fixture, "T1", 400f, 0f, "400m")
    }

    private fun distanceLabel(fixture: HudFixture) = if (fixture.metric) "Distance (meters)" else "Distance (yards)"

    private fun openDialog(fixture: HudFixture) {
        rule.onNodeWithText("Add Target").assertIsEnabled().performClick()
        pump(fixture, "open")
    }

    private fun pump(fixture: HudFixture, label: String) {
        rule.runOnUiThread {
            captureAndroidHost("before-$label-pump")
            captureOwners(fixture, "before-$label-pump")
            capturePendingWork("before-$label-pump")
        }
        repeat(60) { advanceServicedFrame(fixture) }
        assertEquals("VM debounce time stays zero after $label pumping", 0L, fixture.scheduler.currentTime)
        rule.runOnUiThread { captureAndroidHost("after-$label-pump") }
        awaitHostIdle(fixture, "after-$label-pump")
    }

    private fun clickDialogControl(fixture: HudFixture, control: String) {
        val first = readUi { captureDialogPlacement("$control-first", control) }
        advanceServicedFrame(fixture)
        readUi {
            val second = captureDialogPlacement("$control-second", control)
            assertEquals("title and $control remain placed identically across one serviced frame", first, second)
        }
        // State-changing actions are outside every read-only implicit-wait suppression block.
        awaitHostIdle(fixture, "before-$control-click")
        rule.onNode(hasText(control) and hasAnyAncestor(isDialog()), useUnmergedTree = true).performClick()
        pump(fixture, control)
    }

    private fun <T> readUi(check: () -> T): T = rule.runOnUiThread {
        rule.runWithoutImplicitWait {
            capturePendingWork("before-read")
            val result = check()
            capturePendingWork("after-read")
            result
        }
    }

    // The observed exact label leaf must lead to one actual public editable ancestor.
    private fun fieldNode(label: String) = run {
        val labels = rule.onAllNodes(hasText(label) and hasAnyAncestor(isDialog()), useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("unique exact dialog field label $label", 1, labels.size)
        val ancestors = generateSequence(labels.single().parent) { it.parent }
            .filter { it.config.contains(SemanticsActions.SetText) }.toList()
        assertEquals("unique SetText ancestor for $label", 1, ancestors.size)
        val field = ancestors.single()
        assertTrue("$label editable ancestor attached", field.layoutInfo.isAttached)
        assertTrue("$label editable ancestor placed", field.layoutInfo.isPlaced)
        assertTrue("$label exposes EditableText", field.config.contains(SemanticsProperties.EditableText))
        val bounds = field.boundsInRoot
        assertTrue("$label finite positive field geometry", bounds.left.isFinite() && bounds.top.isFinite() &&
            bounds.right.isFinite() && bounds.bottom.isFinite() && bounds.width > 0f && bounds.height > 0f)
        println("MODAL_FIELD_STATE label=$label focused=${field.config.getOrNull(SemanticsProperties.Focused)} bounds=$bounds")
        field
    }

    private fun editField(fixture: HudFixture, label: String, value: String) {
        val placement = stableField(fixture, label)
        awaitHostIdle(fixture, "before-SetText-$label")
        var accepted = false
        rule.onNode(SemanticsMatcher("observed editable ancestor for $label") { it.id == placement.id }, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetText) { setText -> accepted = setText(AnnotatedString(value)) }
        assertTrue("actual SetText callback accepts $label", accepted)
        pump(fixture, "edit-$label")
        assertEditable(fixture, label, value)
    }

    private data class FieldPlacement(val id: Int, val bounds: Rect, val editable: String, val focused: Boolean?)

    private fun stableField(fixture: HudFixture, label: String): FieldPlacement {
        fun snapshot(): FieldPlacement = readUi {
            val field = fieldNode(label)
            val text = field.config[SemanticsProperties.EditableText].text
            val focused = field.config.getOrNull(SemanticsProperties.Focused)
            println("MODAL_FIELD label=$label id=${field.id} editable=<$text> focused=$focused")
            FieldPlacement(field.id, field.boundsInRoot, text, focused)
        }
        val first = snapshot()
        advanceServicedFrame(fixture)
        val second = snapshot()
        assertEquals("field $label remains stable across one serviced frame", first, second)
        return second
    }

    private fun assertEditable(fixture: HudFixture, label: String, expected: String) {
        assertEquals("complete current EditableText for $label", expected, stableField(fixture, label).editable)
    }

    private fun assertUnchanged(fixture: HudFixture) = rule.runOnUiThread {
        assertTrue("no AddRangeCardTarget action before VM forwarding", fixture.added.isEmpty())
        assertEquals("whole observable VM state preserved", fixture.before, fixture.model.uiState.value)
        assertTrue(fixture.model.uiState.value.rangeCardTargets.isEmpty())
    }

    private fun assertDismissed() = readUi {
        capturePendingWork("after-dismissal")
        rule.onAllNodes(isDialog(), useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithText("Add Target Stage", useUnmergedTree = true).assertDoesNotExist()
    }

    private fun assertAdded(fixture: HudFixture, name: String, metres: Float, angle: Float, renderedRange: String, tolerance: Float = 0f) {
        assertDismissed()
        rule.runOnUiThread {
            assertEquals("exactly one intercepted Add action", 1, fixture.added.size)
            val action = fixture.added.single()
            assertEquals(name, action.name)
            assertEquals(metres, action.distanceMeters, tolerance)
            assertEquals(angle, action.lookAngleDegrees, 0f)
            val cards = fixture.model.uiState.value.rangeCardTargets
            assertEquals("exactly one stored card", 1, cards.size)
            assertEquals(name, cards.single().name)
            assertEquals(metres, cards.single().distanceMeters, tolerance)
            assertEquals(angle, cards.single().lookAngleDegrees, 0f)
        }
        readUi {
            val nameNode = rule.onNodeWithText(name, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode()
            val cards = generateSequence(nameNode.parent) { it.parent }
                .filter { it.config.contains(SemanticsActions.OnClick) }.toList()
            assertEquals("rendered name has one clickable card ancestor", 1, cards.size)
            val cardId = cards.single().id
            val sameCard = hasAnyAncestor(SemanticsMatcher("actual card containing $name") { it.id == cardId })
            rule.onNode(hasText(renderedRange) and sameCard, useUnmergedTree = true).assertIsDisplayed()
        }
    }

    private data class DialogPlacement(val titleId: Int, val controlId: Int, val titleBounds: Rect, val controlBounds: Rect)

    private fun advanceServicedFrame(fixture: HudFixture) {
        rule.runOnUiThread {
            Snapshot.sendApplyNotifications()
            // Auxiliary dispatcher drain at the same virtual instant, without a cause claim.
            fixture.scheduler.runCurrent()
            assertEquals("auxiliary dispatch stays before 30ms debounce", 0L, fixture.scheduler.currentTime)
        }
        rule.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
        rule.runOnUiThread {
            liveOwners(fixture).filter { it.view.isAttachedToWindow }.forEach { it.measureAndLayoutForTest() }
            assertEquals("owner servicing preserves VM virtual time", 0L, fixture.scheduler.currentTime)
        }
    }

    // Only the captured actual HUD owner and public trees of showing dialogs are inspected.
    private fun liveOwners(fixture: HudFixture): List<ViewRootForTest> {
        val owners = linkedSetOf(fixture.hudOwner)
        val dialogs = ShadowDialog.getShownDialogs().filter { it.isShowing }
        assertTrue("bounded showing-dialog inventory", dialogs.size <= 4)
        var visited = 0
        dialogs.forEach { dialog ->
            val decor = dialog.window?.peekDecorView()
            if (decor != null) {
                val queue = ArrayDeque<View>()
                queue.add(decor)
                while (queue.isNotEmpty()) {
                    assertTrue("bounded public dialog View traversal", visited < 256)
                    val view = queue.removeFirst()
                    visited++
                    if (view is ViewRootForTest) owners.add(view)
                    if (view is ViewGroup) {
                        assertTrue("bounded public dialog child inventory", queue.size + view.childCount <= 256)
                        repeat(view.childCount) { queue.addLast(view.getChildAt(it)) }
                    }
                }
            }
        }
        return owners.toList()
    }

    private fun captureOwners(fixture: HudFixture, label: String): List<ViewRootForTest> {
        val owners = liveOwners(fixture)
        println("MODAL_OWNER_INVENTORY snapshot=$label owners=${owners.size}")
        owners.forEachIndexed { index, owner ->
            val view = owner.view
            println("MODAL_OWNER snapshot=$label index=$index class=${owner.javaClass.name} attached=${view.isAttachedToWindow} resumed=${owner.isLifecycleInResumedState} width=${view.width} height=${view.height} visibility=${view.visibility} layoutRequested=${view.isLayoutRequested} pendingMeasureOrLayout=${owner.hasPendingMeasureOrLayout}")
        }
        return owners
    }

    private fun awaitHostIdle(fixture: HudFixture, label: String) {
        rule.runOnUiThread {
            val owners = captureOwners(fixture, label)
            capturePendingWork(label)
            assertTrue("actual HUD owner stays attached before normal idling", fixture.hudOwner.view.isAttachedToWindow)
            owners.filter { it.view.isAttachedToWindow }.forEach { owner ->
                assertFalse("no actual owner layout work before normal idling at $label", owner.hasPendingMeasureOrLayout)
            }
        }
        // Ordinary synchronization remains active before any subsequent SetText/click.
        rule.waitForIdle()
        assertEquals("normal idling preserves VM debounce time at $label", 0L, fixture.scheduler.currentTime)
    }

    private fun captureAndroidHost(label: String) {
        val looper = shadowOf(Looper.getMainLooper())
        val dialogs = ShadowDialog.getShownDialogs()
        println("MODAL_SMOKE_ANDROID snapshot=$label looperIdle=${looper.isIdle} nextTask=${looper.nextScheduledTaskTime} shownDialogs=${dialogs.size}")
        dialogs.take(4).forEachIndexed { index, dialog ->
            val decor = dialog.window?.peekDecorView()
            println("MODAL_SMOKE_WINDOW snapshot=$label index=$index showing=${dialog.isShowing} decorPresent=${decor != null} attached=${decor?.isAttachedToWindow} width=${decor?.width} height=${decor?.height} visibility=${decor?.visibility} layoutRequested=${decor?.isLayoutRequested}")
        }
    }

    private fun capturePendingWork(label: String) {
        val recomposers = Recomposer.runningRecomposers.value
        println("MODAL_SMOKE_PENDING snapshot=$label rulePending=${rule.hasPendingWork()} recomposers=${recomposers.size}")
        recomposers.take(8).forEachIndexed { index, info ->
            println("MODAL_SMOKE_RECOMPOSER snapshot=$label index=$index hasPendingWork=${info.hasPendingWork} changeCount=${info.changeCount}")
        }
    }

    // Called only on the UI thread inside the public implicit-wait suppression scope.
    private fun captureDialogPlacement(label: String, control: String): DialogPlacement {
        capturePendingWork(label)
        val nodes = rule.onAllNodes(isDialog() or hasAnyAncestor(isDialog()), useUnmergedTree = true)
            .fetchSemanticsNodes()
        println("MODAL_SMOKE_DIALOG snapshot=$label nodes=${nodes.size}; boundedFirst=24")
        nodes.take(24).forEach { node ->
            val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
            val editable = node.config.getOrNull(SemanticsProperties.EditableText)?.text
            println("MODAL_SMOKE_NODE snapshot=$label id=${node.id} parent=${node.parent?.id} attached=${node.layoutInfo.isAttached} placed=${node.layoutInfo.isPlaced} bounds=${node.boundsInRoot} text=$text editable=$editable setText=${node.config.contains(SemanticsActions.SetText)} click=${node.config.contains(SemanticsActions.OnClick)}")
        }
        rule.onAllNodes(isDialog(), useUnmergedTree = true).assertCountEquals(1)
        fun placedText(text: String): Pair<Int, Rect> {
            val matcher = hasText(text) and hasAnyAncestor(isDialog())
            val matches = rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
            assertEquals("unique dialog $text at $label", 1, matches.size)
            val node = matches.single()
            assertTrue("$text attached at $label", node.layoutInfo.isAttached)
            assertTrue("$text placed at $label", node.layoutInfo.isPlaced)
            rule.onNode(matcher, useUnmergedTree = true).assertIsDisplayed()
            val bounds = node.boundsInRoot
            println("MODAL_SMOKE_PLACEMENT snapshot=$label text=$text id=${node.id} bounds=$bounds")
            assertTrue(bounds.left.isFinite() && bounds.top.isFinite() && bounds.right.isFinite() && bounds.bottom.isFinite())
            assertTrue("$text positive geometry at $label", bounds.width > 0f && bounds.height > 0f)
            return node.id to bounds
        }
        val title = placedText("Add Target Stage")
        val button = placedText(control)
        return DialogPlacement(title.first, button.first, title.second, button.second)
    }
}
