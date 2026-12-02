package com.eli.ballisticspec.domain.match

import com.eli.ballisticspec.core.model.SectorWithStages
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/**
 * High-performance compressed serialization manager for Match & Stage data exchange.
 * Compresses match hierarchy into GZIP JSON and encodes to RFC-4648 Base64.
 */
object MatchExchangeManager {

    const val FORMAT_PREFIX = "BSPEC1:"
    internal const val MAX_DECOMPRESSED_BYTES = 4 * 1024 * 1024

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
        val compressedBytes = MatchExchangeGzipCodec.compress(jsonString.encodeToByteArray())
        val base64 = Base64.encode(compressedBytes)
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

        val compressedBytes = Base64.decode(payload)
        val decompressedString = MatchExchangeGzipCodec
            .decompress(compressedBytes, MAX_DECOMPRESSED_BYTES)
            .decodeToString(throwOnInvalidSequence = true)
        return json.decodeFromString<SectorWithStages>(decompressedString)
    }
}
