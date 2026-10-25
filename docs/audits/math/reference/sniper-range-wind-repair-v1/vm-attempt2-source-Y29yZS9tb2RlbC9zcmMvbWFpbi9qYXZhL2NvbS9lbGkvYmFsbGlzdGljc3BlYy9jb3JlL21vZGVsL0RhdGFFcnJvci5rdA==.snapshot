package com.eli.ballisticspec.core.model

sealed interface DataError {
    enum class LocalDatabase : DataError {
        DISK_FULL,
        WRITE_FAILED,
        NOT_FOUND
    }

    enum class Network : DataError {
        NO_INTERNET,
        TIMEOUT,
        SERVER_ERROR,
        UNKNOWN
    }
}
