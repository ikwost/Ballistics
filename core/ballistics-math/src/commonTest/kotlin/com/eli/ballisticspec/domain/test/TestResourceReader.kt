package com.eli.ballisticspec.domain.test

expect fun readTestResourceText(relativePath: String): String

internal fun normalizeTestResourcePath(relativePath: String): String {
    require(relativePath.isNotBlank()) { "Test resource path must not be blank" }
    require(relativePath.none { ch -> ch == '\\' || ch == ':' || ch in '\u0000'..'\u001F' || ch == '\u007F' }) {
        "Test resource path contains invalid characters: $relativePath"
    }
    val stripped = relativePath.removePrefix("/")
    require(stripped.isNotEmpty() && !stripped.endsWith('/')) {
        "Test resource path must name a relative file: $relativePath"
    }
    val segments = stripped.split('/')
    require(segments.none { it.isEmpty() || it == "." || it == ".." }) {
        "Test resource path must not contain empty or traversal segments: $relativePath"
    }
    return stripped
}
