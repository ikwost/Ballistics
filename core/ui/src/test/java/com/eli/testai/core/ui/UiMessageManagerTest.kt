package com.eli.testai.core.ui

import android.content.Context
import app.cash.turbine.test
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
}
