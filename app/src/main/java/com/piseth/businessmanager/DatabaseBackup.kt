package com.piseth.businessmanager

import android.content.Context
import android.net.Uri
import com.piseth.businessmanager.data.BusinessDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

object DatabaseBackup {

    /**
     * Export the existing Room database
     * to a user-selected file.
     */
    suspend fun exportDatabase(
        context: Context,
        destinationUri: Uri
    ) = withContext(Dispatchers.IO) {

        val database = BusinessDatabase.getDatabase(context)

        // Checkpoint Room's WAL data before copying.
        database.openHelper.writableDatabase
            .query("PRAGMA wal_checkpoint(FULL)")
            .use { }

        val databaseFile = context.getDatabasePath(
            "piseth_business_manager.db"
        )

        if (!databaseFile.exists()) {
            throw IOException("Database file not found.")
        }

        val output = context.contentResolver
            .openOutputStream(destinationUri, "w")
            ?: throw IOException("Cannot open backup destination.")

        output.use { stream ->
            databaseFile.inputStream().use { input ->
                input.copyTo(stream)
            }
        }
    }
}
