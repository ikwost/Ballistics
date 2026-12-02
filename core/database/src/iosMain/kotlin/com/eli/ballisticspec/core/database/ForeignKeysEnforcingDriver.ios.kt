package com.eli.ballisticspec.core.database

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

actual fun createForeignKeysEnforcingDriver(): SQLiteDriver =
    ForeignKeysEnforcingDriver(BundledSQLiteDriver())
