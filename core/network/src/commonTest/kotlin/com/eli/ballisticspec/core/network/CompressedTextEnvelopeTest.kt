package com.eli.ballisticspec.core.network

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CompressedTextEnvelopeTest {
    @Test
    fun roundTripsNeutralAsciiUnicodeAndEmptyTextWithPrefix() {
        val samples = listOf(
            "",
            """{"kind":"telemetry","station":"North Ridge","samples":[10,20,30]}""",
            "Cafe\u0301 \u2014 \u6771\u4eac \u05e9\u05dc\u05d5\u05dd \uD83C\uDF0D\r\nLine 2"
        )

        for (sample in samples) {
            val unprefixed = CompressedTextEnvelope.encode(sample)
            assertEquals(sample, CompressedTextEnvelope.decode(unprefixed))

            val prefixed = CompressedTextEnvelope.encode(sample, prefix = "TEXT1:")
            assertTrue(prefixed.startsWith("TEXT1:"))
            assertEquals(
                sample,
                CompressedTextEnvelope.decode("  $prefixed \r\n", expectedPrefix = "TEXT1:")
            )
            assertEquals(
                sample,
                CompressedTextEnvelope.decode(
                    unprefixed,
                    expectedPrefix = "TEXT1:",
                    requirePrefix = false
                )
            )
        }
    }

    @Test
    fun enforcesMaxDecompressedByteLimitAndRejectsCorruptEnvelopes() {
        val sample = "Station Caf\u00e9 \u2014 " + "0123456789abcdef".repeat(20)
        val exactBytes = sample.encodeToByteArray().size
        val encoded = CompressedTextEnvelope.encode(sample, prefix = "TEXT1:")

        assertEquals(
            sample,
            CompressedTextEnvelope.decode(encoded, expectedPrefix = "TEXT1:", maxOutputBytes = exactBytes)
        )
        assertFailsWith<GzipOutputLimitExceededException> {
            CompressedTextEnvelope.decode(encoded, expectedPrefix = "TEXT1:", maxOutputBytes = exactBytes - 1)
        }
        assertFailsWith<InvalidTextEnvelopeException> {
            CompressedTextEnvelope.decode(encoded.removePrefix("TEXT1:"), expectedPrefix = "TEXT1:", requirePrefix = true)
        }
        assertFailsWith<InvalidTextEnvelopeException> {
            CompressedTextEnvelope.decode("TEXT1:!!!not_base64!!!", expectedPrefix = "TEXT1:")
        }

        val nonGzipEnvelope = "TEXT1:" + Base64.encode(byteArrayOf(1, 2, 3, 4))
        assertFailsWith<InvalidGzipException> {
            CompressedTextEnvelope.decode(nonGzipEnvelope, expectedPrefix = "TEXT1:")
        }

        val invalidUtf8Gzip = GzipCodec.compress(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x80.toByte()))
        val invalidUtf8Envelope = "TEXT1:" + Base64.encode(invalidUtf8Gzip)
        assertFailsWith<InvalidTextEnvelopeException> {
            CompressedTextEnvelope.decode(invalidUtf8Envelope, expectedPrefix = "TEXT1:")
        }
    }

    @Test
    fun decodesLiteralJvmReferenceFixtureByteForByte() {
        val decoded = CompressedTextEnvelope.decode(
            envelope = LITERAL_JVM_REFERENCE_ENVELOPE,
            expectedPrefix = "TEXT1:"
        )
        assertEquals(LITERAL_JVM_REFERENCE_TEXT, decoded)
    }

    companion object {
        internal const val LITERAL_JVM_REFERENCE_TEXT =
            "{\"kind\":\"note\",\"title\":\"Station Caf\u00e9 \u2014 \u6771\u4eac\",\"lines\":[1,2,3]}"
        internal const val LITERAL_JVM_REFERENCE_ENVELOPE =
            "TEXT1:H4sIAAAAAAAC/6tWys7MS1GyUsrLL0lV0lEqySzJSQVyg0sSSzLz8xScE9MOr1R41DBF4dncjU92rQEqycnMSy1Wsoo21DHSMY6tBQCHV7/5QgAAAA=="
    }
}
