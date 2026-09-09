package com.eli.ballisticspec.core.ui

import android.content.Context
import app.cash.turbine.test
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiMessageManagerTest {

    @Test
    fun `showMessage with string literal queues message`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage("Target saved successfully")

            val list = awaitItem()
            assertEquals(1, list.size)
            assertEquals("Target saved successfully", list[0].message)
            assertTrue(list[0].text is UiText.DynamicString)
        }
    }

    @Test
    fun `showMessage ignores duplicate message with identical text while in queue`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage("Calibrate scale first")
            val list1 = awaitItem()
            assertEquals(1, list1.size)

            // Firing the exact same message multiple times should not queue duplicates
            manager.showMessage("Calibrate scale first")
            manager.showMessage("Calibrate scale first")

            expectNoEvents()
            assertEquals(1, manager.messages.value.size)
        }
    }

    @Test
    fun `showMessage allows re-emitting identical message after it has been consumed`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage("Calibrate scale first")
            val list1 = awaitItem()
            assertEquals(1, list1.size)
            val msgId = list1[0].id

            // Consume the message
            manager.onMessageConsumed(msgId)
            val list2 = awaitItem()
            assertEquals(0, list2.size)

            // Re-firing the same message after consumption works normally
            manager.showMessage("Calibrate scale first")
            val list3 = awaitItem()
            assertEquals(1, list3.size)
            assertEquals("Calibrate scale first", list3[0].message)
        }
    }

    @Test
    fun `showMessage with resId and args queues formatted message`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage(12345, "arg1", 42)

            val list = awaitItem()
            assertEquals(1, list.size)
            assertEquals(12345, list[0].messageResId)
            assertEquals(listOf("arg1", 42), list[0].formatArgs)
            assertTrue(list[0].text is UiText.StringResource)

            // Duplicate resId with same args should be ignored
            manager.showMessage(12345, "arg1", 42)
            expectNoEvents()
        }
    }

    @Test
    fun `onMessageConsumed removes specific message from queue`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage("Message 1")
            val list1 = awaitItem()
            assertEquals(1, list1.size)
            val id1 = list1[0].id

            manager.showMessage("Message 2")
            val list2 = awaitItem()
            assertEquals(2, list2.size)

            manager.onMessageConsumed(id1)
            val list3 = awaitItem()
            assertEquals(1, list3.size)
            assertEquals("Message 2", list3[0].message)
        }
    }

    @Test
    fun `AppSnackbarManager queues, deduplicates, and consumes global messages`() = runTest {
        val appManager = AppSnackbarManager()

        appManager.messages.test {
            assertEquals(0, awaitItem().size)

            appManager.showMessage("Scanner connection lost")
            val list1 = awaitItem()
            assertEquals(1, list1.size)
            val msgId = list1[0].id

            // Duplicate ignored
            appManager.showMessage("Scanner connection lost")
            expectNoEvents()

            appManager.onMessageConsumed(msgId)
            val list2 = awaitItem()
            assertEquals(0, list2.size)
        }
    }

    @Test
    fun `UiText DynamicString resolves directly with context`() {
        val context = mockk<Context>()
        val uiText = UiText.DynamicString("Hello World")
        assertEquals("Hello World", uiText.asString(context))
    }

    @Test
    fun `UiText StringResource resolves via context getString`() {
        val context = mockk<Context>()
        every { context.getString(100) } returns "Calibration required"
        every { context.getString(200, "5", "meters") } returns "Distance: 5 meters"

        val simpleText = UiText.StringResource(100)
        assertEquals("Calibration required", simpleText.asString(context))

        val argsText = UiText.StringResource(200, listOf("5", "meters"))
        assertEquals("Distance: 5 meters", argsText.asString(context))
    }

    @Test
    fun `UserMessage secondary constructor preserves legacy fields`() {
        val legacyMsg = UserMessage(
            id = 999L,
            message = "Legacy message",
            messageResId = null,
            formatArgs = emptyList()
        )

        assertEquals(999L, legacyMsg.id)
        assertEquals("Legacy message", legacyMsg.message)
        assertNull(legacyMsg.messageResId)
        assertTrue(legacyMsg.formatArgs.isEmpty())
    }

    @Test
    fun `showMessage with UiSnackbar generic subtypes queues correct visual types`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            val successMsg = UiSnackbar.Success("Saved")
            manager.showMessage(successMsg)
            val list1 = awaitItem()
            assertEquals(1, list1.size)
            assertEquals(com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType.SUCCESS, list1[0].visualType)

            val errorMsg = UiSnackbar.Error("Failed")
            manager.showMessage(errorMsg)
            val list2 = awaitItem()
            assertEquals(2, list2.size)
            assertEquals(com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType.ERROR, list2[1].visualType)
        }
    }

    @Test
    fun `showMessage with custom UiSnackbar subclass preserves equality and generates unique envelope ids`() = runTest {
        val manager = UiMessageManager()

        class TestDomainSnackbar : UiSnackbar(
            resId = 999,
            visualType = com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType.WARNING
        )

        val domainMsg = TestDomainSnackbar()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage(domainMsg)
            val list1 = awaitItem()
            assertEquals(1, list1.size)
            assertEquals(domainMsg, list1[0].snackbar)
            assertEquals(com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType.WARNING, list1[0].visualType)

            // Re-emitting identical message while queued is deduplicated
            manager.showMessage(domainMsg)
            expectNoEvents()

            // Consuming message and re-emitting produces fresh envelope id
            val id1 = list1[0].id
            manager.onMessageConsumed(id1)
            assertEquals(0, awaitItem().size)

            manager.showMessage(domainMsg)
            val list2 = awaitItem()
            assertEquals(1, list2.size)
            assertTrue("Re-emitted envelope must have a new unique ID", list2[0].id != id1)
        }
    }

    @Test
    fun `AppSnackbar catalog instances queue with exact feature-scoped types`() = runTest {
        val manager = UiMessageManager()

        manager.messages.test {
            assertEquals(0, awaitItem().size)

            manager.showMessage(AppSnackbar.Target.CalibrateScaleFirst)
            val list1 = awaitItem()
            assertEquals(1, list1.size)
            assertEquals(AppSnackbar.Target.CalibrateScaleFirst, list1[0].snackbar)
            assertTrue(list1[0].snackbar is AppSnackbar.Target)
            assertEquals(com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType.WARNING, list1[0].visualType)

            manager.showMessage(AppSnackbar.Ballistics.InvalidCustomDistance)
            val list2 = awaitItem()
            assertEquals(2, list2.size)
            assertEquals(AppSnackbar.Ballistics.InvalidCustomDistance, list2[1].snackbar)
            assertTrue(list2[1].snackbar is AppSnackbar.Ballistics)
            assertEquals(com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType.ERROR, list2[1].visualType)
        }
    }
}
