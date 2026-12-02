package com.eli.ballisticspec.core.database

import android.database.sqlite.SQLiteException
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class SyntheticSqliteMigrationAndUniquenessTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun migratesSyntheticSchemaBackfillsNormalizedKeysAndSurvivesCloseAndReopen() {
        val dbPath = temporaryFolder.root.resolve("synthetic-migration.db").absolutePath
        val driver = createForeignKeysEnforcingDriver()

        driver.open(dbPath).use { conn ->
            createV1Tables(conn)
            insertV1Entry(conn, "e1", "Cafe\u0301", isSnapshot = false)
            insertV1Entry(conn, "e2", "Beta", isSnapshot = false)
            insertV1Entry(conn, "s1", "Snapshot Same", isSnapshot = true)
            insertV1Entry(conn, "s2", "Snapshot Same", isSnapshot = true)
            conn.execSQL("INSERT INTO child_notes (id, entry_id, body) VALUES ('c1', 'e1', 'note 1')")
            conn.execSQL("INSERT INTO child_notes (id, entry_id, body) VALUES ('c2', 's1', 'snapshot note')")
            SqliteSchemaMigrationHelper.setUserVersion(conn, 1)
        }

        driver.open(dbPath).use { conn ->
            assertEquals(1L, conn.readLong("PRAGMA foreign_keys"))
            assertEquals(1, SqliteSchemaMigrationHelper.readUserVersion(conn))

            SqliteSchemaMigrationHelper.migrateAddNormalizedUniqueKey(
                connection = conn,
                tableName = "entries",
                idColumn = "id",
                labelColumn = "label",
                keyColumn = "normalized_key",
                indexName = "index_entries_normalized_key",
                filterClause = "is_snapshot = 0"
            )
            conn.execSQL("ALTER TABLE entries ADD COLUMN extra_limit INTEGER DEFAULT NULL")
            SqliteSchemaMigrationHelper.setUserVersion(conn, 3)
        }

        driver.open(dbPath).use { conn ->
            assertEquals(3, SqliteSchemaMigrationHelper.readUserVersion(conn))
            assertTrue(conn.hasColumn("entries", "extra_limit"))
            assertEquals("caf\u00e9", conn.readTextOrNull("SELECT normalized_key FROM entries WHERE id = 'e1'"))
            assertEquals("beta", conn.readTextOrNull("SELECT normalized_key FROM entries WHERE id = 'e2'"))
            assertNull(conn.readTextOrNull("SELECT normalized_key FROM entries WHERE id = 's1'"))
            assertNull(conn.readTextOrNull("SELECT normalized_key FROM entries WHERE id = 's2'"))

            assertThrows(SQLiteException::class.java) {
                conn.execSQL(
                    "INSERT INTO entries (id, label, is_snapshot, normalized_key) " +
                        "VALUES ('e3', 'Cafe', 0, 'caf\u00e9')"
                )
            }

            conn.execSQL("DELETE FROM entries WHERE id = 'e1'")
            assertEquals(0L, conn.readLong("SELECT COUNT(*) FROM child_notes WHERE id = 'c1'"))
            assertEquals(1L, conn.readLong("SELECT COUNT(*) FROM child_notes WHERE id = 'c2'"))
        }
    }

    @Test
    fun rejectsDuplicateUnicodeEquivalentBlankAndOverlongLabelsWithoutCorruptingDatabase() {
        val driver = createForeignKeysEnforcingDriver()

        val duplicateDb = temporaryFolder.root.resolve("dup-reject.db").absolutePath
        driver.open(duplicateDb).use { conn ->
            createV1Tables(conn)
            insertV1Entry(conn, "a1", "Alpha\u0301", isSnapshot = false)
            insertV1Entry(conn, "a2", "  ALPH\u00c1  ", isSnapshot = false)
            SqliteSchemaMigrationHelper.setUserVersion(conn, 1)
        }
        driver.open(duplicateDb).use { conn ->
            val failure = assertThrows(DuplicateNormalizedKeyException::class.java) {
                SqliteSchemaMigrationHelper.migrateAddNormalizedUniqueKey(
                    connection = conn,
                    tableName = "entries",
                    idColumn = "id",
                    labelColumn = "label",
                    keyColumn = "normalized_key",
                    indexName = "index_entries_normalized_key",
                    filterClause = "is_snapshot = 0"
                )
            }
            assertEquals("alph\u00e1", failure.normalizedKey)
        }
        driver.open(duplicateDb).use { conn ->
            assertEquals(1, SqliteSchemaMigrationHelper.readUserVersion(conn))
            assertFalse(conn.hasColumn("entries", "normalized_key"))
        }

        val blankDb = temporaryFolder.root.resolve("blank-reject.db").absolutePath
        driver.open(blankDb).use { conn ->
            createV1Tables(conn)
            insertV1Entry(conn, "b1", "   ", isSnapshot = false)
            SqliteSchemaMigrationHelper.setUserVersion(conn, 1)
        }
        driver.open(blankDb).use { conn ->
            val failure = assertThrows(InvalidNormalizedLabelException::class.java) {
                SqliteSchemaMigrationHelper.migrateAddNormalizedUniqueKey(
                    connection = conn,
                    tableName = "entries",
                    idColumn = "id",
                    labelColumn = "label",
                    keyColumn = "normalized_key",
                    indexName = "index_entries_normalized_key",
                    filterClause = "is_snapshot = 0"
                )
            }
            assertEquals("b1", failure.recordId)
        }
        driver.open(blankDb).use { conn ->
            assertEquals(1, SqliteSchemaMigrationHelper.readUserVersion(conn))
            assertFalse(conn.hasColumn("entries", "normalized_key"))
        }

        val longDb = temporaryFolder.root.resolve("long-reject.db").absolutePath
        driver.open(longDb).use { conn ->
            createV1Tables(conn)
            insertV1Entry(conn, "l1", "a".repeat(51), isSnapshot = false)
            SqliteSchemaMigrationHelper.setUserVersion(conn, 1)
        }
        driver.open(longDb).use { conn ->
            val failure = assertThrows(InvalidNormalizedLabelException::class.java) {
                SqliteSchemaMigrationHelper.migrateAddNormalizedUniqueKey(
                    connection = conn,
                    tableName = "entries",
                    idColumn = "id",
                    labelColumn = "label",
                    keyColumn = "normalized_key",
                    indexName = "index_entries_normalized_key",
                    filterClause = "is_snapshot = 0"
                )
            }
            assertEquals("l1", failure.recordId)
        }
        driver.open(longDb).use { conn ->
            assertEquals(1, SqliteSchemaMigrationHelper.readUserVersion(conn))
            assertFalse(conn.hasColumn("entries", "normalized_key"))
        }
    }

    @Test
    fun preservesChildReferencesAcrossUpdatesAndEnforcesNormalizedUniquenessOnReopen() {
        val dbPath = temporaryFolder.root.resolve("upsert-reopen.db").absolutePath
        val driver = createForeignKeysEnforcingDriver()

        driver.open(dbPath).use { conn ->
            createV1Tables(conn)
            SqliteSchemaMigrationHelper.migrateAddNormalizedUniqueKey(
                connection = conn,
                tableName = "entries",
                idColumn = "id",
                labelColumn = "label",
                keyColumn = "normalized_key",
                indexName = "index_entries_normalized_key",
                filterClause = "is_snapshot = 0"
            )
            SqliteSchemaMigrationHelper.upsertKeyedEntry(
                connection = conn,
                tableName = "entries",
                id = "p1",
                label = "North Station",
                isUnkeyedSnapshot = false
            )
            conn.execSQL("INSERT INTO child_notes (id, entry_id, body) VALUES ('n1', 'p1', 'keep me')")

            SqliteSchemaMigrationHelper.upsertKeyedEntry(
                connection = conn,
                tableName = "entries",
                id = "p1",
                label = "North Station Updated",
                isUnkeyedSnapshot = false
            )
            assertEquals(1L, conn.readLong("SELECT COUNT(*) FROM child_notes WHERE id = 'n1' AND entry_id = 'p1'"))

            val dup = assertThrows(DuplicateNormalizedKeyException::class.java) {
                SqliteSchemaMigrationHelper.upsertKeyedEntry(
                    connection = conn,
                    tableName = "entries",
                    id = "p2",
                    label = "  north station updated  ",
                    isUnkeyedSnapshot = false
                )
            }
            assertEquals("north station updated", dup.normalizedKey)
            assertEquals(0L, conn.readLong("SELECT COUNT(*) FROM entries WHERE id = 'p2'"))
        }

        driver.open(dbPath).use { conn ->
            assertEquals("North Station Updated", conn.readTextOrNull("SELECT label FROM entries WHERE id = 'p1'"))
            assertEquals("north station updated", conn.readTextOrNull("SELECT normalized_key FROM entries WHERE id = 'p1'"))
            assertEquals(1L, conn.readLong("SELECT COUNT(*) FROM child_notes WHERE id = 'n1' AND entry_id = 'p1'"))
        }
    }

    private fun createV1Tables(conn: SQLiteConnection) {
        conn.execSQL(
            "CREATE TABLE entries (id TEXT PRIMARY KEY NOT NULL, label TEXT NOT NULL, is_snapshot INTEGER NOT NULL)"
        )
        conn.execSQL(
            "CREATE TABLE child_notes (id TEXT PRIMARY KEY NOT NULL, entry_id TEXT NOT NULL " +
                "REFERENCES entries(id) ON DELETE CASCADE, body TEXT NOT NULL)"
        )
    }

    private fun insertV1Entry(conn: SQLiteConnection, id: String, label: String, isSnapshot: Boolean) {
        conn.prepare("INSERT INTO entries (id, label, is_snapshot) VALUES (?, ?, ?)").use { stmt ->
            stmt.bindText(1, id)
            stmt.bindText(2, label)
            stmt.bindLong(3, if (isSnapshot) 1L else 0L)
            stmt.step()
        }
    }

    private fun SQLiteConnection.readLong(sql: String): Long = prepare(sql).use { statement ->
        check(statement.step())
        statement.getLong(0)
    }

    private fun SQLiteConnection.readTextOrNull(sql: String): String? = prepare(sql).use { statement ->
        check(statement.step())
        if (statement.isNull(0)) null else statement.getText(0)
    }

    private fun SQLiteConnection.hasColumn(tableName: String, columnName: String): Boolean =
        prepare("PRAGMA table_info($tableName)").use { statement ->
            while (statement.step()) {
                if (statement.getText(1) == columnName) return true
            }
            false
        }
}
