package com.eli.ballisticspec.data.database

import androidx.room.Room
import androidx.sqlite.SQLiteDriver
import com.eli.ballisticspec.core.database.createForeignKeysEnforcingDriver
import com.eli.ballisticspec.core.database.databaseIoDispatcher

fun createIosTargetDatabase(
    dbFilePath: String,
    driver: SQLiteDriver = createForeignKeysEnforcingDriver()
): TargetDatabase =
    TargetDatabase.configureBuilder(
        Room.databaseBuilder<TargetDatabase>(
            name = dbFilePath
        )
    )
        .setDriver(driver)
        .setQueryCoroutineContext(databaseIoDispatcher)
        .build()
