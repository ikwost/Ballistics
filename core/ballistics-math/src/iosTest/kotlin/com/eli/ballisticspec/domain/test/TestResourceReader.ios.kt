package com.eli.ballisticspec.domain.test

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.posix.getenv

@OptIn(ExperimentalForeignApi::class)
actual fun readTestResourceText(relativePath: String): String {
    val normalized = normalizeTestResourcePath(relativePath)
    val rootDir = getenv("TEST_RESOURCES_DIR")?.toKString()?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("TEST_RESOURCES_DIR environment variable is not set")
    val path = rootDir.toPath() / normalized
    if (!FileSystem.SYSTEM.exists(path)) {
        throw IllegalStateException("Missing test resource at $path")
    }
    return FileSystem.SYSTEM.read(path) { readUtf8() }
}
