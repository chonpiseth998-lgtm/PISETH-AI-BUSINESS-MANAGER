
package com.piseth.businessmanager

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piseth.businessmanager.data.Income
import com.piseth.businessmanager.data.Expense
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private val ReportGold = Color(0xFFD6AD55)
private val ReportGreen = Color(0xFF4CAF50)
private val ReportRed = Color(0xFFE57373)
private val ReportPanel = Color(0xFF151922)

@Composable
fun BusinessReportsScreen(
    incomes: List<Income>,
    expenses: List<Expense>
) {
    var selectedPeriod by remember { mutableStateOf("Daily") }

    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()

    val filteredIncome = incomes.filter {
        val date = Instant.ofEpochMilli(it.createdAt)
            .atZone(zone).toLocalDate()

        if (selectedPeriod == "Daily") date == today
        else date.year == today.year && date.month == today.month
    }

    val filteredExpense = expenses.filter {
        val date = Instant.ofEpochMilli(it.createdAt)
            .atZone(zone).toLocalDate()

        if (selectedPeriod == "Daily") date == today
        else date.year == today.year && date.month == today.month
    }

    val totalIncome = filteredIncome.sumOf { it.amount }
    val totalExpense = filteredExpense.sumOf { it.amount }
    val profit = totalIncome - totalExpense

    val expenseRatio = if (totalIncome > 0) {
        totalExpense / totalIncome * 100
    } else 0.0

    val maxValue = maxOf(totalIncome, totalExpense, 1.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B10))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Business Reports",
            color = ReportGold,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("Daily", "Monthly").forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    label = { Text(period) }
                )
            }
        }

        ReportCard("Total Income / ចំណូល", totalIncome, ReportGreen)
        ReportCard("Total Expense / ចំណាយ", totalExpense, ReportRed)

        ReportCard(
            if (profit >= 0) "Net Profit / ចំណេញ"
            else "Net Loss / ខាត",
            kotlin.math.abs(profit),
            if (profit >= 0) ReportGreen else ReportRed
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ReportPanel),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Income vs Expense",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(18.dp))

                ComparisonBar(
                    label = "Income",
                    value = totalIncome,
                    maxValue = maxValue,
                    color = ReportGreen
                )

                Spacer(Modifier.height(16.dp))

                ComparisonBar(
                    label = "Expense",
                    value = totalExpense,
                    maxValue = maxValue,
                    color = ReportRed
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ReportPanel),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Financial Analysis",
                    color = ReportGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    "Expense Ratio: ${String.format(Locale.US, "%.2f", expenseRatio)}%",
                    color = Color.White
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "Income Records: ${filteredIncome.size}",
                    color = Color.LightGray
                )

                Text(
                    "Expense Records: ${filteredExpense.size}",
                    color = Color.LightGray
                )
            }
        }
    }
}

@Composable
private fun ReportCard(
    title: String,
    amount: Double,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ReportPanel),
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

@Composable
private fun ComparisonBar(
    label: String,
    value: Double,
    maxValue: Double,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White)
            Text(
                "$${String.format(Locale.US, "%,.2f", value)}",
                color = color,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(13.dp)
                .background(
                    Color(0xFF303641),
                    RoundedCornerShape(10.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(
                        (value / maxValue).toFloat()
                            .coerceIn(0f, 1f)
                    )
                    .fillMaxHeight()
                    .background(color, RoundedCornerShape(10.dp))
            )
        }
    }
}
