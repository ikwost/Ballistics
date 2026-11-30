package com.eli.ballisticspec.domain.test

private object TestResourceReaderAnchor

actual fun readTestResourceText(relativePath: String): String {
    val normalized = normalizeTestResourcePath(relativePath)
    val stream = TestResourceReaderAnchor::class.java.classLoader?.getResourceAsStream(normalized)
        ?: throw IllegalStateException("Missing test resource on classpath: $normalized")
    return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}
