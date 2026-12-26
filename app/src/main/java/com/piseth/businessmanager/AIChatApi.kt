package com.piseth.businessmanager

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object AIChatApi {

    private const val API_URL =
        "https://piseth-ai-business-manager.onrender.com/ai/chat"

    suspend fun sendMessage(
        message: String,
        language: String = "km",
        businessContext: String? = null
    ): String = withContext(Dispatchers.IO) {

        var connection: HttpURLConnection? = null

        try {
            val requestBody = JSONObject().apply {
                put("language", language)
                put("message", message)

                if (!businessContext.isNullOrBlank()) {
                    put("business_context", businessContext)
                }
            }

            connection = (URL(API_URL).openConnection()
                    as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 60000
                doOutput = true

                setRequestProperty(
                    "Content-Type",
                    "application/json"
                )
                setRequestProperty(
                    "Accept",
                    "application/json"
                )
            }

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(Charsets.UTF_8)
                )
            }

            val responseCode = connection.responseCode

            val responseStream =
                if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

            val responseText = responseStream
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: ""

            if (responseCode !in 200..299) {
                val errorMessage = try {
                    JSONObject(responseText)
                        .optString("detail", responseText)
                } catch (e: Exception) {
                    responseText
                }

                throw IOException(
                    "Server error ($responseCode): $errorMessage"
                )
            }

            val json = JSONObject(responseText)

            if (json.optString("status") != "success") {
                throw IOException("AI response was unsuccessful.")
            }

            val answer = json.optString("answer")

            if (answer.isBlank()) {
                throw IOException("AI returned an empty answer.")
            }

            answer

        } finally {
            connection?.disconnect()
        }
    }
}
