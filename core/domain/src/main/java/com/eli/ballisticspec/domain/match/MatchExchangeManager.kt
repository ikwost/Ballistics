package com.eli.ballisticspec.domain.match

import com.eli.ballisticspec.core.model.SectorWithStages
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * High-performance compressed serialization manager for Match & Stage data exchange.
 * Compresses match hierarchy into GZIP JSON and encodes to RFC-4648 Base64.
 */
object MatchExchangeManager {

    const val FORMAT_PREFIX = "BSPEC1:"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    /**
     * Serializes and compresses a full Sector (Match) into a Base64 string suitable for QR codes.
     */
    fun exportToCompressedBase64(match: SectorWithStages): String {
        val jsonString = json.encodeToString(match)
        val byteStream = ByteArrayOutputStream()
        GZIPOutputStream(byteStream).use { gzip ->
            gzip.write(jsonString.toByteArray(Charsets.UTF_8))
        }
        val compressedBytes = byteStream.toByteArray()
        val base64 = Base64.getEncoder().encodeToString(compressedBytes)
        return "$FORMAT_PREFIX$base64"
    }

    /**
     * Decompresses and deserializes a Base64 QR code string back into a full SectorWithStages object.
     */
    fun importFromCompressedBase64(encoded: String): SectorWithStages {
        val payload = if (encoded.startsWith(FORMAT_PREFIX)) {
            encoded.removePrefix(FORMAT_PREFIX)
        } else {
            encoded
        }.trim()

        val compressedBytes = Base64.getDecoder().decode(payload)
        val decompressedString = GZIPInputStream(ByteArrayInputStream(compressedBytes)).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        return json.decodeFromString<SectorWithStages>(decompressedString)
    }
}
