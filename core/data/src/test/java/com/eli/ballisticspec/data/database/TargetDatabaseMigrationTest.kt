package com.eli.ballisticspec.data.database

import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import android.database.Cursor
import org.junit.Assert.assertNotNull
import org.junit.Test

class TargetDatabaseMigrationTest {

    @Test
    fun `migration 8 to 9 adds velocityUnitName column when missing`() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        val cursor = mockk<Cursor>(relaxed = true)

        // Mock cursor where velocityUnitName is NOT present
        every { db.query("PRAGMA table_info(`target_analyses`)") } returns cursor
        every { cursor.getColumnIndex("name") } returns 1
        every { cursor.moveToNext() } returnsMany listOf(true, true, false)
        every { cursor.getString(1) } returnsMany listOf("id", "title")

        TargetDatabase.MIGRATION_8_9.migrate(db)

        verify(exactly = 1) {
            db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `velocityUnitName` TEXT NOT NULL DEFAULT 'FEET_PER_SECOND'")
        }
        verify(exactly = 1) { cursor.close() }
    }

    @Test
    fun `migration 8 to 9 does not alter table when velocityUnitName already exists`() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        val cursor = mockk<Cursor>(relaxed = true)

        // Mock cursor where velocityUnitName IS present
        every { db.query("PRAGMA table_info(`target_analyses`)") } returns cursor
        every { cursor.getColumnIndex("name") } returns 1
        every { cursor.moveToNext() } returnsMany listOf(true, false)
        every { cursor.getString(1) } returns "velocityUnitName"

        TargetDatabase.MIGRATION_8_9.migrate(db)

        verify(exactly = 0) {
            db.execSQL("ALTER TABLE `target_analyses` ADD COLUMN `velocityUnitName` TEXT NOT NULL DEFAULT 'FEET_PER_SECOND'")
        }
        verify(exactly = 1) { cursor.close() }
    }

    @Test
    fun `migration 10 to 11 creates sectors stages target_cards and target_entries tables`() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        TargetDatabase.MIGRATION_10_11.migrate(db)

        verify(atLeast = 1) {
            db.execSQL(match { it.contains("CREATE TABLE IF NOT EXISTS `sectors`") })
            db.execSQL(match { it.contains("CREATE TABLE IF NOT EXISTS `stages`") })
            db.execSQL(match { it.contains("CREATE TABLE IF NOT EXISTS `target_cards`") })
            db.execSQL(match { it.contains("CREATE TABLE IF NOT EXISTS `target_entries`") })
            db.execSQL(match { it.contains("CREATE INDEX IF NOT EXISTS `index_stages_sectorId`") })
            db.execSQL(match { it.contains("CREATE INDEX IF NOT EXISTS `index_target_cards_stageId`") })
            db.execSQL(match { it.contains("CREATE INDEX IF NOT EXISTS `index_target_entries_cardId`") })
        }
    }

    @Test
    fun `migration 11 to 12 alters target_analyses with advanced profile fields`() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)

        TargetDatabase.MIGRATION_11_12.migrate(db)

        verify(atLeast = 1) {
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `mvTempTableJson`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `isMvTempTableEnabled`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `twistDirectionName`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `zeroHeightInches`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `zeroHeightDirection`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `zeroOffsetInches`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `zeroOffsetDirection`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `ssfElevation`") })
            db.execSQL(match { it.contains("ALTER TABLE `target_analyses` ADD COLUMN `ssfWindage`") })
        }
    }

    @Test
    fun `all migrations are registered in database companion`() {
        assertNotNull(TargetDatabase.MIGRATION_3_4)
        assertNotNull(TargetDatabase.MIGRATION_4_5)
        assertNotNull(TargetDatabase.MIGRATION_5_6)
        assertNotNull(TargetDatabase.MIGRATION_6_7)
        assertNotNull(TargetDatabase.MIGRATION_7_8)
        assertNotNull(TargetDatabase.MIGRATION_8_9)
        assertNotNull(TargetDatabase.MIGRATION_9_10)
        assertNotNull(TargetDatabase.MIGRATION_10_11)
        assertNotNull(TargetDatabase.MIGRATION_11_12)
    }
}
