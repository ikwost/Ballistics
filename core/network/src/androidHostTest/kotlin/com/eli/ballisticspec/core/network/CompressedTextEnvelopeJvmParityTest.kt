package com.eli.ballisticspec.core.network

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals

class CompressedTextEnvelopeJvmParityTest {
    @Test
    fun interoperatesBidirectionallyWithJvmBase64AndGzipStreams() {
        val fixtures = listOf(
            "",
            CompressedTextEnvelopeTest.LITERAL_JVM_REFERENCE_TEXT,
            buildString {
                repeat(400) { index ->
                    append("row=").append(index).append(",label=Caf\u00e9-\u6771\u4eac\r\n")
                }
            }
        )

        for (text in fixtures) {
            val jvmEnvelope = "TEXT1:" + jvmEncode(text)
            assertEquals(text, CompressedTextEnvelope.decode(jvmEnvelope, expectedPrefix = "TEXT1:"))

            val portableEnvelope = CompressedTextEnvelope.encode(text, prefix = "TEXT1:")
            assertEquals(text, jvmDecode(portableEnvelope.removePrefix("TEXT1:")))
        }

        assertEquals(
            CompressedTextEnvelopeTest.LITERAL_JVM_REFERENCE_TEXT,
            jvmDecode(CompressedTextEnvelopeTest.LITERAL_JVM_REFERENCE_ENVELOPE.removePrefix("TEXT1:"))
        )
    }

    private fun jvmEncode(text: String): String {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { gzip ->
            gzip.write(text.toByteArray(Charsets.UTF_8))
        }
        return Base64.getEncoder().encodeToString(out.toByteArray())
    }

    private fun jvmDecode(base64Payload: String): String {
        val compressed = Base64.getDecoder().decode(base64Payload)
        return GZIPInputStream(ByteArrayInputStream(compressed)).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
    }
}
