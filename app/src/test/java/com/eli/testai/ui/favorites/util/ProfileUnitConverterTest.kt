package com.eli.testai.ui.favorites.util

import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.util.UnitConverterUtil
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileUnitConverterTest {

    @Before
    fun setup() {
        mockkObject(UnitConverterUtil)
    }

    @After
    fun teardown() {
        unmockkObject(UnitConverterUtil)
    }

    @Test
    fun `convertYardsToMetersString delegates to UnitConverterUtil`() {
        every { UnitConverterUtil.convertYardsToMetersString(100f) } returns "91.44"
        assertEquals("91.44", ProfileUnitConverter.convertYardsToMetersString(100f))
    }

    @Test
    fun `convertMetersToYardsString delegates to UnitConverterUtil`() {
        every { UnitConverterUtil.convertMetersToYardsString(100f) } returns "109.36"
        assertEquals("109.36", ProfileUnitConverter.convertMetersToYardsString(100f))
    }

    @Test
    fun `formatDistanceValue delegates to UnitConverterUtil`() {
        every { UnitConverterUtil.formatDistanceValue(100f, DistanceUnit.METERS) } returns "91"
        assertEquals("91", ProfileUnitConverter.formatDistanceValue(100f, DistanceUnit.METERS))
    }
}
