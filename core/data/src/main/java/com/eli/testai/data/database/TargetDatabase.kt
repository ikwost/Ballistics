package com.eli.testai.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity

@Database(
    entities = [TargetAnalysisEntity::class],
    version = 5,
    exportSchema = false
)
abstract class TargetDatabase : RoomDatabase() {

    abstract fun targetDao(): TargetDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE target_analyses ADD COLUMN isActive INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE target_analyses ADD COLUMN distanceUnitName TEXT NOT NULL DEFAULT 'YARDS'")
                db.execSQL("ALTER TABLE target_analyses ADD COLUMN isSession INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: TargetDatabase? = null

        fun getDatabase(context: Context): TargetDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TargetDatabase::class.java,
                    "target_analysis_database"
                )
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
