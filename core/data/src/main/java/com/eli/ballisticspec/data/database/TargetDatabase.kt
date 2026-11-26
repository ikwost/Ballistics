package com.eli.ballisticspec.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.eli.ballisticspec.core.model.ProfileTitlePolicy
import androidx.sqlite.db.SupportSQLiteDatabase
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
abstract class TargetDatabase : RoomDatabase() {

    abstract fun targetDao(): TargetDao
    abstract fun shotTimerDao(): ShotTimerDao
    abstract fun sectorDao(): SectorDao

    companion object {
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val keys = mutableMapOf<String, String>()
                val rows = mutableListOf<Pair<String, String>>()
                db.query("SELECT id, title FROM target_analyses WHERE isSession = 0 ORDER BY id").use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0)
                        val title = cursor.getString(1)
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
                db.execSQL("ALTER TABLE target_analyses ADD COLUMN normalizedProfileTitle TEXT DEFAULT NULL")
                if (rows.isNotEmpty()) {
                    db.compileStatement("UPDATE target_analyses SET normalizedProfileTitle = ? WHERE id = ?").use { stmt ->
                        rows.forEach { (id, key) ->
                            stmt.clearBindings()
                            stmt.bindString(1, key)
                            stmt.bindString(2, id)
                            stmt.executeUpdateDelete()
                        }
                    }
                }
                db.execSQL("CREATE UNIQUE INDEX index_target_analyses_normalizedProfileTitle ON target_analyses(normalizedProfileTitle)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shot_timer_sessions ADD COLUMN stageTimeLimitMillis INTEGER DEFAULT NULL")
            }
        }

        @Volatile
        private var INSTANCE: TargetDatabase? = null

        fun getDatabase(context: Context): TargetDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = createDatabase(context, "target_analysis_database")
                INSTANCE = instance
                instance
            }
        }

        internal fun createDatabase(context: Context, name: String): TargetDatabase =
            Room.databaseBuilder(
                    context.applicationContext,
                    TargetDatabase::class.java,
                    name
                )
                .addMigrations(MIGRATION_12_13, MIGRATION_13_14)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON;")
                    }
                })
                // Only disposable pre-release databases may be recreated. Schema 12 is
                // the first preserved baseline; version 13 migrates it explicitly.
                .fallbackToDestructiveMigrationFrom(
                    dropAllTables = true,
                    1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
                )
                .build()
    }
}
