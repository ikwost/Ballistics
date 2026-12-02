package com.eli.ballisticspec.ui.navigation

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Saved navigation payload across a destroyed owner, rather than configuration retention. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-xhdpi", application = android.app.Application::class)
class HitFactorLifetimeBoundaryTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var f: HitFactorLifetimeBoundaryFixture

    @Before fun setup() {
        org.koin.core.context.stopKoin()
        f = HitFactorLifetimeBoundaryFixture(compose)
        f.mount()
    }

    @After fun teardown() { if (::f.isInitialized) f.close() }

    @Test fun restoredSavedBUsesOriginalPayloadAndHistoryAHasNoOldOwnerEdits() {
        f.history("savedA")
        val a = f.onlyNewOwner(emptyList())
        f.assertOriginal(a, "savedA", 12.34, 6, "12.34")
        f.edit(a, "7.00")
        f.exit()
        f.history("savedB")
        val b = f.onlyNewOwner(listOf(a))
        f.assertOriginal(b, "savedB", 2.5, 4, "2.50")
        f.edit(b, "3.00")
        val oldA = f.ready(a)
        val oldB = f.ready(b)

        f.saveDestroyAndRestore()

        // No route emission, initialization, action or owner probe precedes these oracles.
        val restoredB = f.onlyNewOwner(emptyList())
        assertNotSame(a, restoredB)
        assertNotSame(b, restoredB)
        f.assertOriginal(restoredB, "savedB", 2.5, 4, "2.50")
        assertNotEquals(oldB, f.ready(restoredB))
        f.assertRenderedB()
        f.assertNoIdLookup()

        // Actual restored back stack must lead to real history and its original A card.
        f.exit()
        f.history("savedA")
        val restoredA = f.onlyNewOwner(listOf(restoredB))
        assertNotSame(a, restoredA)
        assertNotSame(b, restoredA)
        assertNotSame(restoredB, restoredA)
        f.assertOriginal(restoredA, "savedA", 12.34, 6, "12.34")
        assertNotEquals(oldA, f.ready(restoredA))
        f.assertNoIdLookup()
    }

    @Test fun restoredNullIdTransferUsesOriginalPayloadWithoutIdLookup() {
        f.emitInitialNullTransfer()
        val original = f.onlyNewOwner(emptyList())
        f.assertOriginal(original, null, 12.34, 6, "12.34")
        f.edit(original, "7.00")
        val edited = f.ready(original)

        f.saveDestroyAndRestore()

        val restored = f.onlyNewOwner(emptyList())
        assertNotSame(original, restored)
        f.assertOriginal(restored, null, 12.34, 6, "12.34")
        assertNotEquals(edited, f.ready(restored))
        f.assertNoIdLookup()
    }
}
