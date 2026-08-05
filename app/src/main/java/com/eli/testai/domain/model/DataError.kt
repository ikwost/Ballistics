package com.eli.testai.domain.model

sealed interface DataError {
    enum class LocalDatabase : DataError {
        DISK_FULL,
        WRITE_FAILED,
        NOT_FOUND
    }
}
