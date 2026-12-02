package com.eli.ballisticspec.domain.util

import kotlin.math.sqrt

/**
 * Deterministic 48-bit Linear Congruential Generator + Marsaglia Polar Gaussian
 * matching `java.util.Random(seed)` bit-for-bit across JVM and Kotlin/Native targets
 * for repeatable Monte Carlo WEZ simulation fixtures.
 */
class JavaCompatibleRandom(seed: Long) {

    private var seedState: Long = initialScramble(seed)
    private var nextNextGaussian: Double = 0.0
    private var haveNextNextGaussian: Boolean = false

    private fun next(bits: Int): Int {
        seedState = (seedState * MULTIPLIER + ADDEND) and MASK
        return (seedState ushr (48 - bits)).toInt()
    }

    fun nextBoolean(): Boolean = next(1) != 0

    fun nextFloat(): Float = next(24) / FLOAT_UNIT

    fun nextDouble(): Double {
        val high = next(26).toLong() shl 27
        val low = next(27).toLong()
        return (high + low) * DOUBLE_UNIT
    }

    fun nextGaussian(): Double {
        if (haveNextNextGaussian) {
            haveNextNextGaussian = false
            return nextNextGaussian
        }
        var v1: Double
        var v2: Double
        var s: Double
        do {
            v1 = 2.0 * nextDouble() - 1.0
            v2 = 2.0 * nextDouble() - 1.0
            s = v1 * v1 + v2 * v2
        } while (s >= 1.0 || s == 0.0)
        val multiplier = sqrt(-2.0 * strictLog(s) / s)
        nextNextGaussian = v2 * multiplier
        haveNextNextGaussian = true
        return v1 * multiplier
    }

    private companion object {
        const val MULTIPLIER = 0x5DEECE66DL
        const val ADDEND = 0xBL
        const val MASK = (1L shl 48) - 1L
        const val FLOAT_UNIT = (1 shl 24).toFloat()
        const val DOUBLE_UNIT = 1.1102230246251565E-16

        val LN2_HI = Double.fromBits(0x3fe62e42fee00000L)
        val LN2_LO = Double.fromBits(0x3dea39ef35793c76L)
        val TWO54 = Double.fromBits(0x4350000000000000L)
        val LG1 = Double.fromBits(0x3fe5555555555593L)
        val LG2 = Double.fromBits(0x3fd999999997fa04L)
        val LG3 = Double.fromBits(0x3fd2492494229359L)
        val LG4 = Double.fromBits(0x3fcc71c51d8e78afL)
        val LG5 = Double.fromBits(0x3fc7466496cb03deL)
        val LG6 = Double.fromBits(0x3fc39a09d078c69fL)
        val LG7 = Double.fromBits(0x3fc2f112df3e5244L)
        const val ONE_THIRD = 0.33333333333333333

        fun initialScramble(seed: Long): Long = (seed xor MULTIPLIER) and MASK

        /**
         * Pure-Kotlin IEEE-754 `fdlibm` `e_log.c` (`StrictMath.log`) implementation
         * matching OpenJDK's Marsaglia Polar `nextGaussian()` bit-for-bit across JVM and Native.
         */
        fun strictLog(xInput: Double): Double {
            var x = xInput
            val bits = x.toRawBits()
            var hx = (bits shr 32).toInt()
            var lx = bits.toInt()
            var k = 0

            if (hx < 0x00100000) {
                if (((hx and 0x7fffffff) or lx) == 0) {
                    return Double.NEGATIVE_INFINITY
                }
                if (hx < 0) {
                    return Double.NaN
                }
                k -= 54
                x *= TWO54
                val scaledBits = x.toRawBits()
                hx = (scaledBits shr 32).toInt()
                lx = scaledBits.toInt()
            }
            if (hx >= 0x7ff00000) return x + x

            k += (hx shr 20) - 1023
            hx = hx and 0x000fffff
            val i = (hx + 0x95f64) and 0x100000
            val normBits = ((hx or (i xor 0x3ff00000)).toLong() shl 32) or (lx.toLong() and 0xffffffffL)
            x = Double.fromBits(normBits)
            k += i shr 20
            val f = x - 1.0

            if ((0x000fffff and (2 + hx)) < 3) {
                if (f == 0.0) {
                    return if (k == 0) {
                        0.0
                    } else {
                        val dk = k.toDouble()
                        dk * LN2_HI + dk * LN2_LO
                    }
                }
                val r = f * f * (0.5 - ONE_THIRD * f)
                return if (k == 0) {
                    f - r
                } else {
                    val dk = k.toDouble()
                    dk * LN2_HI - ((r - dk * LN2_LO) - f)
                }
            }

            val s = f / (2.0 + f)
            val dk = k.toDouble()
            val z = s * s
            val i2 = hx - 0x6147a
            val w = z * z
            val j = 0x6b851 - hx
            val t1 = w * (LG2 + w * (LG4 + w * LG6))
            val t2 = z * (LG1 + w * (LG3 + w * (LG5 + w * LG7)))
            val r = t2 + t1

            return if ((i2 or j) > 0) {
                val hfsq = 0.5 * f * f
                if (k == 0) f - (hfsq - s * (hfsq + r))
                else dk * LN2_HI - ((hfsq - (s * (hfsq + r) + dk * LN2_LO)) - f)
            } else {
                if (k == 0) f - s * (f - r)
                else dk * LN2_HI - ((s * (f - r) - dk * LN2_LO) - f)
            }
        }
    }
}
