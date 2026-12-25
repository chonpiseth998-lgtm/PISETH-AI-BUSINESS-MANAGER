
package com.piseth.businessmanager

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@Composable
fun BackupScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var message by remember {
        mutableStateOf("សូមបម្រុងទុកទិន្នន័យរបស់អ្នក")
    }

    var busy by remember {
        mutableStateOf(false)
    }

    val backupLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                "application/octet-stream"
            )
        ) { uri ->

            if (uri != null) {
                scope.launch {
                    busy = true

                    try {
                        DatabaseBackup.exportDatabase(
                            context,
                            uri
                        )

                        message = "Backup បានជោគជ័យ!"
                    } catch (e: Exception) {
                        message = "Backup បរាជ័យ: ${e.message}"
                    } finally {
                        busy = false
                    }
                }
            }
        }

    val checkLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->

            if (uri != null) {
                scope.launch {
                    busy = true

                    try {
                        val valid =
                            DatabaseBackup.validateBackup(
                                context,
                                uri
                            )

                        message = if (valid) {
                            "ឯកសារ Backup ត្រឹមត្រូវ។"
                        } else {
                            "ឯកសារ Backup មិនត្រឹមត្រូវ។"
                        }
                    } catch (e: Exception) {
                        message = "ពិនិត្យបរាជ័យ: ${e.message}"
                    } finally {
                        busy = false
                    }
                }
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            "Backup & Restore",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            "រក្សាទុក និងពិនិត្យឯកសារ Database របស់អ្នក។"
        )

        Button(
            onClick = {
                backupLauncher.launch(
                    "PISETH_Business_Backup.db"
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        ) {
            Text("បម្រុងទុកទិន្នន័យ (Backup)")
        }

        OutlinedButton(
            onClick = {
                checkLauncher.launch(
                    arrayOf(
                        "application/octet-stream",
                        "application/vnd.sqlite3",
                        "application/x-sqlite3"
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        ) {
            Text("ពិនិត្យឯកសារ Backup")
        }

        if (busy) {
            CircularProgressIndicator()
        }

        Text(message)

        Text(
            "ចំណាំ៖ ការស្ដារទិន្នន័យ (Restore) នឹងបន្ថែមនៅជំហានបន្ទាប់។",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
