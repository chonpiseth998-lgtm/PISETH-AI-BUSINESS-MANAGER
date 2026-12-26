package com.piseth.businessmanager.subscription

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun LicenseScreen(
    onBack: () -> Unit
) {
    var licenseKey by remember { mutableStateOf("") }
    var result by remember {
        mutableStateOf<LicenseApiResult?>(null)
    }
    var loading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            TextButton(onClick = onBack) {
                Text("← Back")
            }

            Text(
                text = "License Activation",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "PISETH AI BUSINESS MANAGER",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = licenseKey,
                onValueChange = {
                    licenseKey = it
                    result = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("License Key")
                },
                placeholder = {
                    Text("Enter your license key")
                },
                singleLine = true,
                visualTransformation =
                    PasswordVisualTransformation()
            )

            Button(
                onClick = {
                    if (licenseKey.isBlank()) {
                        result = LicenseApiResult(
                            success = false,
                            message = "Please enter your License Key"
                        )
                        return@Button
                    }

                    scope.launch {
                        loading = true
                        result = LicenseApi.activateLicense(
                            licenseKey
                        )
                        loading = false
                    }
                },
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("ACTIVATE LICENSE")
                }
            }

            OutlinedButton(
                onClick = {
                    if (licenseKey.isBlank()) {
                        result = LicenseApiResult(
                            success = false,
                            message = "Please enter your License Key"
                        )
                        return@OutlinedButton
                    }

                    scope.launch {
                        loading = true
                        result = LicenseApi.checkLicenseStatus(
                            licenseKey
                        )
                        loading = false
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("CHECK LICENSE STATUS")
            }

            result?.let { response ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor =
                            if (response.success) {
                                MaterialTheme.colorScheme
                                    .primaryContainer
                            } else {
                                MaterialTheme.colorScheme
                                    .errorContainer
                            }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {

                        Text(
                            text = if (response.success) {
                                "License Information"
                            } else {
                                "Request Failed"
                            },
                            fontWeight = FontWeight.Bold
                        )

                        if (response.success) {
                            Text("Status: ${response.status}")
                            Text("Plan: ${response.plan}")

                            response.expiresAt?.let {
                                Text("Expires: $it")
                            }

                            Text(
                                "Remaining Days: ${response.remainingDays}"
                            )
                        } else {
                            Text(response.message)
                        }
                    }
                }
            }
        }
    }
}
