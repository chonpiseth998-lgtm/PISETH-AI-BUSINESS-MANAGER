package com.piseth.businessmanager.subscription

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LicenseApiResult(
    val success: Boolean,
    val status: String = "",
    val plan: String = "",
    val activatedAt: String? = null,
    val expiresAt: String? = null,
    val remainingDays: Int = 0,
    val message: String = ""
)

object LicenseApi {

    private const val BASE_URL =
        "https://piseth-ai-business-manager.onrender.com"

    suspend fun activateLicense(
        licenseKey: String
    ): LicenseApiResult = withContext(Dispatchers.IO) {

        request(
            path = "/license/activate",
            method = "POST",
            body = JSONObject().put(
                "license_key",
                licenseKey.trim()
            )
        )
    }

    suspend fun checkLicenseStatus(
        licenseKey: String
    ): LicenseApiResult = withContext(Dispatchers.IO) {

        val encodedKey = URLEncoder.encode(
            licenseKey.trim(),
            "UTF-8"
        )

        request(
            path = "/license/status?license_key=$encodedKey",
            method = "GET"
        )
    }

    private fun request(
        path: String,
        method: String,
        body: JSONObject? = null
    ): LicenseApiResult {

        var connection: HttpURLConnection? = null

        return try {

            connection = URL(BASE_URL + path)
                .openConnection() as HttpURLConnection

            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 20000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            if (method == "POST") {
                connection.doOutput = true
                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                connection.outputStream.use { output ->
                    output.write(
                        body.toString().toByteArray(Charsets.UTF_8)
                    )
                }
            }

            val responseCode = connection.responseCode

            val stream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = stream?.bufferedReader()?.use {
                it.readText()
            } ?: ""

            val json = JSONObject(responseText)

            if (responseCode in 200..299) {

                LicenseApiResult(
                    success = true,
                    status = json.optString("status"),
                    plan = json.optString("plan"),
                    activatedAt = json.optString(
                        "activated_at"
                    ).takeIf { it.isNotBlank() },
                    expiresAt = json.optString(
                        "expires_at"
                    ).takeIf { it.isNotBlank() },
                    remainingDays = json.optInt(
                        "remaining_days",
                        0
                    )
                )

            } else {

                LicenseApiResult(
                    success = false,
                    message = json.optString(
                        "detail",
                        "License request failed"
                    )
                )
            }

        } catch (e: Exception) {

            LicenseApiResult(
                success = false,
                message = e.message ?: "Network error"
            )

        } finally {
            connection?.disconnect()
        }
    }
}
