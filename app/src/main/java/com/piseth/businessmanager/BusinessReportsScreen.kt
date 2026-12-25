package com.piseth.businessmanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.piseth.businessmanager.data.Income
import com.piseth.businessmanager.data.Expense
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BusinessReportsScreen(
    incomes: List<Income>,
    expenses: List<Expense>
) {
    var reportType by remember { mutableStateOf("Daily") }

    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()

    val filteredIncomes = incomes.filter {
        val date = Instant.ofEpochMilli(it.createdAt)
            .atZone(zone).toLocalDate()

        if (reportType == "Daily") {
            date == today
        } else {
            date.year == today.year &&
                date.month == today.month
        }
    }

    val filteredExpenses = expenses.filter {
        val date = Instant.ofEpochMilli(it.createdAt)
            .atZone(zone).toLocalDate()

        if (reportType == "Daily") {
            date == today
        } else {
            date.year == today.year &&
                date.month == today.month
        }
    }

    val totalIncome = filteredIncomes.sumOf { it.amount }
    val totalExpense = filteredExpenses.sumOf { it.amount }
    val profit = totalIncome - totalExpense

    val dateText = if (reportType == "Daily") {
        today.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    } else {
        today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Business Reports",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            "របាយការណ៍អាជីវកម្ម",
            style = MaterialTheme.typography.bodyMedium
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = reportType == "Daily",
                onClick = { reportType = "Daily" },
                label = { Text("Daily / ប្រចាំថ្ងៃ") }
            )

            FilterChip(
                selected = reportType == "Monthly",
                onClick = { reportType = "Monthly" },
                label = { Text("Monthly / ប្រចាំខែ") }
            )
        }

        Text(
            dateText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        ReportResultCard(
            "Total Income / ចំណូលសរុប",
            totalIncome,
            MaterialTheme.colorScheme.primary
        )

        ReportResultCard(
            "Total Expense / ចំណាយសរុប",
            totalExpense,
            MaterialTheme.colorScheme.error
        )

        ReportResultCard(
            "Profit & Loss / ចំណេញ និងខាត",
            profit,
            if (profit >= 0)
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.error
        )

        HorizontalDivider()

        Text(
            "Transaction Summary",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text("Income Records: ${filteredIncomes.size}")
        Text("Expense Records: ${filteredExpenses.size}")

        Text(
            "This report uses recorded transaction dates.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ReportResultCard(
    title: String,
    amount: Double,
    amountColor: androidx.compose.ui.graphics.Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)

            Text(
                String.format(Locale.US, "$%,.2f", amount),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}
