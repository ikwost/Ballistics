package com.eli.testai.domain.usecase.validation

import com.eli.testai.domain.model.DistanceUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ValidateProfileInputUseCaseTest {

    private lateinit var useCase: ValidateProfileInputUseCase

    @Before
    fun setUp() {
        useCase = ValidateProfileInputUseCase()
    }

    @Test
    fun `valid profile inputs pass validation with clean result`() {
        val result = useCase(
            title = ".308 Win Precision",
            grain = "168",
            bc = "0.462",
            velocity = "2650",
            isMps = false,
            distance = "100",
            distanceUnit = DistanceUnit.YARDS,
            zeroDistance = "100",
            notes = "Match load"
        )

        assertTrue(result.isValid)
        assertNull(result.titleErrorResId)
        assertNull(result.grainErrorResId)
        assertNull(result.bcErrorResId)
        assertNull(result.velocityErrorResId)
        assertNull(result.distanceErrorResId)
        assertNull(result.zeroDistanceErrorResId)
        assertNull(result.notesErrorResId)
    }

    @Test
    fun `empty title returns title error`() {
        val error = useCase.validateTitle("   ")
        assertEquals(com.eli.testai.core.common.R.string.err_profile_name_empty, error)
    }

    @Test
    fun `out of range bullet grain returns grain error`() {
        assertEquals(com.eli.testai.core.common.R.string.err_invalid_grain, useCase.validateGrain("0"))
        assertEquals(com.eli.testai.core.common.R.string.err_invalid_grain, useCase.validateGrain("1500"))
        assertNull(useCase.validateGrain("168"))
    }

    @Test
    fun `out of range ballistic coefficient returns BC error`() {
        assertEquals(com.eli.testai.core.common.R.string.err_invalid_bc, useCase.validateBc("0.0"))
        assertEquals(com.eli.testai.core.common.R.string.err_invalid_bc, useCase.validateBc("2.0"))
        assertNull(useCase.validateBc("0.462"))
    }

    @Test
    fun `velocity validation respects mps vs fps velocity limits`() {
        // FPS bounds: 100 to 5000
        assertEquals(com.eli.testai.core.common.R.string.err_invalid_velocity, useCase.validateVelocity("50", isMps = false))
        assertNull(useCase.validateVelocity("2800", isMps = false))

        // MPS bounds: 30 to 1524
        assertEquals(com.eli.testai.core.common.R.string.err_invalid_velocity_mps, useCase.validateVelocity("10", isMps = true))
        assertNull(useCase.validateVelocity("850", isMps = true))
    }

    @Test
    fun `notes longer than 300 characters returns notes error`() {
        val longNotes = "a".repeat(301)
        assertEquals(com.eli.testai.core.common.R.string.err_notes_too_long, useCase.validateNotes(longNotes))
        assertNull(useCase.validateNotes("Normal length notes"))
    }
}



