package com.eli.testai.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity

@Database(
    entities = [TargetAnalysisEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TargetDatabase : RoomDatabase() {

    abstract fun targetDao(): TargetDao

    companion object {
        @Volatile
        private var INSTANCE: TargetDatabase? = null

        fun getDatabase(context: Context): TargetDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TargetDatabase::class.java,
                    "target_analysis_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
