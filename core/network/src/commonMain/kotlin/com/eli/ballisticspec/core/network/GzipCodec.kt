package com.eli.ballisticspec.core.network

class InvalidGzipException(cause: Throwable? = null) :
    IllegalArgumentException("Invalid GZIP data", cause)

class GzipOutputLimitExceededException(maxOutputBytes: Int) :
    IllegalArgumentException("GZIP output exceeds $maxOutputBytes bytes")

/** Encodes GZIP bytes and bounds decompression to the caller's output limit. */
expect object GzipCodec {
    fun compress(input: ByteArray): ByteArray
    fun decompress(input: ByteArray, maxOutputBytes: Int): ByteArray
}
