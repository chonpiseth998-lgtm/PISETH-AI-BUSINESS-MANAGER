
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
import com.piseth.businessmanager.data.*
import kotlinx.coroutines.launch
import java.util.Locale

private val Navy = Color(0xFF101827)
private val Gold = Color(0xFFD6AD55)
private val Bg = Color(0xFFF4F6FA)
private val Green = Color(0xFF16865B)
private val Red = Color(0xFFC44848)

private data class RecordRow(
    val title: String,
    val amount: Double,
    val isIncome: Boolean,
    val createdAt: Long
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dao = BusinessDatabase
            .getDatabase(applicationContext)
            .businessDao()

        setContent {
            BusinessApp(dao)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessApp(dao: BusinessDao) {

    var page by remember { mutableStateOf("Home") }

    val scope = rememberCoroutineScope()

    val incomes by dao.getIncomes()
        .collectAsState(initial = emptyList())

    val expenses by dao.getExpenses()
        .collectAsState(initial = emptyList())

    val debts by dao.getDebts()
        .collectAsState(initial = emptyList())

    val income = incomes.sumOf { it.amount }
    val expense = expenses.sumOf { it.amount }

    val outstandingDebt = debts.sumOf {
        (it.amount - it.paidAmount).coerceAtLeast(0.0)
    }

    val records = remember(incomes, expenses) {
        (
            incomes.map {
                RecordRow(
                    it.title,
                    it.amount,
                    true,
                    it.createdAt
                )
            } +
            expenses.map {
                RecordRow(
                    it.title,
                    it.amount,
                    false,
                    it.createdAt
                )
            }
        ).sortedByDescending { it.createdAt }
    }

    val money: (Double) -> String = {
        "$" + String.format(Locale.US, "%.2f", it)
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Navy,
            secondary = Gold
        )
    ) {

        Scaffold(

            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "PISETH AI",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "BUSINESS MANAGER",
                                color = Gold,
                                fontSize = 11.sp
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Navy
                    )
                )
            },

            bottomBar = {
                NavigationBar {

                    listOf(
                        "Home",
                        "Records",
                        "Debts",
                        "Reports"
                    ).forEach { item ->

                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },

                            icon = {
                                Icon(
                                    imageVector = when (item) {
                                        "Home" -> Icons.Default.Home
                                        "Records" -> Icons.Default.ReceiptLong
                                        "Debts" -> Icons.Default.People
                                        else -> Icons.Default.BarChart
                                    },
                                    contentDescription = item
                                )
                            },

                            label = {
                                Text(
                                    when (item) {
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
                    padding = padding,
                    income = income,
                    expense = expense,
                    debt = outstandingDebt,
                    money = money,
                    customerCount = 0
                )

                "Records" -> RecordsScreen(
                    padding = padding,
                    records = records,
                    money = money,
                    onAdd = { title, amount, isIncome ->

                        scope.launch {

                            if (isIncome) {
                                dao.insertIncome(
                                    Income(
                                        title = title,
                                        amount = amount
                                    )
                                )
                            } else {
                                dao.insertExpense(
                                    Expense(
                                        title = title,
                                        amount = amount
                                    )
                                )
                            }
                        }
                    }
                )

                "Debts" -> DebtsScreen(
                    padding = padding,
                    debts = debts,
                    money = money,

                    onAdd = { name, amount ->

                        scope.launch {
                            dao.insertDebt(
                                Debt(
                                    customerName = name,
                                    amount = amount
                                )
                            )
                        }
                    },

                    onPayment = { debtId, amount ->

                        scope.launch {
                            dao.recordPayment(
                                Payment(
                                    debtId = debtId,
                                    amount = amount,
                                    note = "Customer payment"
                                )
                            )
                        }
                    }
                )

                else -> ReportsScreen(
                    padding = padding,
                    income = income,
                    expense = expense,
                    debt = outstandingDebt,
                    money = money
                )
            }
        }
    }
}

// =================================
// HOME SCREEN
// =================================

@Composable
fun HomeScreen(
    padding: PaddingValues,
    income: Double,
    expense: Double,
    debt: Double,
    money: (Double) -> String,
    customerCount: Int
) {

    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            "សួស្តី! 👋",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text("ទិដ្ឋភាពទូទៅអាជីវកម្ម")

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Navy
            ),
            shape = RoundedCornerShape(18.dp)
        ) {

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {

                Text(
                    "ប្រាក់ចំណេញ",
                    color = Color.White
                )

                Text(
                    money(income - expense),
                    color = Gold,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        InfoCard(
            "ចំណូលសរុប",
            money(income),
            Green
        )

        InfoCard(
            "ចំណាយសរុប",
            money(expense),
            Red
        )

        InfoCard(
            "បំណុលនៅសល់",
            money(debt),
            Navy
        )
    }
}

// =================================
// INFO CARD
// =================================

@Composable
fun InfoCard(
    title: String,
    value: String,
    color: Color
) {

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Row(
            Modifier
                .fillMaxWidth()
                .padding(18.dp),

            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(title)

            Text(
                value,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// =================================
// RECORDS SCREEN
// =================================

@Composable
fun RecordsScreen(
    padding: PaddingValues,
    records: List<RecordRow>,
    money: (Double) -> String,
    onAdd: (String, Double, Boolean) -> Unit
) {

    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(true) }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        item {

            Text(
                "ចំណូល និងចំណាយ",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text("ឈ្មោះប្រតិបត្តិការ")
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = {
                    Text("ចំនួនទឹកប្រាក់ USD")
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row {

                FilterChip(
                    selected = isIncome,
                    onClick = { isIncome = true },
                    label = { Text("ចំណូល") }
                )

                Spacer(Modifier.width(8.dp))

                FilterChip(
                    selected = !isIncome,
                    onClick = { isIncome = false },
                    label = { Text("ចំណាយ") }
                )
            }

            Button(
                onClick = {

                    val value = amount.toDoubleOrNull()

                    if (
                        title.isNotBlank() &&
                        value != null &&
                        value > 0
                    ) {

                        onAdd(title.trim(), value, isIncome)

                        title = ""
                        amount = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {

                Text("រក្សាទុក")
            }

            Spacer(Modifier.height(15.dp))

            Text(
                "ប្រវត្តិប្រតិបត្តិការ",
                fontWeight = FontWeight.Bold
            )
        }

        items(records) { record ->

            InfoCard(
                record.title,
                (if (record.isIncome) "+" else "-") +
                    money(record.amount),
                if (record.isIncome) Green else Red
            )
        }
    }
}

// =================================
// DEBTS SCREEN
// =================================

@Composable
fun DebtsScreen(
    padding: PaddingValues,
    debts: List<Debt>,
    money: (Double) -> String,
    onAdd: (String, Double) -> Unit,
    onPayment: (Long, Double) -> Unit
) {

    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        item {

            Text(
                "គ្រប់គ្រងបំណុល",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = {
                    Text("ឈ្មោះអតិថិជន")
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = {
                    Text("ចំនួនបំណុល USD")
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {

                    val value = amount.toDoubleOrNull()

                    if (
                        name.isNotBlank() &&
                        value != null &&
                        value > 0
                    ) {

                        onAdd(name.trim(), value)

                        name = ""
                        amount = ""
                    }
                },

                modifier = Modifier.fillMaxWidth()
            ) {

                Text("បន្ថែមបំណុល")
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "បញ្ជីបំណុលអតិថិជន",
                fontWeight = FontWeight.Bold
            )
        }

        items(debts, key = { it.id }) { debt ->

            DebtItem(
                debt = debt,
                money = money,
                onPayment = onPayment
            )
        }
    }
}

// =================================
// DEBT ITEM AND PAYMENT
// =================================

@Composable
fun DebtItem(
    debt: Debt,
    money: (Double) -> String,
    onPayment: (Long, Double) -> Unit
) {

    var paymentAmount by remember {
        mutableStateOf("")
    }

    val remaining = (
        debt.amount - debt.paidAmount
    ).coerceAtLeast(0.0)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                debt.customerName,
                fontWeight = FontWeight.Bold
            )

            InfoCard(
                "បំណុលដើម",
                money(debt.amount),
                Navy
            )

            InfoCard(
                "បានបង់",
                money(debt.paidAmount),
                Green
            )

            InfoCard(
                "នៅសល់",
                money(remaining),
                Red
            )

            if (remaining > 0.0) {

                OutlinedTextField(
                    value = paymentAmount,
                    onValueChange = {
                        paymentAmount = it
                    },
                    label = {
                        Text("ចំនួនប្រាក់ដែលអតិថិជនបង់")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {

                        val value = paymentAmount.toDoubleOrNull()

                        if (
                            value != null &&
                            value > 0 &&
                            value <= remaining
                        ) {

                            onPayment(debt.id, value)

                            paymentAmount = ""
                        }
                    },

                    modifier = Modifier.fillMaxWidth()
                ) {

                    Icon(
                        Icons.Default.Payments,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(6.dp))

                    Text("កត់ត្រាការបង់ប្រាក់")
                }

            } else {

                Text(
                    "បានទូទាត់រួចរាល់",
                    color = Green,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// =================================
// REPORTS SCREEN
// =================================

@Composable
fun ReportsScreen(
    padding: PaddingValues,
    income: Double,
    expense: Double,
    debt: Double,
    money: (Double) -> String
) {

    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            "របាយការណ៍",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        InfoCard(
            "ចំណូល",
            money(income),
            Green
        )

        InfoCard(
            "ចំណាយ",
            money(expense),
            Red
        )

        InfoCard(
            "ប្រាក់ចំណេញ",
            money(income - expense),
            Navy
        )

        InfoCard(
            "បំណុលនៅសល់",
            money(debt),
            Red
        )
    }
}
