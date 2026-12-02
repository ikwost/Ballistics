package com.eli.ballisticspec.core.network

import kotlin.io.encoding.Base64

class InvalidTextEnvelopeException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

/**
 * Portable UTF-8, Base64, and bounded GZIP text envelope codec.
 */
object CompressedTextEnvelope {
    const val DEFAULT_MAX_BYTES: Int = 256 * 1024

    fun encode(text: String, prefix: String = ""): String {
        val compressed = GzipCodec.compress(text.encodeToByteArray())
        return prefix + Base64.encode(compressed)
    }

    fun decode(
        envelope: String,
        expectedPrefix: String = "",
        requirePrefix: Boolean = expectedPrefix.isNotEmpty(),
        maxOutputBytes: Int = DEFAULT_MAX_BYTES
    ): String {
        require(maxOutputBytes >= 0) { "The output limit must be nonnegative" }
        val trimmed = envelope.trim()
        val payload = if (expectedPrefix.isNotEmpty()) {
            when {
                trimmed.startsWith(expectedPrefix) -> trimmed.removePrefix(expectedPrefix)
                requirePrefix -> throw InvalidTextEnvelopeException("Missing expected prefix: $expectedPrefix")
                else -> trimmed
            }
        } else {
            trimmed
        }.trim()

        val compressedBytes = try {
            Base64.decode(payload)
        } catch (cause: IllegalArgumentException) {
            throw InvalidTextEnvelopeException("Invalid Base64 envelope", cause)
        }

        val decompressedBytes = GzipCodec.decompress(compressedBytes, maxOutputBytes)
        return try {
            decompressedBytes.decodeToString(throwOnInvalidSequence = true)
        } catch (cause: CharacterCodingException) {
            throw InvalidTextEnvelopeException("Invalid UTF-8 payload", cause)
        }
    }
}
