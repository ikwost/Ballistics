package com.eli.testai.core.model

sealed interface DataError {
    enum class LocalDatabase : DataError {
        DISK_FULL,
        WRITE_FAILED,
        NOT_FOUND
    }
}
