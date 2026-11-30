package com.eli.ballisticspec.core.database

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.AndroidSQLiteDriver

actual fun createForeignKeysEnforcingDriver(): SQLiteDriver =
    ForeignKeysEnforcingDriver(AndroidSQLiteDriver())
