package com.eli.ballisticspec.domain.util

import java.util.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaCompatibleRandomJvmParityTest {

    @Test
    fun matchesJavaUtilRandomZeroUlpAcross10000CallsForSeed42AndSeed0() {
        for (seed in longArrayOf(42L, 0L)) {
            val jvmBool = Random(seed)
            val portBool = JavaCompatibleRandom(seed)
            val firstBools = mutableListOf<Boolean>()
            repeat(10_000) { idx ->
                val actual = portBool.nextBoolean()
                assertEquals(jvmBool.nextBoolean(), actual, "nextBoolean mismatch at idx=$idx seed=$seed")
                if (idx < 4) firstBools += actual
            }

            val jvmFloat = Random(seed)
            val portFloat = JavaCompatibleRandom(seed)
            val firstFloats = mutableListOf<Int>()
            repeat(10_000) { idx ->
                val actual = portFloat.nextFloat().toRawBits()
                assertEquals(jvmFloat.nextFloat().toRawBits(), actual, "nextFloat bits mismatch at idx=$idx seed=$seed")
                if (idx < 4) firstFloats += actual
            }

            val jvmDouble = Random(seed)
            val portDouble = JavaCompatibleRandom(seed)
            val firstDoubles = mutableListOf<Long>()
            repeat(10_000) { idx ->
                val actual = portDouble.nextDouble().toRawBits()
                assertEquals(jvmDouble.nextDouble().toRawBits(), actual, "nextDouble bits mismatch at idx=$idx seed=$seed")
                if (idx < 4) firstDoubles += actual
            }

            val jvmGauss = Random(seed)
            val portGauss = JavaCompatibleRandom(seed)
            val firstGauss = mutableListOf<Long>()
            repeat(10_000) { idx ->
                val expected = jvmGauss.nextGaussian()
                val actual = portGauss.nextGaussian()
                assertEquals(
                    expected.toRawBits(),
                    actual.toRawBits(),
                    "nextGaussian 0-ULP Double bits mismatch at idx=$idx seed=$seed ($expected vs $actual)"
                )
                assertEquals(
                    expected.toFloat().toRawBits(),
                    actual.toFloat().toRawBits(),
                    "nextGaussian 0-ULP Float bits mismatch at idx=$idx seed=$seed"
                )
                if (idx < 4) firstGauss += actual.toRawBits()
            }
            println("GOLDEN seed=$seed bools=$firstBools floatBits=$firstFloats doubleBits=$firstDoubles gaussBits=$firstGauss")
        }
    }
}
