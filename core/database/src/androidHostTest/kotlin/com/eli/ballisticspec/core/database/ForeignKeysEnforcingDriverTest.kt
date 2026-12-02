package com.eli.ballisticspec.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.execSQL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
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
class ForeignKeysEnforcingDriverTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun forwardsDelegateConnectionPoolCapability() {
        val unpooled = object : SQLiteDriver {
            override val hasConnectionPool: Boolean = false
            override fun open(fileName: String): SQLiteConnection = error("unused")
        }
        val pooled = object : SQLiteDriver {
            override val hasConnectionPool: Boolean = true
            override fun open(fileName: String): SQLiteConnection = error("unused")
        }
        assertTrue(!ForeignKeysEnforcingDriver(unpooled).hasConnectionPool)
        assertTrue(ForeignKeysEnforcingDriver(pooled).hasConnectionPool)
    }

    @Test
    fun cascadeDeleteWorksAcrossIndependentConnections() {
        val fileName = temporaryFolder.root.resolve("fixture.db").absolutePath
        val driver = createForeignKeysEnforcingDriver()
        driver.open(fileName).use { writer ->
            writer.execSQL("CREATE TABLE parent (id INTEGER PRIMARY KEY)")
            writer.execSQL(
                "CREATE TABLE child (id INTEGER PRIMARY KEY, parent_id INTEGER NOT NULL " +
                    "REFERENCES parent(id) ON DELETE CASCADE)"
            )
            writer.execSQL("INSERT INTO parent VALUES (1)")
            writer.execSQL("INSERT INTO child VALUES (10, 1)")
            driver.open(fileName).use { second ->
                assertEquals(1L, writer.readLong("PRAGMA foreign_keys"))
                assertEquals(1L, second.readLong("PRAGMA foreign_keys"))
                assertEquals(1L, writer.readLong("SELECT COUNT(*) FROM child"))
                second.execSQL("DELETE FROM parent WHERE id = 1")
                assertEquals(0L, writer.readLong("SELECT COUNT(*) FROM child"))
            }
        }
    }

    @Test
    fun closesConnectionAndPreservesInitializationFailure() {
        val failure = IllegalStateException("Unable to initialize the connection")
        val closeFailure = IllegalStateException("Unable to close the connection")
        var closed = false
        createForeignKeysEnforcingDriver().open(":memory:").use { underlying ->
            val failingConnection = object : SQLiteConnection by underlying {
                override fun prepare(sql: String): SQLiteStatement = throw failure

                override fun close() {
                    closed = true
                    throw closeFailure
                }
            }
            val driver = ForeignKeysEnforcingDriver(
                object : SQLiteDriver {
                    override fun open(fileName: String): SQLiteConnection = failingConnection
                }
            )

            val caught = assertThrows(IllegalStateException::class.java) { driver.open("fixture") }
            assertSame(failure, caught)
            assertTrue(closed)
            assertSame(closeFailure, caught.suppressed.single())
        }
    }

    private fun SQLiteConnection.readLong(sql: String): Long = prepare(sql).use { statement ->
        check(statement.step())
        statement.getLong(0)
    }
}
