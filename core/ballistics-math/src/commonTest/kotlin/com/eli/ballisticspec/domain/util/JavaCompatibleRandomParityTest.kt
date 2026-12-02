package com.eli.ballisticspec.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals

class JavaCompatibleRandomParityTest {

    @Test
    fun producesExactGoldenSequencesForSeed42() {
        val bools = JavaCompatibleRandom(42L)
        assertEquals(listOf(true, false, true, false), List(4) { bools.nextBoolean() })

        val floats = JavaCompatibleRandom(42L)
        assertEquals(
            listOf(1060782493, 1029695648, 1060038587, 1027890176),
            List(4) { floats.nextFloat().toRawBits() }
        )

        val doubles = JavaCompatibleRandom(42L)
        assertEquals(
            listOf(
                4604728530581845079L,
                4604329149490933249L,
                4599233015213898676L,
                4598663022256506966L
            ),
            List(4) { doubles.nextDouble().toRawBits() }
        )

        val gaussians = JavaCompatibleRandom(42L)
        assertEquals(
            listOf(
                4607821503525903750L,
                4606456510138157127L,
                -4616641179245592382L,
                -4615707776640798080L
            ),
            List(4) { gaussians.nextGaussian().toRawBits() }
        )
    }

    @Test
    fun producesExactGoldenSequencesForSeed0() {
        val bools = JavaCompatibleRandom(0L)
        assertEquals(listOf(true, true, false, true), List(4) { bools.nextBoolean() })

        val floats = JavaCompatibleRandom(0L)
        assertEquals(
            listOf(1060839604, 1062525265, 1047940908, 1058748784),
            List(4) { floats.nextFloat().toRawBits() }
        )

        val doubles = JavaCompatibleRandom(0L)
        assertEquals(
            listOf(
                4604759192054975113L,
                4597834257986432532L,
                4603916565303848833L,
                4603133115327553832L
            ),
            List(4) { doubles.nextDouble().toRawBits() }
        )

        val gaussians = JavaCompatibleRandom(0L)
        assertEquals(
            listOf(
                4605403794758891617L,
                -4617076412053790520L,
                4611868235848197304L,
                4605054655041530518L
            ),
            List(4) { gaussians.nextGaussian().toRawBits() }
        )
    }
}
