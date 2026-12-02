package com.eli.ballisticspec.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.eli.ballisticspec.core.model.ProfileTitlePolicy

class DuplicateNormalizedKeyException(val normalizedKey: String) :
    IllegalStateException("Duplicate normalized key: $normalizedKey")

class InvalidNormalizedLabelException(val recordId: String) :
    IllegalStateException("Invalid label for record ID $recordId")

/**
 * Pure KMP SQLite schema migration and normalized uniqueness helpers built on [SQLiteConnection].
 */
object SqliteSchemaMigrationHelper {
    private val identifierPattern = Regex("^[A-Za-z_][A-Za-z0-9_]*$")

    fun readUserVersion(connection: SQLiteConnection): Int =
        connection.prepare("PRAGMA user_version").use { statement ->
            check(statement.step()) { "Failed to read PRAGMA user_version" }
            statement.getInt(0)
        }

    fun setUserVersion(connection: SQLiteConnection, version: Int) {
        require(version >= 0) { "Schema user_version must be non-negative: $version" }
        connection.execSQL("PRAGMA user_version = $version")
    }

    fun migrateAddNormalizedUniqueKey(
        connection: SQLiteConnection,
        tableName: String,
        idColumn: String,
        labelColumn: String,
        keyColumn: String,
        indexName: String,
        filterClause: String? = null
    ) {
        val table = requireIdentifier(tableName)
        val idCol = requireIdentifier(idColumn)
        val labelCol = requireIdentifier(labelColumn)
        val keyCol = requireIdentifier(keyColumn)
        val idxName = requireIdentifier(indexName)

        inTransaction(connection) {
            val whereClause = filterClause?.takeIf { it.isNotBlank() }?.let { " WHERE $it" } ?: ""
            val rows = mutableListOf<Pair<String, String>>()
            val seenKeys = mutableMapOf<String, String>()

            connection.prepare("SELECT $idCol, $labelCol FROM $table$whereClause ORDER BY $idCol").use { statement ->
                while (statement.step()) {
                    val id = statement.getText(0)
                    val label = statement.getText(1)
                    if (!ProfileTitlePolicy.isValid(label)) {
                        throw InvalidNormalizedLabelException(id)
                    }
                    val key = ProfileTitlePolicy.key(label)
                    val existing = seenKeys.put(key, id)
                    if (existing != null) {
                        throw DuplicateNormalizedKeyException(key)
                    }
                    rows.add(id to key)
                }
            }

            connection.execSQL("ALTER TABLE $table ADD COLUMN $keyCol TEXT DEFAULT NULL")
            if (rows.isNotEmpty()) {
                connection.prepare("UPDATE $table SET $keyCol = ? WHERE $idCol = ?").use { update ->
                    for ((id, key) in rows) {
                        update.reset()
                        update.bindText(1, key)
                        update.bindText(2, id)
                        update.step()
                    }
                }
            }
            connection.execSQL("CREATE UNIQUE INDEX $idxName ON $table($keyCol)")
        }
    }

    fun upsertKeyedEntry(
        connection: SQLiteConnection,
        tableName: String,
        id: String,
        label: String,
        isUnkeyedSnapshot: Boolean
    ) {
        val table = requireIdentifier(tableName)
        if (!isUnkeyedSnapshot && !ProfileTitlePolicy.isValid(label)) {
            throw InvalidNormalizedLabelException(id)
        }
        val key = if (isUnkeyedSnapshot) null else ProfileTitlePolicy.key(label)

        inTransaction(connection) {
            if (key != null) {
                val duplicateExists = connection.prepare(
                    "SELECT EXISTS(SELECT 1 FROM $table WHERE normalized_key = ? AND id != ?)"
                ).use { statement ->
                    statement.bindText(1, key)
                    statement.bindText(2, id)
                    check(statement.step())
                    statement.getLong(0) == 1L
                }
                if (duplicateExists) {
                    throw DuplicateNormalizedKeyException(key)
                }
            }

            val rowExists = connection.prepare(
                "SELECT EXISTS(SELECT 1 FROM $table WHERE id = ?)"
            ).use { statement ->
                statement.bindText(1, id)
                check(statement.step())
                statement.getLong(0) == 1L
            }

            if (rowExists) {
                connection.prepare(
                    "UPDATE $table SET label = ?, is_snapshot = ?, normalized_key = ? WHERE id = ?"
                ).use { update ->
                    update.bindText(1, label)
                    update.bindLong(2, if (isUnkeyedSnapshot) 1L else 0L)
                    if (key != null) update.bindText(3, key) else update.bindNull(3)
                    update.bindText(4, id)
                    update.step()
                }
            } else {
                connection.prepare(
                    "INSERT INTO $table (id, label, is_snapshot, normalized_key) VALUES (?, ?, ?, ?)"
                ).use { insert ->
                    insert.bindText(1, id)
                    insert.bindText(2, label)
                    insert.bindLong(3, if (isUnkeyedSnapshot) 1L else 0L)
                    if (key != null) insert.bindText(4, key) else insert.bindNull(4)
                    insert.step()
                }
            }
        }
    }

    private fun requireIdentifier(value: String): String {
        require(identifierPattern.matches(value)) { "Invalid SQL identifier: $value" }
        return value
    }

    private inline fun <R> inTransaction(connection: SQLiteConnection, block: () -> R): R {
        connection.execSQL("BEGIN IMMEDIATE")
        try {
            val result = block()
            connection.execSQL("COMMIT")
            return result
        } catch (failure: Throwable) {
            try {
                connection.execSQL("ROLLBACK")
            } catch (rollbackFailure: Throwable) {
                if (rollbackFailure !== failure) failure.addSuppressed(rollbackFailure)
            }
            throw failure
        }
    }
}
