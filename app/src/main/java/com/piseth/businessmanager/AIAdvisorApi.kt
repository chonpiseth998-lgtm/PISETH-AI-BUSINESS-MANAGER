package com.piseth.businessmanager

import com.piseth.businessmanager.data.Income
import com.piseth.businessmanager.data.Expense
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AIAdvisorApi {

    private const val BASE_URL =
        "https://piseth-ai-business-manager.onrender.com"

    suspend fun analyze(
        incomes: List<Income>,
        expenses: List<Expense>,
        language: String = "en"
    ): JSONObject = withContext(Dispatchers.IO) {

        val request = JSONObject()

        request.put("language", language)

        val incomeArray = JSONArray()

        incomes.forEach { item ->
            incomeArray.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("amount", item.amount)
                    put("category", item.category)
                }
            )
        }

        val expenseArray = JSONArray()

        expenses.forEach { item ->
            expenseArray.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("amount", item.amount)
                    put("category", item.category)
                }
            )
        }

        request.put("incomes", incomeArray)
        request.put("expenses", expenseArray)

        val connection =
            URL("$BASE_URL/ai/advisor")
                .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 60000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            connection.outputStream.use { output ->
                output.write(request.toString().toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode

            val responseStream =
                if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

            val responseText = responseStream
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: ""

            if (responseCode !in 200..299) {
                throw Exception(
                    "Backend Error $responseCode: $responseText"
                )
            }

            JSONObject(responseText)

        } finally {
            connection.disconnect()
        }
    }
}
