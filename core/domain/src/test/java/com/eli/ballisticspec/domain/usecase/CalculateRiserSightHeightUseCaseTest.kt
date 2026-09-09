package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.GunTypePreset
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CalculateRiserSightHeightUseCaseTest {

    private lateinit var useCase: CalculateRiserSightHeightUseCase

    @Before
    fun setUp() {
        useCase = CalculateRiserSightHeightUseCase()
    }

    @Test
    fun `invoke with AR15 and sight height 3_5 returns riser height 0_9`() {
        // AR15 baseSightHeightInches = 2.60f
        val riser = useCase(GunTypePreset.AR15, 3.50f)
        assertEquals(0.90f, riser, 0.001f)
    }

    @Test
    fun `invoke with sight height less than base sight height coerces riser height to 0`() {
        // BOLT_ACTION baseSightHeightInches = 1.50f
        val riser = useCase(GunTypePreset.BOLT_ACTION, 1.20f)
        assertEquals(0.0f, riser, 0.001f)
    }

    @Test
    fun `invoke with negative or zero sight height coerces to min 0_1 and returns 0 riser`() {
        val riser = useCase(GunTypePreset.HANDGUN, -1.0f)
        assertEquals(0.0f, riser, 0.001f)
    }
}
