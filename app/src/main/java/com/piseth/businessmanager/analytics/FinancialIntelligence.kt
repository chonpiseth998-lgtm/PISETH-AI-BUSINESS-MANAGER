package com.piseth.businessmanager.analytics

import com.piseth.businessmanager.data.Income
import com.piseth.businessmanager.data.Expense
import java.util.Calendar
import java.util.Locale

data class PeriodFinancial(
    val label: String,
    val income: Double,
    val expense: Double,
    val profit: Double
)

data class FinancialForecast(
    val income: Double,
    val expense: Double,
    val profit: Double,
    val forecastDays: Int = 30,
    val sampleDays: Int
)

data class FinancialIntelligenceResult(
    val totalIncome: Double,
    val totalExpense: Double,
    val netProfit: Double,
    val expenseRatio: Double,
    val currentMonthIncome: Double,
    val currentMonthExpense: Double,
    val previousMonthIncome: Double,
    val previousMonthExpense: Double,
    val incomeChangePercent: Double,
    val expenseChangePercent: Double,
    val dailyReports: List<PeriodFinancial>,
    val monthlyReports: List<PeriodFinancial>,
    val forecast: FinancialForecast,
    val warnings: List<String>
)

object FinancialIntelligence {

    fun analyze(
        incomes: List<Income>,
        expenses: List<Expense>
    ): FinancialIntelligenceResult {

        val totalIncome = incomes.sumOf { it.amount }
        val totalExpense = expenses.sumOf { it.amount }
        val netProfit = totalIncome - totalExpense

        val expenseRatio = if (totalIncome > 0) {
            totalExpense / totalIncome * 100
        } else {
            0.0
        }

        val now = Calendar.getInstance()

        val currentMonthStart = now.clone() as Calendar
        currentMonthStart.set(Calendar.DAY_OF_MONTH, 1)
        currentMonthStart.set(Calendar.HOUR_OF_DAY, 0)
        currentMonthStart.set(Calendar.MINUTE, 0)
        currentMonthStart.set(Calendar.SECOND, 0)
        currentMonthStart.set(Calendar.MILLISECOND, 0)

        val previousMonthStart =
            currentMonthStart.clone() as Calendar

        previousMonthStart.add(Calendar.MONTH, -1)

        val currentMonthIncome = incomes
            .filter { it.createdAt >= currentMonthStart.timeInMillis }
            .sumOf { it.amount }

        val currentMonthExpense = expenses
            .filter { it.createdAt >= currentMonthStart.timeInMillis }
            .sumOf { it.amount }

        val previousMonthIncome = incomes
            .filter {
                it.createdAt >= previousMonthStart.timeInMillis &&
                it.createdAt < currentMonthStart.timeInMillis
            }
            .sumOf { it.amount }

        val previousMonthExpense = expenses
            .filter {
                it.createdAt >= previousMonthStart.timeInMillis &&
                it.createdAt < currentMonthStart.timeInMillis
            }
            .sumOf { it.amount }

        fun changePercent(current: Double, previous: Double): Double {
            return if (previous > 0) {
                (current - previous) / previous * 100
            } else {
                0.0
            }
        }

        val dailyReports = buildDailyReports(
            incomes, expenses, now
        )

        val monthlyReports = buildMonthlyReports(
            incomes, expenses, now
        )

        val forecast = buildForecast(
            incomes, expenses, now
        )

        val warnings = mutableListOf<String>()

        if (netProfit < 0) {
            warnings.add("អាជីវកម្មកំពុងខាតបង់។ ត្រូវពិនិត្យចំណាយឡើងវិញ។")
        }

        if (totalIncome > 0 && expenseRatio >= 70) {
            warnings.add("ចំណាយមានកម្រិតខ្ពស់ជាង 70% នៃចំណូល។")
        }

        if (totalIncome == 0.0 && totalExpense > 0) {
            warnings.add("មានចំណាយ ប៉ុន្តែមិនទាន់មានចំណូល។")
        }

        if (warnings.isEmpty()) {
            warnings.add("មិនមានការព្រមានសំខាន់ៗទេ។")
        }

        return FinancialIntelligenceResult(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netProfit = netProfit,
            expenseRatio = expenseRatio,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            previousMonthIncome = previousMonthIncome,
            previousMonthExpense = previousMonthExpense,
            incomeChangePercent = changePercent(
                currentMonthIncome, previousMonthIncome
            ),
            expenseChangePercent = changePercent(
                currentMonthExpense, previousMonthExpense
            ),
            dailyReports = dailyReports,
            monthlyReports = monthlyReports,
            forecast = forecast,
            warnings = warnings
        )
    }

    private fun buildDailyReports(
        incomes: List<Income>,
        expenses: List<Expense>,
        now: Calendar
    ): List<PeriodFinancial> {

        val result = mutableListOf<PeriodFinancial>()

        for (dayOffset in 6 downTo 0) {
            val day = now.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, -dayOffset)
            day.set(Calendar.HOUR_OF_DAY, 0)
            day.set(Calendar.MINUTE, 0)
            day.set(Calendar.SECOND, 0)
            day.set(Calendar.MILLISECOND, 0)

            val start = day.timeInMillis
            val end = start + 24L * 60 * 60 * 1000

            val income = incomes.filter {
                it.createdAt >= start && it.createdAt < end
            }.sumOf { it.amount }

            val expense = expenses.filter {
                it.createdAt >= start && it.createdAt < end
            }.sumOf { it.amount }

            result.add(
                PeriodFinancial(
                    label = "${day.get(Calendar.DAY_OF_MONTH)}/" +
                        "${day.get(Calendar.MONTH) + 1}",
                    income = income,
                    expense = expense,
                    profit = income - expense
                )
            )
        }

        return result
    }

    private fun buildMonthlyReports(
        incomes: List<Income>,
        expenses: List<Expense>,
        now: Calendar
    ): List<PeriodFinancial> {

        val result = mutableListOf<PeriodFinancial>()

        for (monthOffset in 5 downTo 0) {
            val month = now.clone() as Calendar
            month.add(Calendar.MONTH, -monthOffset)
            month.set(Calendar.DAY_OF_MONTH, 1)
            month.set(Calendar.HOUR_OF_DAY, 0)
            month.set(Calendar.MINUTE, 0)
            month.set(Calendar.SECOND, 0)
            month.set(Calendar.MILLISECOND, 0)

            val start = month.timeInMillis

            val nextMonth = month.clone() as Calendar
            nextMonth.add(Calendar.MONTH, 1)
            val end = nextMonth.timeInMillis

            val income = incomes.filter {
                it.createdAt >= start && it.createdAt < end
            }.sumOf { it.amount }

            val expense = expenses.filter {
                it.createdAt >= start && it.createdAt < end
            }.sumOf { it.amount }

            val label = String.format(
                Locale.US,
                "%02d/%d",
                month.get(Calendar.MONTH) + 1,
                month.get(Calendar.YEAR)
            )

            result.add(
                PeriodFinancial(
                    label = label,
                    income = income,
                    expense = expense,
                    profit = income - expense
                )
            )
        }

        return result
    }

    private fun buildForecast(
        incomes: List<Income>,
        expenses: List<Expense>,
        now: Calendar
    ): FinancialForecast {

        val start = now.clone() as Calendar
        start.add(Calendar.DAY_OF_YEAR, -89)
        start.set(Calendar.HOUR_OF_DAY, 0)
        start.set(Calendar.MINUTE, 0)
        start.set(Calendar.SECOND, 0)
        start.set(Calendar.MILLISECOND, 0)

        val startTime = start.timeInMillis
        val endTime = now.timeInMillis

        val recentIncomes = incomes.filter {
            it.createdAt >= startTime && it.createdAt <= endTime
        }

        val recentExpenses = expenses.filter {
            it.createdAt >= startTime && it.createdAt <= endTime
        }

        val sampleDays = 90

        val averageDailyIncome =
            recentIncomes.sumOf { it.amount } / sampleDays

        val averageDailyExpense =
            recentExpenses.sumOf { it.amount } / sampleDays

        val forecastIncome = averageDailyIncome * 30
        val forecastExpense = averageDailyExpense * 30

        return FinancialForecast(
            income = forecastIncome,
            expense = forecastExpense,
            profit = forecastIncome - forecastExpense,
            forecastDays = 30,
            sampleDays = sampleDays
        )
    }
}

