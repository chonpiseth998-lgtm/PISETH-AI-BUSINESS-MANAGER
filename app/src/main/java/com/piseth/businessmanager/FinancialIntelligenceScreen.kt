package com.piseth.businessmanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piseth.businessmanager.analytics.FinancialIntelligence
import com.piseth.businessmanager.data.Income
import com.piseth.businessmanager.data.Expense
import java.util.Locale

private val FI_Navy = Color(0xFF101827)
private val FI_Gold = Color(0xFFD6AD55)
private val FI_Green = Color(0xFF16865B)
private val FI_Red = Color(0xFFC44848)

@Composable
fun FinancialIntelligenceScreen(
    incomes: List<Income>,
    expenses: List<Expense>
) {
    val result = remember(incomes, expenses) {
        FinancialIntelligence.analyze(incomes, expenses)
    }

    fun money(value: Double): String {
        return "$" + String.format(Locale.US, "%,.2f", value)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "AI BUSINESS INTELLIGENCE",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = FI_Navy
            )
            Text(
                "ប្រព័ន្ធវិភាគ និងព្យាករណ៍ហិរញ្ញវត្ថុ",
                color = Color.Gray
            )
        }

        item {
            FinancialCard(
                "TOTAL INCOME / ចំណូលសរុប",
                money(result.totalIncome),
                FI_Green
            )
        }

        item {
            FinancialCard(
                "TOTAL EXPENSE / ចំណាយសរុប",
                money(result.totalExpense),
                FI_Red
            )
        }

        item {
            FinancialCard(
                "NET PROFIT / LOSS",
                money(result.netProfit),
                if (result.netProfit >= 0) FI_Green else FI_Red
            )
        }

        item {
            FinancialCard(
                "EXPENSE RATIO / ភាគរយចំណាយ",
                String.format(Locale.US, "%.2f%%", result.expenseRatio),
                FI_Navy
            )
        }

        item {
            Text(
                "MONTHLY COMPARISON",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text("ប្រៀបធៀបខែនេះ និងខែមុន")
        }

        item {
            FinancialCard(
                "ចំណូលខែនេះ",
                money(result.currentMonthIncome),
                FI_Green
            )
        }

        item {
            FinancialCard(
                "ចំណូលខែមុន",
                money(result.previousMonthIncome),
                FI_Navy
            )
        }

        item {
            FinancialCard(
                "ការប្រែប្រួលចំណូល",
                String.format(
                    Locale.US,
                    "%+.2f%%",
                    result.incomeChangePercent
                ),
                if (result.incomeChangePercent >= 0) FI_Green else FI_Red
            )
        }

        item {
            FinancialCard(
                "ការប្រែប្រួលចំណាយ",
                String.format(
                    Locale.US,
                    "%+.2f%%",
                    result.expenseChangePercent
                ),
                if (result.expenseChangePercent <= 0) FI_Green else FI_Red
            )
        }

        item {
            Text(
                "30-DAY FINANCIAL FORECAST",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text("ការប៉ាន់ស្មានសម្រាប់ 30 ថ្ងៃខាងមុខ")
        }

        item {
            FinancialCard(
                "Forecast Income / ចំណូលរំពឹងទុក",
                money(result.forecast.income),
                FI_Green
            )
        }

        item {
            FinancialCard(
                "Forecast Expense / ចំណាយរំពឹងទុក",
                money(result.forecast.expense),
                FI_Red
            )
        }

        item {
            FinancialCard(
                "Forecast Profit / ប្រាក់ចំណេញរំពឹងទុក",
                money(result.forecast.profit),
                if (result.forecast.profit >= 0) FI_Green else FI_Red
            )
        }

        item {
            Text(
                "ការព្យាករណ៍នេះប្រើមធ្យមភាគទិន្នន័យ 90 ថ្ងៃ។ " +
                    "វាជាការប៉ាន់ស្មាន មិនមែនជាការធានាលទ្ធផលទេ។",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }

        item {
            Text(
                "DAILY REPORT / របាយការណ៍ប្រចាំថ្ងៃ",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        items(result.dailyReports) { report ->
            FinancialCard(
                report.label,
                "ចំណូល ${money(report.income)} | ចំណាយ ${money(report.expense)} | ចំណេញ ${money(report.profit)}",
                if (report.profit >= 0) FI_Green else FI_Red
            )
        }

        item {
            Text(
                "MONTHLY REPORT / របាយការណ៍ប្រចាំខែ",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        items(result.monthlyReports) { report ->
            FinancialCard(
                report.label,
                "ចំណូល ${money(report.income)} | ចំណាយ ${money(report.expense)} | ចំណេញ ${money(report.profit)}",
                if (report.profit >= 0) FI_Green else FI_Red
            )
        }

        item {
            Text(
                "BUSINESS WARNINGS / ការព្រមាន",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = FI_Red
            )
        }

        items(result.warnings) { warning ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFEEEE)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "⚠️ $warning",
                    modifier = Modifier.padding(14.dp),
                    color = FI_Red,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun FinancialCard(
    title: String,
    value: String,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                title,
                color = Color.Gray,
                fontSize = 13.sp
            )
            Text(
                value,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        }
    }
}
