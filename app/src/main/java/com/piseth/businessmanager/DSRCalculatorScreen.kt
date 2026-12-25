package com.piseth.businessmanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun DSRCalculatorScreen() {

    var monthlyIncome by remember { mutableStateOf("") }
    var existingDebt by remember { mutableStateOf("") }
    var newInstallment by remember { mutableStateOf("") }

    fun number(value: String): Double {
        return value.replace(",", "").toDoubleOrNull() ?: 0.0
    }

    val income = number(monthlyIncome)
    val debt = number(existingDebt)
    val installment = number(newInstallment)

    val currentDsr = if (income > 0) debt / income * 100 else 0.0
    val proposedDsr =
        if (income > 0) (debt + installment) / income * 100 else 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            "DSR Calculator",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text("Debt Service Ratio Calculator")

        @Composable
        fun MoneyInput(
            label: String,
            value: String,
            onValueChange: (String) -> Unit
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    if (it.all { char ->
                            char.isDigit() || char == '.' || char == ','
                        }) {
                        onValueChange(it)
                    }
                },
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        MoneyInput(
            "Monthly Income ($)",
            monthlyIncome
        ) { monthlyIncome = it }

        MoneyInput(
            "Existing Monthly Debt ($)",
            existingDebt
        ) { existingDebt = it }

        MoneyInput(
            "New Loan Monthly Installment ($)",
            newInstallment
        ) { newInstallment = it }

        HorizontalDivider()

        Text(
            "Financial Results",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        ResultCard(
            "Current DSR",
            if (income > 0) formatDsr(currentDsr) else "--"
        )

        ResultCard(
            "DSR After New Loan",
            if (income > 0) formatDsr(proposedDsr) else "--"
        )

        ResultCard(
            "Total Monthly Debt",
            String.format(
                Locale.US,
                "$%,.2f",
                debt + installment
            )
        )

        ResultCard(
            "Remaining Monthly Income",
            String.format(
                Locale.US,
                "$%,.2f",
                income - debt - installment
            )
        )

        if (income <= 0) {
            Text(
                "សូមបញ្ចូល Monthly Income ឱ្យបានត្រឹមត្រូវ។",
                color = MaterialTheme.colorScheme.error
            )
        } else {
            Text(
                "លទ្ធផលនេះជាការគណនាបឋម។ " +
                    "DSR Limit ត្រូវកំណត់តាមគោលការណ៍របស់ស្ថាប័ននីមួយៗ។",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ResultCard(
    title: String,
    value: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatDsr(value: Double): String {
    return String.format(Locale.US, "%.2f%%", value)
}
