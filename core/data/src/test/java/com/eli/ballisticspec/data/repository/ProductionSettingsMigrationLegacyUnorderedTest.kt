package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TopBarAction
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductionSettingsMigrationLegacyUnorderedTest {
    @Test
    fun initializedLegacyFallsBackToUnorderedActionsAndReadsValidEnum() = runBlocking {
        ProductionSettingsMigrationFixtures.assertLegacyOnly(initialized = true, orderedActions = false) {
            assertEquals(ThemeMode.SYSTEM, it.themeMode)
            assertEquals(ProductionSettingsMigrationFixtures.newLanguage, it.language)
            assertEquals(setOf(TopBarAction.PHOTO_DROPDOWN, TopBarAction.GRID_TOGGLE),
                it.visibleTopBarActions.toSet())
        }
    }
}
