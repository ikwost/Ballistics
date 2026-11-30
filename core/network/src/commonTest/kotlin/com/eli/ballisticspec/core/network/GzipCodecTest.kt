package com.eli.ballisticspec.core.network

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith

class GzipCodecTest {
    @Test
    fun roundTripsEmptyAndMultiChunkDataAtTheExactLimit() {
        val input = ByteArray(25_000) { (it % 239).toByte() }
        assertContentEquals(input, GzipCodec.decompress(GzipCodec.compress(input), input.size))
        assertContentEquals(byteArrayOf(), GzipCodec.decompress(GzipCodec.compress(byteArrayOf()), 0))
    }

    @Test
    fun rejectsTruncatedDataAndEnforcesTheLimit() {
        val input = ByteArray(20_000) { 42 }
        val encoded = GzipCodec.compress(input)
        assertFailsWith<GzipOutputLimitExceededException> {
            GzipCodec.decompress(encoded, input.size - 1)
        }
        assertFailsWith<InvalidGzipException> {
            GzipCodec.decompress(encoded.copyOf(encoded.size - 1), input.size)
        }
        assertFailsWith<InvalidGzipException> {
            GzipCodec.decompress(byteArrayOf(1, 2, 3), input.size)
        }
    }
}
