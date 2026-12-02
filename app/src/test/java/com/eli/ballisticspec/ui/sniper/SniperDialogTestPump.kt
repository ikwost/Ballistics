package com.eli.ballisticspec.ui.sniper

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertTrue
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import java.util.concurrent.TimeUnit

internal fun ComposeContentTestRule.pumpDialogFrames(rootView: View? = null, frames: Int = 60) {
    repeat(frames) {
        runOnUiThread { Snapshot.sendApplyNotifications() }
        mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
        runOnUiThread {
            collectAttachedDialogOwners(rootView).forEach { it.measureAndLayoutForTest() }
        }
    }
    waitForIdle()
}

internal fun SemanticsNodeInteraction.setDialogText(
    rule: ComposeContentTestRule,
    value: String,
    rootView: View? = null
) {
    var accepted = false
    performSemanticsAction(SemanticsActions.SetText) { setText ->
        accepted = setText(AnnotatedString(value))
    }
    assertTrue("SetText callback must accept value <$value>", accepted)
    rule.pumpDialogFrames(rootView)
}

private fun collectAttachedDialogOwners(rootView: View?): List<ViewRootForTest> {
    val owners = linkedSetOf<ViewRootForTest>()
    if (rootView is ViewRootForTest && rootView.view.isAttachedToWindow) {
        owners.add(rootView)
    }
    ShadowDialog.getShownDialogs()
        .filter { it.isShowing }
        .forEach { dialog ->
            val decor = dialog.window?.peekDecorView() ?: return@forEach
            val queue = ArrayDeque<View>()
            queue.add(decor)
            var visited = 0
            while (queue.isNotEmpty() && visited < 256) {
                val view = queue.removeFirst()
                visited++
                if (view is ViewRootForTest && view.view.isAttachedToWindow) {
                    owners.add(view)
                }
                if (view is ViewGroup) {
                    repeat(view.childCount) { queue.addLast(view.getChildAt(it)) }
                }
            }
        }
    return owners.toList()
}
