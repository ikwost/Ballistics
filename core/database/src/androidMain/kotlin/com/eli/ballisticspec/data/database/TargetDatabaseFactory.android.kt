package com.eli.ballisticspec.data.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.SQLiteDriver
import com.eli.ballisticspec.core.database.createForeignKeysEnforcingDriver
import kotlinx.coroutines.Dispatchers
import java.io.File

@Volatile
private var targetDatabaseInstance: TargetDatabase? = null

private val targetDatabaseLock = Any()

fun TargetDatabase.Companion.getDatabase(context: Context): TargetDatabase {
    return targetDatabaseInstance ?: synchronized(targetDatabaseLock) {
        targetDatabaseInstance ?: createDatabase(context, TargetDatabase.DATABASE_NAME).also { instance ->
            targetDatabaseInstance = instance
        }
    }
}

fun TargetDatabase.Companion.createDatabase(context: Context, name: String): TargetDatabase =
    TargetDatabase.configureBuilder(
        Room.databaseBuilder(
            context.applicationContext,
            TargetDatabase::class.java,
            name
        )
    ).build()

fun TargetDatabase.Companion.createDriverBackedDatabase(
    context: Context,
    dbFile: File,
    driver: SQLiteDriver = createForeignKeysEnforcingDriver()
): TargetDatabase =
    TargetDatabase.configureBuilder(
        Room.databaseBuilder<TargetDatabase>(
            context = context.applicationContext,
            name = dbFile.absolutePath
        )
    )
        .setDriver(driver)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

fun TargetDatabase.Companion.createDriverBackedDatabase(
    context: Context,
    name: String,
    driver: SQLiteDriver = createForeignKeysEnforcingDriver()
): TargetDatabase =
    createDriverBackedDatabase(
        context = context,
        dbFile = context.applicationContext.getDatabasePath(name),
        driver = driver
    )
