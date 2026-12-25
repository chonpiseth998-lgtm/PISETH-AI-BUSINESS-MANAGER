package com.piseth.businessmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Navy = Color(0xFF101827)
private val Gold = Color(0xFFD6AD55)
private val Bg = Color(0xFFF4F6FA)
private val Green = Color(0xFF16865B)
private val Red = Color(0xFFC44848)

data class Entry(val title: String, val amount: Double, val income: Boolean)
data class Debt(val name: String, val amount: Double)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BusinessApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessApp() {
    var page by remember { mutableStateOf("Home") }

    var entries by remember {
        mutableStateOf(listOf(
            Entry("លក់ទំនិញ", 85.0, true),
            Entry("ទិញស្តុក", 32.0, false),
            Entry("លក់រាយ", 46.0, true)
        ))
    }

    var debts by remember {
        mutableStateOf(listOf(
            Debt("អតិថិជន A", 50.0),
            Debt("អតិថិជន B", 25.0)
        ))
    }

    val income = entries.filter { it.income }.sumOf { it.amount }
    val expense = entries.filter { !it.income }.sumOf { it.amount }
    val money: (Double) -> String = {
        "$" + String.format(Locale.US, "%.2f", it)
    }

    MaterialTheme(
        colorScheme = lightColorScheme(primary = Navy, secondary = Gold)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("PISETH AI", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("BUSINESS MANAGER", color = Gold, fontSize = 11.sp)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Navy
                    )
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf("Home", "Records", "Debts", "Reports").forEach {
                        NavigationBarItem(
                            selected = page == it,
                            onClick = { page = it },
                            icon = {
                                Icon(
                                    when (it) {
                                        "Home" -> Icons.Default.Home
                                        "Records" -> Icons.Default.ReceiptLong
                                        "Debts" -> Icons.Default.People
                                        else -> Icons.Default.BarChart
                                    },
                                    contentDescription = it
                                )
                            },
                            label = {
                                Text(
                                    when (it) {
                                        "Home" -> "ទំព័រដើម"
                                        "Records" -> "កំណត់ត្រា"
                                        "Debts" -> "បំណុល"
                                        else -> "របាយការណ៍"
                                    }
                                )
                            }
                        )
                    }
                }
            },
            containerColor = Bg
        ) { padding ->

            when (page) {
                "Home" -> HomeScreen(
                    padding, income, expense, debts.sumOf { it.amount }, money
                )

                "Records" -> RecordsScreen(
                    padding, entries, money
                ) { title, amount, isIncome ->
                    entries = listOf(Entry(title, amount, isIncome)) + entries
                }

                "Debts" -> DebtsScreen(
                    padding, debts, money
                ) { name, amount ->
                    debts = debts + Debt(name, amount)
                }

                else -> ReportsScreen(
                    padding, income, expense, debts.sumOf { it.amount }, money
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    padding: PaddingValues,
    income: Double,
    expense: Double,
    debt: Double,
    money: (Double) -> String
) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("សួស្តី! 👋", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("ទិដ្ឋភាពទូទៅអាជីវកម្ម")

        Card(
            colors = CardDefaults.cardColors(containerColor = Navy),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("ប្រាក់ចំណេញ", color = Color.White)
                Text(
                    money(income - expense),
                    color = Gold,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        InfoCard("ចំណូលសរុប", money(income), Green)
        InfoCard("ចំណាយសរុប", money(expense), Red)
        InfoCard("បំណុលអតិថិជន", money(debt), Navy)

        Text("Demo data only", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun InfoCard(title: String, value: String, color: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title)
            Text(value, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RecordsScreen(
    padding: PaddingValues,
    entries: List<Entry>,
    money: (Double) -> String,
    onAdd: (String, Double, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(true) }

    LazyColumn(
        Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("ចំណូល និងចំណាយ", fontSize = 22.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                title, { title = it },
                label = { Text("ឈ្មោះប្រតិបត្តិការ") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                amount, { amount = it },
                label = { Text("ចំនួនទឹកប្រាក់ USD") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Row {
                FilterChip(isIncome, { isIncome = true }, label = { Text("ចំណូល") })
                Spacer(Modifier.width(8.dp))
                FilterChip(!isIncome, { isIncome = false }, label = { Text("ចំណាយ") })
            }

            Button(
                onClick = {
                    val value = amount.toDoubleOrNull()
                    if (title.isNotBlank() && value != null && value > 0) {
                        onAdd(title, value, isIncome)
                        title = ""
                        amount = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("រក្សាទុក")
            }

            Spacer(Modifier.height(15.dp))
            Text("ប្រវត្តិប្រតិបត្តិការ", fontWeight = FontWeight.Bold)
        }

        items(entries) {
            InfoCard(
                it.title,
                (if (it.income) "+" else "-") + money(it.amount),
                if (it.income) Green else Red
            )
        }
    }
}

@Composable
fun DebtsScreen(
    padding: PaddingValues,
    debts: List<Debt>,
    money: (Double) -> String,
    onAdd: (String, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("គ្រប់គ្រងបំណុល", fontSize = 22.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                name, { name = it },
                label = { Text("ឈ្មោះអតិថិជន") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                amount, { amount = it },
                label = { Text("ចំនួនបំណុល USD") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Button(
                onClick = {
                    val value = amount.toDoubleOrNull()
                    if (name.isNotBlank() && value != null && value > 0) {
                        onAdd(name, value)
                        name = ""
                        amount = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("បន្ថែមបំណុល")
            }
        }

        items(debts) {
            InfoCard(it.name, money(it.amount), Red)
        }
    }
}

@Composable
fun ReportsScreen(
    padding: PaddingValues,
    income: Double,
    expense: Double,
    debt: Double,
    money: (Double) -> String
) {
    Column(
        Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("របាយការណ៍", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        InfoCard("ចំណូល", money(income), Green)
        InfoCard("ចំណាយ", money(expense), Red)
        InfoCard("ប្រាក់ចំណេញ", money(income - expense), Navy)
        InfoCard("បំណុល", money(debt), Red)
    }
}
