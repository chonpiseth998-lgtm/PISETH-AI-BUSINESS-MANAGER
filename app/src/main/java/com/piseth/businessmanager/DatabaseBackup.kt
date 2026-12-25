
package com.piseth.businessmanager

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import com.piseth.businessmanager.data.BusinessDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

object DatabaseBackup {

    private const val DB_NAME = "piseth_business_manager.db"

    private val requiredTables = setOf(
        "customers", "incomes", "expenses", "debts", "payments"
    )

    suspend fun exportDatabase(
        context: Context,
        destinationUri: Uri
    ) = withContext(Dispatchers.IO) {

        val db = BusinessDatabase.getDatabase(context)
        val backup = File(context.cacheDir, "backup_temp.db")

        backup.delete()

        val path = backup.absolutePath.replace("'", "''")

        db.openHelper.writableDatabase.execSQL(
            "VACUUM INTO '$path'"
        )

        if (!isValidDatabase(backup)) {
            backup.delete()
            throw IOException("Backup invalid.")
        }

        try {
            val output = context.contentResolver
                .openOutputStream(destinationUri, "w")
                ?: throw IOException("Cannot open destination.")

            output.use { stream ->
                backup.inputStream().use { input ->
                    input.copyTo(stream)
                }
            }
        } finally {
            backup.delete()
        }
    }

    suspend fun validateBackup(
        context: Context,
        sourceUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {

        val temp = File(context.cacheDir, "validate_temp.db")

        try {
            temp.delete()

            val input = context.contentResolver
                .openInputStream(sourceUri)
                ?: return@withContext false

            input.use { stream ->
                temp.outputStream().use { output ->
                    stream.copyTo(output)
                }
            }

            isValidDatabase(temp)

        } catch (e: Exception) {
            false
        } finally {
            temp.delete()
        }
    }

    suspend fun restoreDatabase(
        context: Context,
        sourceUri: Uri
    ) = withContext(Dispatchers.IO) {

        val dbFile = context.getDatabasePath(DB_NAME)
        val folder = dbFile.parentFile
            ?: throw IOException("Database folder not found.")

        val candidate = File(folder, "restore_candidate.db")
        val emergency = File(
            context.filesDir,
            "emergency_database_backup.db"
        )

        try {
            candidate.delete()

            val input = context.contentResolver
                .openInputStream(sourceUri)
                ?: throw IOException("Cannot read backup.")

            input.use { stream ->
                candidate.outputStream().use { output ->
                    stream.copyTo(output)
                }
            }

            if (!isValidDatabase(candidate)) {
                throw IOException("Invalid backup file.")
            }

            // Close Room before replacing database.
            BusinessDatabase.closeDatabase()

            // Preserve current database.
            if (dbFile.exists()) {
                dbFile.copyTo(emergency, overwrite = true)
            }

            // Remove SQLite sidecar files.
            File(dbFile.absolutePath + "-wal").delete()
            File(dbFile.absolutePath + "-shm").delete()
            File(dbFile.absolutePath + "-journal").delete()

            if (dbFile.exists() && !dbFile.delete()) {
                throw IOException("Cannot replace database.")
            }

            if (!candidate.renameTo(dbFile)) {
                candidate.copyTo(dbFile, overwrite = true)
                candidate.delete()
            }

            if (!isValidDatabase(dbFile)) {
                throw IOException("Restored database verification failed.")
            }

        } catch (e: Exception) {

            // Restore emergency copy if replacement failed.
            if (emergency.exists()) {
                dbFile.delete()
                emergency.copyTo(dbFile, overwrite = true)
            }

            throw e

        } finally {
            candidate.delete()
        }
    }

    private fun isValidDatabase(file: File): Boolean {

        if (!file.exists() || file.length() == 0L) {
            return false
        }

        return try {
            val db = SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )

            db.use { checkDb ->

                checkDb.rawQuery(
                    "PRAGMA integrity_check", null
                ).use { cursor ->
                    if (!cursor.moveToFirst() ||
                        cursor.getString(0) != "ok"
                    ) return false
                }

                checkDb.rawQuery(
                    "PRAGMA user_version", null
                ).use { cursor ->
                    if (!cursor.moveToFirst() ||
                        cursor.getInt(0) != 2
                    ) return false
                }

                checkDb.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table'",
                    null
                ).use { cursor ->
                    val tables = mutableSetOf<String>()

                    while (cursor.moveToNext()) {
                        tables.add(cursor.getString(0))
                    }

                    if (!tables.containsAll(requiredTables)) {
                        return false
                    }
                }
            }

            true
        } catch (e: Exception) {
            false
        }
    }
}
