package com.eli.ballisticspec.domain.match

internal expect object MatchExchangeGzipCodec {
    fun compress(input: ByteArray): ByteArray
    fun decompress(input: ByteArray, maxOutputBytes: Int): ByteArray
}
