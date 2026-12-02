package com.eli.ballisticspec.data.repository

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductionSettingsMigrationLegacyUninitializedTest {
    @Test
    fun uninitializedLegacyLeavesLocaleDependentFirstInstallDefaults() = runBlocking {
        ProductionSettingsMigrationFixtures.assertLegacyOnly(initialized = false, orderedActions = true) {
            assertEquals(UserSettingsSerializer.defaultValue, it)
        }
    }
}
