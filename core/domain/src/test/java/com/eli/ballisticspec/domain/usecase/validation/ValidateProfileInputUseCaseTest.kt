package com.eli.ballisticspec.domain.usecase.validation

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.ProfileValidationError
import com.eli.ballisticspec.core.model.VelocityUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ValidateProfileInputUseCaseTest {

    @Test fun b13InternalNodePredicateUsesExactFinitePositiveUniqueInvariants() {
        val validate = ValidateProfileInputUseCase()
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val invalid = listOf(listOf(n,n),listOf(n,n.copy(velocityFps=2900f)),
            listOf(n.copy(temperatureCelsius=-0f),n.copy(temperatureCelsius=0f))) +
            listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY).flatMap { v ->
                listOf(listOf(n.copy(temperatureCelsius=v)),listOf(n.copy(velocityFps=v)))
            } + listOf(listOf(n.copy(velocityFps=0f)),listOf(n.copy(velocityFps=-1f)))
        for(table in invalid) org.junit.Assert.assertFalse(validate.validateMvTempTable(table))
        for(table in listOf(emptyList(),listOf(n),listOf(n.copy(temperatureCelsius=Float.MAX_VALUE,velocityFps=Float.MIN_VALUE),
            n.copy(temperatureCelsius=-Float.MAX_VALUE,velocityFps=Float.MAX_VALUE)))) {
            val before = table.toList()
            org.junit.Assert.assertTrue(validate.validateMvTempTable(table))
            org.junit.Assert.assertEquals(before,table)
        }
    }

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

        // VelocityUnit enum overload
        assertEquals(ProfileValidationError.INVALID_VELOCITY_FPS, useCase.validateVelocity("50", VelocityUnit.FEET_PER_SECOND))
        assertNull(useCase.validateVelocity("2800", VelocityUnit.FEET_PER_SECOND))
        assertEquals(ProfileValidationError.INVALID_VELOCITY_MPS, useCase.validateVelocity("10", VelocityUnit.METERS_PER_SECOND))
        assertNull(useCase.validateVelocity("850", VelocityUnit.METERS_PER_SECOND))
    }

    @Test
    fun `notes longer than 300 characters returns notes error`() {
        val longNotes = "a".repeat(301)
        assertEquals(ProfileValidationError.NOTES_TOO_LONG, useCase.validateNotes(longNotes))
        assertNull(useCase.validateNotes("Normal length notes"))
    }

    @Test
    fun `barrel twist validation respects 5 to 35 inches range`() {
        assertEquals(ProfileValidationError.INVALID_BARREL_TWIST, useCase.validateBarrelTwist("4.9"))
        assertEquals(ProfileValidationError.INVALID_BARREL_TWIST, useCase.validateBarrelTwist("35.1"))
        assertEquals(ProfileValidationError.INVALID_BARREL_TWIST, useCase.validateBarrelTwist("invalid"))
        assertNull(useCase.validateBarrelTwist("8.0"))
        assertNull(useCase.validateBarrelTwist("12.0"))
    }

    @Test
    fun `bullet length validation respects 0_20 to 3_00 inches range`() {
        assertEquals(ProfileValidationError.INVALID_BULLET_LENGTH, useCase.validateBulletLength("0.19"))
        assertEquals(ProfileValidationError.INVALID_BULLET_LENGTH, useCase.validateBulletLength("3.01"))
        assertEquals(ProfileValidationError.INVALID_BULLET_LENGTH, useCase.validateBulletLength("abc"))
        assertNull(useCase.validateBulletLength("0.85"))
        assertNull(useCase.validateBulletLength("1.25"))
    }

    @Test
    fun `ssf elevation validation respects 0_5000 to 1_5000 range`() {
        assertEquals(ProfileValidationError.INVALID_SSF_ELEVATION, useCase.validateSsfElevation("0.4999"))
        assertEquals(ProfileValidationError.INVALID_SSF_ELEVATION, useCase.validateSsfElevation("1.5001"))
        assertEquals(ProfileValidationError.INVALID_SSF_ELEVATION, useCase.validateSsfElevation("xyz"))
        assertNull(useCase.validateSsfElevation("1.0000"))
        assertNull(useCase.validateSsfElevation("0.9850"))
    }

    @Test
    fun `ssf windage validation respects 0_5000 to 1_5000 range`() {
        assertEquals(ProfileValidationError.INVALID_SSF_WINDAGE, useCase.validateSsfWindage("0.4999"))
        assertEquals(ProfileValidationError.INVALID_SSF_WINDAGE, useCase.validateSsfWindage("1.5001"))
        assertEquals(ProfileValidationError.INVALID_SSF_WINDAGE, useCase.validateSsfWindage("xyz"))
        assertNull(useCase.validateSsfWindage("1.0000"))
        assertNull(useCase.validateSsfWindage("1.0120"))
    }

    @Test
    fun `zero height validation respects 0_0 to 100_0 inches range`() {
        assertEquals(ProfileValidationError.INVALID_ZERO_HEIGHT, useCase.validateZeroHeight("-0.1"))
        assertEquals(ProfileValidationError.INVALID_ZERO_HEIGHT, useCase.validateZeroHeight("100.1"))
        assertEquals(ProfileValidationError.INVALID_ZERO_HEIGHT, useCase.validateZeroHeight("bad"))
        assertNull(useCase.validateZeroHeight("0.0"))
        assertNull(useCase.validateZeroHeight("2.5"))
    }

    @Test
    fun `zero offset validation respects 0_0 to 100_0 inches range`() {
        assertEquals(ProfileValidationError.INVALID_ZERO_OFFSET, useCase.validateZeroOffset("-0.1"))
        assertEquals(ProfileValidationError.INVALID_ZERO_OFFSET, useCase.validateZeroOffset("100.1"))
        assertEquals(ProfileValidationError.INVALID_ZERO_OFFSET, useCase.validateZeroOffset("bad"))
        assertNull(useCase.validateZeroOffset("0.0"))
        assertNull(useCase.validateZeroOffset("1.5"))
    }

    @Test
    fun `invalid barrel twist invalidates full profile result`() {
        val result = useCase(
            title = ".308 Win Precision",
            grain = "168",
            bc = "0.462",
            velocity = "2650",
            isMps = false,
            distance = "100",
            distanceUnit = DistanceUnit.YARDS,
            zeroDistance = "100",
            notes = "",
            barrelTwist = "2.0"
        )
        org.junit.Assert.assertFalse(result.isValid)
        assertEquals(ProfileValidationError.INVALID_BARREL_TWIST, result.barrelTwistError)
    }
}
