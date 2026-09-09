package com.eli.ballisticspec.domain.usecase.validation

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.ProfileValidationError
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
        assertNull(result.titleError)
        assertNull(result.grainError)
        assertNull(result.bcError)
        assertNull(result.velocityError)
        assertNull(result.distanceError)
        assertNull(result.zeroDistanceError)
        assertNull(result.notesError)
    }

    @Test
    fun `empty title returns title error`() {
        val error = useCase.validateTitle("   ")
        assertEquals(ProfileValidationError.EMPTY_TITLE, error)
    }

    @Test
    fun `out of range bullet grain returns grain error`() {
        assertEquals(ProfileValidationError.INVALID_GRAIN, useCase.validateGrain("0"))
        assertEquals(ProfileValidationError.INVALID_GRAIN, useCase.validateGrain("1500"))
        assertNull(useCase.validateGrain("168"))
    }

    @Test
    fun `out of range ballistic coefficient returns BC error`() {
        assertEquals(ProfileValidationError.INVALID_BC, useCase.validateBc("0.0"))
        assertEquals(ProfileValidationError.INVALID_BC, useCase.validateBc("2.0"))
        assertNull(useCase.validateBc("0.462"))
    }

    @Test
    fun `velocity validation respects mps vs fps velocity limits`() {
        // FPS bounds: 100 to 5000
        assertEquals(ProfileValidationError.INVALID_VELOCITY_FPS, useCase.validateVelocity("50", isMps = false))
        assertNull(useCase.validateVelocity("2800", isMps = false))

        // MPS bounds: 30 to 1524
        assertEquals(ProfileValidationError.INVALID_VELOCITY_MPS, useCase.validateVelocity("10", isMps = true))
        assertNull(useCase.validateVelocity("850", isMps = true))
    }

    @Test
    fun `notes longer than 300 characters returns notes error`() {
        val longNotes = "a".repeat(301)
        assertEquals(ProfileValidationError.NOTES_TOO_LONG, useCase.validateNotes(longNotes))
        assertNull(useCase.validateNotes("Normal length notes"))
    }
}
