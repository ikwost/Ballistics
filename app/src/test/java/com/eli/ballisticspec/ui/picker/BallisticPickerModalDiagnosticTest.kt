package com.eli.ballisticspec.ui.picker

import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eli.ballisticspec.core.ui.components.picker.BallisticPickerBottomSheet
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/** Test-only observation; no manual dismissal or private callbacks. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticPickerModalDiagnosticTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun captureActualModalActionsAndDispatcher() {
        val shown = mutableStateOf(true)
        val events = mutableListOf<String>()
        rule.setContent { MaterialTheme {
            if (shown.value) BallisticPickerBottomSheet("Picker fixture", persistentListOf(10f,25.5f,50f),25.5f,{it.toString()},
                { events.add("selected:${it.toRawBits()}") }, {events.add("dismiss"); shown.value=false})
        } }
        rule.waitForIdle()
        val text = buildString {
            appendLine("Configured Robolectric: 4.17, SDK34 mdpi NATIVE")
            rule.runOnIdle {
                val dialog = ShadowDialog.getLatestDialog()
                appendLine("Latest actual dialog: ${dialog?.javaClass?.name}")
                appendLine("Public dispatcher owner: ${dialog is OnBackPressedDispatcherOwner}")
                var type: Class<*>? = dialog?.javaClass
                while (type != null) { appendLine("Superclass: ${type.name}"); type = type.superclass }
            }
            for (unmerged in listOf(false, true)) {
                appendLine("UNMERGED=$unmerged")
                val nodes = rule.onAllNodes(SemanticsMatcher("all nodes") { true }, useUnmergedTree=unmerged).fetchSemanticsNodes()
                for (node in nodes) appendLine("node=${node.id} parent=${node.parent?.id} bounds=${node.boundsInRoot} config=${node.config}")
            }
            appendLine("Events before dispatch: $events")
        }
        val workspace = Path.of(System.getProperty("user.dir")).let { if (it.fileName.toString() == "app") it.parent else it }
        val outputDir = workspace.resolve("build/test-evidence")
        Files.createDirectories(outputDir)
        Files.writeString(outputDir.resolve("o05-modal-actual-semantics.txt"), text,
            Charsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)
        println(text)
    }
}
