package com.eli.ballisticspec.data.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.eli.ballisticspec.core.model.ProfileTitlePolicy
import com.eli.ballisticspec.data.dao.SectorDao
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.dao.TargetDao
import com.eli.ballisticspec.data.entity.SectorEntity
import com.eli.ballisticspec.data.entity.ShotRecordEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionEntity
import com.eli.ballisticspec.data.entity.StageEntity
import com.eli.ballisticspec.data.entity.TargetAnalysisEntity
import com.eli.ballisticspec.data.entity.TargetCardEntity
import com.eli.ballisticspec.data.entity.TargetEntryEntity

@Database(
    entities = [
        TargetAnalysisEntity::class,
        ShotTimerSessionEntity::class,
        ShotRecordEntity::class,
        SectorEntity::class,
        StageEntity::class,
        TargetCardEntity::class,
        TargetEntryEntity::class
    ],
    version = 14,
    exportSchema = true
)
@ConstructedBy(TargetDatabaseConstructor::class)
abstract class TargetDatabase : RoomDatabase() {

    abstract fun targetDao(): TargetDao
    abstract fun shotTimerDao(): ShotTimerDao
    abstract fun sectorDao(): SectorDao

    companion object {
        const val DATABASE_NAME = "target_analysis_database"

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(connection: SQLiteConnection) {
                val keys = mutableMapOf<String, String>()
                val rows = mutableListOf<Pair<String, String>>()
                connection.prepare("SELECT id, title FROM target_analyses WHERE isSession = 0 ORDER BY id").use { stmt ->
                    while (stmt.step()) {
                        val id = stmt.getText(0)
                        val title = stmt.getText(1)
                        check(ProfileTitlePolicy.isValid(title)) {
                            "Invalid development profile title at ID $id; repair or reset the development database"
                        }
                        val key = ProfileTitlePolicy.key(title)
                        val otherId = keys.put(key, id)
                        check(otherId == null) {
                            "Duplicate development profile titles at IDs $otherId and $id; repair or reset the development database"
                        }
                        rows.add(id to key)
                    }
                }
                connection.execSQL("ALTER TABLE target_analyses ADD COLUMN normalizedProfileTitle TEXT DEFAULT NULL")
                if (rows.isNotEmpty()) {
                    connection.prepare("UPDATE target_analyses SET normalizedProfileTitle = ? WHERE id = ?").use { stmt ->
                        rows.forEach { (id, key) ->
                            stmt.reset()
                            stmt.clearBindings()
                            stmt.bindText(1, key)
                            stmt.bindText(2, id)
                            stmt.step()
                        }
                    }
                }
                connection.execSQL(
                    "CREATE UNIQUE INDEX index_target_analyses_normalizedProfileTitle ON target_analyses(normalizedProfileTitle)"
                )
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE shot_timer_sessions ADD COLUMN stageTimeLimitMillis INTEGER DEFAULT NULL")
            }
        }

        fun configureBuilder(builder: Builder<TargetDatabase>): Builder<TargetDatabase> =
            builder
                .addMigrations(MIGRATION_12_13, MIGRATION_13_14)
                .addCallback(object : Callback() {
                    override fun onOpen(connection: SQLiteConnection) {
                        super.onOpen(connection)
                        connection.execSQL("PRAGMA foreign_keys = ON;")
                    }
                })
                // Only disposable pre-release databases may be recreated. Schema 12 is
                // the first preserved baseline; version 13 migrates it explicitly.
                .fallbackToDestructiveMigrationFrom(
                    dropAllTables = true,
                    1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
                )
    }
}

@Suppress("KotlinNoActualForExpect")
expect object TargetDatabaseConstructor : RoomDatabaseConstructor<TargetDatabase> {
    override fun initialize(): TargetDatabase
}
