package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductionSettingsMigrationLegacyOnlyTest {
    @Test
    fun initializedLegacyUsesOrderedActionsAndRejectsFormerJsonAlias() = runBlocking {
        ProductionSettingsMigrationFixtures.assertLegacyOnly(initialized = true, orderedActions = true) {
            assertEquals(ThemeMode.NIGHT_VISION, it.themeMode)
            assertEquals(AppLanguage.SYSTEM, it.language)
            assertEquals(ProductionSettingsMigrationFixtures.ordered, it.visibleTopBarActions)
        }
    }
}
