package com.eli.ballisticspec.domain.match

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

internal actual object MatchExchangeGzipCodec {

    actual fun compress(input: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(input) }
        return output.toByteArray()
    }

    actual fun decompress(input: ByteArray, maxOutputBytes: Int): ByteArray {
        require(maxOutputBytes >= 0) { "The output limit must be nonnegative" }
        val output = ByteArrayOutputStream(minOf(maxOutputBytes, 8_192))
        try {
            GZIPInputStream(input.inputStream()).use { stream ->
                val buffer = ByteArray(8_192)
                while (true) {
                    val count = stream.read(buffer)
                    if (count == -1) break
                    if (count > maxOutputBytes - output.size()) {
                        throw IllegalArgumentException("GZIP output exceeds $maxOutputBytes bytes")
                    }
                    output.write(buffer, 0, count)
                }
            }
        } catch (failure: IOException) {
            throw IllegalArgumentException("Invalid GZIP data", failure)
        }
        return output.toByteArray()
    }
}
