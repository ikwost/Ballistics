package com.eli.ballisticspec.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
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
    version = 12,
    exportSchema = true
)
abstract class TargetDatabase : RoomDatabase() {

    abstract fun targetDao(): TargetDao
    abstract fun shotTimerDao(): ShotTimerDao
    abstract fun sectorDao(): SectorDao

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

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `shot_timer_sessions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `timestampEpochMillis` INTEGER NOT NULL,
                        `totalTimeMillis` INTEGER NOT NULL,
                        `shotCount` INTEGER NOT NULL,
                        `firstShotMillis` INTEGER NOT NULL,
                        `averageSplitMillis` INTEGER NOT NULL,
                        `bestSplitMillis` INTEGER NOT NULL,
                        `worstSplitMillis` INTEGER NOT NULL,
                        `parTimeMillis` INTEGER,
                        `sensitivityThreshold` REAL NOT NULL,
                        `echoLockoutMs` INTEGER NOT NULL,
                        `rangeEnvironmentName` TEXT NOT NULL,
                        `operatingModeName` TEXT NOT NULL,
                        `fkProfileId` TEXT,
                        `profileName` TEXT,
                        `fkTargetAnalysisId` TEXT,
                        `isDraft` INTEGER NOT NULL DEFAULT 0,
                        `notes` TEXT NOT NULL,
                        FOREIGN KEY(`fkProfileId`) REFERENCES `target_analyses`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`fkTargetAnalysisId`) REFERENCES `target_analyses`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shot_timer_sessions_fkProfileId` ON `shot_timer_sessions` (`fkProfileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shot_timer_sessions_fkTargetAnalysisId` ON `shot_timer_sessions` (`fkTargetAnalysisId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shot_timer_sessions_timestampEpochMillis` ON `shot_timer_sessions` (`timestampEpochMillis`)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `shot_records` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `sessionId` TEXT NOT NULL,
                        `shotNumber` INTEGER NOT NULL,
                        `splitTimeMillis` INTEGER NOT NULL,
                        `absoluteTimeMillis` INTEGER NOT NULL,
                        `peakRms` REAL NOT NULL,
                        `isLate` INTEGER NOT NULL DEFAULT 0,
                        `deltaToParMillis` INTEGER,
                        FOREIGN KEY(`sessionId`) REFERENCES `shot_timer_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shot_records_sessionId` ON `shot_records` (`sessionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shot_records_shotNumber` ON `shot_records` (`shotNumber`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `shot_timer_sessions` ADD COLUMN `drillPresetName` TEXT NOT NULL DEFAULT 'FREE_PRACTICE'")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `dragModelName` TEXT NOT NULL DEFAULT 'G1'")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `powderTempSensitivityFpsPerF` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroTemperatureCelsius` REAL NOT NULL DEFAULT 15.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroPressureHpa` REAL NOT NULL DEFAULT 1013.25")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `barrelTwistInches` REAL NOT NULL DEFAULT 10.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `bulletLengthInches` REAL NOT NULL DEFAULT 1.25")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `trueClickValueRatio` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `defaultReticleId` TEXT NOT NULL DEFAULT 'mil_dot'")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val cursor = db.query("PRAGMA table_info(`target_analyses`)")
                var hasVelocityUnit = false
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex != -1 && cursor.getString(nameIndex) == "velocityUnitName") {
                        hasVelocityUnit = true
                        break
                    }
                }
                cursor.close()
                if (!hasVelocityUnit) {
                    db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `velocityUnitName` TEXT NOT NULL DEFAULT 'FEET_PER_SECOND'")
                }
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroRelativeHumidityPercent` REAL NOT NULL DEFAULT 50.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroPowderTempCelsius` REAL NOT NULL DEFAULT 15.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroLookAngleDegrees` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroAzimuthDegrees` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroLatitudeDegrees` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroCrosswindMps` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroOffsetElevationMeters` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroOffsetWindageMeters` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroingLevelName` TEXT NOT NULL DEFAULT 'SIMPLE'")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `sectors` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAtEpochMillis` INTEGER NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `stages` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `sectorId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `timeLimitSeconds` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`sectorId`) REFERENCES `sectors`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stages_sectorId` ON `stages` (`sectorId`)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `target_cards` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `stageId` TEXT NOT NULL,
                        `profileId` TEXT,
                        `cardName` TEXT NOT NULL,
                        FOREIGN KEY(`stageId`) REFERENCES `stages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_target_cards_stageId` ON `target_cards` (`stageId`)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `target_entries` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `cardId` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `distanceMeters` REAL NOT NULL,
                        `inclinationDegrees` REAL NOT NULL,
                        `azimuthDegrees` REAL NOT NULL,
                        `windSpeedMps` REAL,
                        `windDirectionClock` REAL,
                        `targetWidthCm` REAL NOT NULL,
                        `targetHeightCm` REAL NOT NULL,
                        `targetShape` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`cardId`) REFERENCES `target_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_target_entries_cardId` ON `target_entries` (`cardId`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `mvTempTableJson` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `isMvTempTableEnabled` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `twistDirectionName` TEXT NOT NULL DEFAULT 'RIGHT_HAND'")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroHeightInches` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroHeightDirection` TEXT NOT NULL DEFAULT 'UP'")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroOffsetInches` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `zeroOffsetDirection` TEXT NOT NULL DEFAULT 'RIGHT'")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `ssfElevation` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `ssfWindage` REAL NOT NULL DEFAULT 1.0")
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
                .addMigrations(
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON;")
                    }
                })
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

