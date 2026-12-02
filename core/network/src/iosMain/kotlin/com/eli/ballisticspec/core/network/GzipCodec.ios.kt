@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.eli.ballisticspec.core.network

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import okio.Buffer
import platform.zlib.Z_DEFAULT_COMPRESSION
import platform.zlib.Z_DEFAULT_STRATEGY
import platform.zlib.Z_DEFLATED
import platform.zlib.Z_FINISH
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.deflate
import platform.zlib.deflateEnd
import platform.zlib.deflateInit2_
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream
import platform.zlib.zlibVersion

private const val GZIP_WINDOW_BITS = 31

actual object GzipCodec {
    actual fun compress(input: ByteArray): ByteArray = transform(input, Int.MAX_VALUE, encode = true)

    actual fun decompress(input: ByteArray, maxOutputBytes: Int): ByteArray {
        require(maxOutputBytes >= 0) { "The output limit must be nonnegative" }
        return transform(input, maxOutputBytes, encode = false)
    }

    private fun transform(input: ByteArray, limit: Int, encode: Boolean): ByteArray = memScoped {
        val stream = alloc<z_stream>()
        stream.zalloc = null
        stream.zfree = null
        stream.opaque = null
        stream.avail_in = 0u
        stream.next_in = null
        val streamSize = sizeOf<z_stream>().convert<Int>()
        val initStatus = if (encode) {
            deflateInit2_(
                stream.ptr, Z_DEFAULT_COMPRESSION, Z_DEFLATED, GZIP_WINDOW_BITS, 8,
                Z_DEFAULT_STRATEGY, zlibVersion(), streamSize
            )
        } else {
            inflateInit2_(stream.ptr, GZIP_WINDOW_BITS, zlibVersion(), streamSize)
        }
        check(initStatus == Z_OK) { "Unable to initialize GZIP stream: $initStatus" }
        try {
            val output = Buffer()
            val chunk = ByteArray(8_192)
            // Pinned addresses require storage even for a zero-byte input.
            val storage = input.takeIf { it.isNotEmpty() } ?: ByteArray(1)
            storage.usePinned { source ->
                stream.next_in = source.addressOf(0).reinterpret()
                stream.avail_in = input.size.toUInt()
                while (true) {
                    val status = chunk.usePinned { destination ->
                        stream.next_out = destination.addressOf(0).reinterpret()
                        stream.avail_out = chunk.size.toUInt()
                        if (encode) deflate(stream.ptr, Z_FINISH) else inflate(stream.ptr, Z_NO_FLUSH)
                    }
                    if (status != Z_OK && status != Z_STREAM_END) {
                        if (encode) error("GZIP encoding failed: $status")
                        throw InvalidGzipException()
                    }
                    val count = chunk.size - stream.avail_out.toInt()
                    if (count.toLong() > limit - output.size) {
                        throw GzipOutputLimitExceededException(limit)
                    }
                    output.write(chunk, 0, count)
                    if (status == Z_STREAM_END) break
                }
            }
            output.readByteArray()
        } finally {
            if (encode) deflateEnd(stream.ptr) else inflateEnd(stream.ptr)
        }
    }
}
