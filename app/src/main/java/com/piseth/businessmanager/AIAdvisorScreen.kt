
package com.piseth.businessmanager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piseth.businessmanager.data.Income
import com.piseth.businessmanager.data.Expense
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

private val AdvisorGold = Color(0xFFD6AD55)
private val AdvisorGreen = Color(0xFF4CAF50)
private val AdvisorRed = Color(0xFFE57373)
private val AdvisorPanel = Color(0xFF151922)

@Composable
fun AIAdvisorScreen(
    incomes: List<Income>,
    expenses: List<Expense>
) {
    var language by remember { mutableStateOf("KH") }

    var isLoading by remember { mutableStateOf(false) }
    var onlineResult by remember { mutableStateOf<JSONObject?>(null) }
    var onlineError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    val totalIncome = incomes.sumOf { it.amount }
    val totalExpense = expenses.sumOf { it.amount }
    val profit = totalIncome - totalExpense

    val expenseRatio = if (totalIncome > 0) {
        totalExpense / totalIncome * 100
    } else 0.0

    val expenseGroups = expenses.groupBy {
        it.category.ifBlank { "Other" }
    }

    val highestExpense = expenseGroups.maxByOrNull {
        group -> group.value.sumOf { it.amount }
    }

    val highestCategory = highestExpense?.key ?: "N/A"
    val highestAmount = highestExpense?.value?.sumOf { it.amount } ?: 0.0

    val recommendations = mutableListOf<String>()

    if (totalIncome == 0.0 && totalExpense == 0.0) {
        recommendations.add(
            if (language == "KH")
                "សូមបញ្ចូលទិន្នន័យចំណូល និងចំណាយ ដើម្បីឱ្យ AI អាចវិភាគបាន។"
            else
                "Add income and expense records to start business analysis."
        )
    } else {
        if (profit < 0) {
            recommendations.add(
                if (language == "KH")
                    "អាជីវកម្មកំពុងខាត។ សូមពិនិត្យចំណាយ និងស្វែងរកវិធីបង្កើនចំណូល។"
                else
                    "Your business is operating at a loss. Review expenses and increase revenue."
            )
        } else {
            recommendations.add(
                if (language == "KH")
                    "អាជីវកម្មមានប្រាក់ចំណេញ។ បន្តតាមដានចំណូល និងចំណាយជាប្រចាំ។"
                else
                    "Your business is profitable. Continue monitoring income and expenses."
            )
        }

        if (expenseRatio > 70) {
            recommendations.add(
                if (language == "KH")
                    "ចំណាយខ្ពស់ជាង 70% នៃចំណូល។ គួរពិនិត្យចំណាយដែលមិនចាំបាច់។"
                else
                    "Expenses exceed 70% of income. Review unnecessary spending."
            )
        }

        if (highestExpense != null) {
            recommendations.add(
                if (language == "KH")
                    "ប្រភេទចំណាយខ្ពស់បំផុតគឺ $highestCategory។ សូមពិនិត្យប្រភេទចំណាយនេះ។"
                else
                    "Your highest expense category is $highestCategory. Review this category."
            )
        }
    }

    val onlineRecommendations = remember(onlineResult) {
        val array = onlineResult?.optJSONArray("recommendations")
        if (array == null) {
            emptyList()
        } else {
            (0 until array.length()).mapNotNull { index ->
                array.optString(index).takeIf {
                    it.isNotBlank() && it != "null"
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B10))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            "AI Business Advisor",
            color = AdvisorGold,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Your Business Intelligence Assistant",
            color = Color.LightGray,
            fontSize = 13.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = language == "KH",
                onClick = { language = "KH" },
                label = { Text("ភាសាខ្មែរ") }
            )

            FilterChip(
                selected = language == "EN",
                onClick = { language = "EN" },
                label = { Text("English") }
            )
        }

        AdvisorCard(
            if (language == "KH") "ចំណូលសរុប" else "Total Income",
            totalIncome,
            AdvisorGreen
        )

        AdvisorCard(
            if (language == "KH") "ចំណាយសរុប" else "Total Expenses",
            totalExpense,
            AdvisorRed
        )

        AdvisorCard(
            if (language == "KH") {
                if (profit >= 0) "ប្រាក់ចំណេញសុទ្ធ" else "ប្រាក់ខាតសុទ្ធ"
            } else {
                if (profit >= 0) "Net Profit" else "Net Loss"
            },
            kotlin.math.abs(profit),
            if (profit >= 0) AdvisorGreen else AdvisorRed
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AdvisorPanel
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (language == "KH") "ការវិភាគអាជីវកម្ម"
                    else "Business Analysis",
                    color = AdvisorGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    (if (language == "KH") "សមាមាត្រចំណាយ៖ "
                    else "Expense Ratio: ") +
                    String.format(Locale.US, "%.2f%%", expenseRatio),
                    color = Color.White
                )

                Text(
                    (if (language == "KH") "ប្រភេទចំណាយខ្ពស់៖ "
                    else "Highest Expense Category: ") +
                    highestCategory,
                    color = AdvisorRed
                )

                Text(
                    "$${String.format(Locale.US, "%,.2f", highestAmount)}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    (if (language == "KH") "ចំនួនកំណត់ត្រាចំណូល៖ "
                    else "Income Records: ") + incomes.size,
                    color = Color.LightGray
                )

                Text(
                    (if (language == "KH") "ចំនួនកំណត់ត្រាចំណាយ៖ "
                    else "Expense Records: ") + expenses.size,
                    color = Color.LightGray
                )
            }
        }

        // Online AI Analysis

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AdvisorPanel
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (language == "KH")
                        "Online AI Business Analysis"
                    else
                        "Online AI Business Analysis",
                    color = AdvisorGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    if (language == "KH")
                        "បញ្ជូនទិន្នន័យអាជីវកម្មទៅ Backend ដើម្បីទទួលការវិភាគ។"
                    else
                        "Send your business records to the online backend for analysis.",
                    color = Color.LightGray,
                    fontSize = 13.sp
                )

                Button(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            onlineError = null
                            onlineResult = null

                            try {
                                onlineResult = AIAdvisorApi.analyze(
                                    incomes = incomes,
                                    expenses = expenses,
                                    language = if (language == "KH") "km" else "en"
                                )
                            } catch (e: Exception) {
                                onlineError = e.message
                                    ?: "Unable to connect to backend."
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdvisorGold,
                        contentColor = Color.Black
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (language == "KH") "កំពុងវិភាគ..."
                            else "Analyzing..."
                        )
                    } else {
                        Text(
                            if (language == "KH")
                                "វិភាគជាមួយ Online AI"
                            else
                                "Analyze with Online AI",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onlineResult != null) {
                    Text(
                        if (language == "KH")
                            "ការវិភាគពី Backend បានជោគជ័យ"
                        else
                            "Backend Analysis Successful",
                        color = AdvisorGreen,
                        fontWeight = FontWeight.Bold
                    )

                    val result = onlineResult!!

                    val serverIncome =
                        result.optDouble("total_income", totalIncome)

                    val serverExpense =
                        result.optDouble("total_expense", totalExpense)

                    val serverProfit =
                        result.optDouble("net_profit", profit)

                    val serverRatio =
                        result.optDouble("expense_ratio", expenseRatio)

                    val serverCategory =
                        result.optString(
                            "highest_expense_category",
                            highestCategory
                        )

                    Text(
                        (if (language == "KH") "ចំណូល៖ " else "Income: ") +
                            String.format(Locale.US, "$%,.2f", serverIncome),
                        color = AdvisorGreen
                    )

                    Text(
                        (if (language == "KH") "ចំណាយ៖ " else "Expenses: ") +
                            String.format(Locale.US, "$%,.2f", serverExpense),
                        color = AdvisorRed
                    )

                    Text(
                        (if (language == "KH") "ចំណេញ/ខាត៖ " else "Net Profit/Loss: ") +
                            String.format(Locale.US, "$%,.2f", serverProfit),
                        color = if (serverProfit >= 0) AdvisorGreen else AdvisorRed
                    )

                    Text(
                        (if (language == "KH") "សមាមាត្រចំណាយ៖ " else "Expense Ratio: ") +
                            String.format(Locale.US, "%.2f%%", serverRatio),
                        color = Color.White
                    )

                    Text(
                        (if (language == "KH") "ចំណាយខ្ពស់បំផុត៖ " else "Highest Expense: ") +
                            serverCategory,
                        color = AdvisorGold
                    )

                    if (onlineRecommendations.isNotEmpty()) {
                        Divider(color = Color.DarkGray)

                        Text(
                            if (language == "KH")
                                "យោបល់ពី Backend"
                            else
                                "Backend Recommendations",
                            color = AdvisorGold,
                            fontWeight = FontWeight.Bold
                        )

                        onlineRecommendations.forEachIndexed { index, advice ->
                            Text(
                                "${index + 1}. $advice",
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                if (onlineError != null) {
                    Text(
                        (if (language == "KH")
                            "ការភ្ជាប់បរាជ័យ៖ "
                        else
                            "Connection failed: ") + onlineError,
                        color = AdvisorRed,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Existing Local Recommendations

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = AdvisorPanel
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (language == "KH") "យោបល់កែលម្អអាជីវកម្ម"
                    else "Business Recommendations",
                    color = AdvisorGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                recommendations.forEachIndexed { index, advice ->
                    Text(
                        "${index + 1}. $advice",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Text(
            if (language == "KH")
                "ចំណាំ៖ ការវិភាគ Online ប្រើ Backend V5.0។"
            else
                "Note: Online analysis uses PISETH AI BUSINESS MANAGER Backend V5.0.",
            color = Color.Gray,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun AdvisorCard(
    title: String,
    amount: Double,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AdvisorPanel
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.LightGray, fontSize = 14.sp)

            Spacer(Modifier.height(6.dp))

            Text(
                "$${String.format(Locale.US, "%,.2f", amount)}",
                color = color,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
