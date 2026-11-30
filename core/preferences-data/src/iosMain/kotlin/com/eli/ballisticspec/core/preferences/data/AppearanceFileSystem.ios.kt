package com.eli.ballisticspec.core.preferences.data

import okio.FileSystem

internal actual val appearanceFileSystem: FileSystem
    get() = FileSystem.SYSTEM
