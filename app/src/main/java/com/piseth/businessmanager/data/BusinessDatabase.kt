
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

    suspend fun exportDatabase(
        context: Context,
        destinationUri: Uri
    ) = withContext(Dispatchers.IO) {

        val database = BusinessDatabase.getDatabase(context)

        val backupFile = File(
            context.cacheDir,
            "piseth_backup_temp.db"
        )

        if (backupFile.exists()) {
            backupFile.delete()
        }

        val safePath = backupFile.absolutePath
            .replace("'", "''")

        // Create a consistent SQLite snapshot.
        database.openHelper.writableDatabase
            .execSQL("VACUUM INTO '$safePath'")

        if (!backupFile.exists() || backupFile.length() == 0L) {
            throw IOException("Backup creation failed.")
        }

        try {
            val output = context.contentResolver
                .openOutputStream(destinationUri, "w")
                ?: throw IOException("Cannot open destination.")

            output.use { stream ->
                backupFile.inputStream().use { input ->
                    input.copyTo(stream)
                }
            }
        } finally {
            backupFile.delete()
        }
    }

    suspend fun validateBackup(
        context: Context,
        sourceUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {

        val tempFile = File(
            context.cacheDir,
            "piseth_restore_check.db"
        )

        try {
            val input = context.contentResolver
                .openInputStream(sourceUri)
                ?: return@withContext false

            input.use { stream ->
                tempFile.outputStream().use { output ->
                    stream.copyTo(output)
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) {
                return@withContext false
            }

            val checkDb = SQLiteDatabase.openDatabase(
                tempFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )

            checkDb.use { db ->
                db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    if (!cursor.moveToFirst()) {
                        return@withContext false
                    }

                    if (cursor.getString(0) != "ok") {
                        return@withContext false
                    }
                }

                db.rawQuery("PRAGMA user_version", null).use { cursor ->
                    if (!cursor.moveToFirst()) {
                        return@withContext false
                    }

                    if (cursor.getInt(0) != 2) {
                        return@withContext false
                    }
                }
            }

            true

        } catch (e: Exception) {
            false
        } finally {
            tempFile.delete()
        }
    }
}
