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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piseth.businessmanager.data.*
import com.piseth.businessmanager.subscription.LicenseApi
import com.piseth.businessmanager.subscription.LicenseScreen
import com.piseth.businessmanager.subscription.SubscriptionManager
import com.piseth.businessmanager.subscription.FeatureGateScreen
import com.piseth.businessmanager.subscription.PlanFeature
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF101827)
private val Gold = Color(0xFFD6AD55)
private val Bg = Color(0xFFF4F6FA)
private val Green = Color(0xFF16865B)
private val Red = Color(0xFFC44848)

data class RecordRow(
    val title: String,
    val amount: Double,
    val isIncome: Boolean,
    val createdAt: Long
)

data class BusinessMenuItem(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val page: String
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dao = BusinessDatabase
            .getDatabase(applicationContext)
            .businessDao()

        // V6.0: Initialize saved subscription
        SubscriptionManager.initialize(applicationContext)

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
    val context = LocalContext.current

    // V6.0: Auto subscription verification state
    var subscriptionCheckMessage by remember {
        mutableStateOf<String?>(null)
    }

    // V6.0: Automatically verify saved license on app startup
    LaunchedEffect(Unit) {

        val savedKey = SubscriptionManager.getSavedLicenseKey()

        if (!savedKey.isNullOrBlank()) {

            try {
                val response = LicenseApi.checkLicenseStatus(savedKey)

                if (response.success) {
                    SubscriptionManager.updateFromApi(
                        context = context,
                        licenseKey = savedKey,
                        response = response
                    )
                } else {
                    subscriptionCheckMessage =
                        "មិនអាចផ្ទៀងផ្ទាត់ License ជាមួយ Server បានទេ។"
                }

            } catch (e: Exception) {
                subscriptionCheckMessage =
                    "មិនអាចភ្ជាប់ទៅ Server បានទេ។"
            }
        }
    }

    var receiptData by remember {
        mutableStateOf<PaymentReceiptData?>(null)
    }

    var receiptError by remember {
        mutableStateOf<String?>(null)
    }

    val incomes by dao.getIncomes()
        .collectAsState(initial = emptyList())

    val expenses by dao.getExpenses()
        .collectAsState(initial = emptyList())

    val debts by dao.getDebts()
        .collectAsState(initial = emptyList())

    val customers by dao.getCustomers()
        .collectAsState(initial = emptyList())

    val income = incomes.sumOf { it.amount }
    val expense = expenses.sumOf { it.amount }

    // V5.2: AI CHAT WITH REAL BUSINESS DATA
    val businessContext = remember(incomes, expenses) {
        buildString {
            appendLine("Currency: USD")

            appendLine(
                "Total income: ${
                    String.format(Locale.US, "%.2f", income)
                }"
            )

            appendLine(
                "Total expenses: ${
                    String.format(Locale.US, "%.2f", expense)
                }"
            )

            appendLine(
                "Net profit/loss: ${
                    String.format(Locale.US, "%.2f", income - expense)
                }"
            )

            appendLine("Income records:")

            incomes.sortedByDescending { it.createdAt }
                .take(20)
                .forEach {
                    appendLine(
                        "${it.title}: ${
                            String.format(Locale.US, "%.2f", it.amount)
                        }"
                    )
                }

            appendLine("Expense records:")

            expenses.sortedByDescending { it.createdAt }
                .take(20)
                .forEach {
                    appendLine(
                        "${it.title}: ${
                            String.format(Locale.US, "%.2f", it.amount)
                        }"
                    )
                }

        }.take(4500)
    }

    val outstandingDebt = debts.sumOf {
        (it.amount - it.paidAmount).coerceAtLeast(0.0)
    }

    val records = remember(incomes, expenses) {
        (
            incomes.map {
                RecordRow(it.title, it.amount, true, it.createdAt)
            } +
            expenses.map {
                RecordRow(it.title, it.amount, false, it.createdAt)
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

            // V5.4: ONLY HOME AND MENU
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFFF1EAF8)
                ) {

                    NavigationBarItem(
                        selected = page == "Home",
                        onClick = { page = "Home" },
                        icon = {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = "Home"
                            )
                        },
                        label = {
                            Text("ដើម")
                        }
                    )

                    NavigationBarItem(
                        selected = page != "Home",
                        onClick = { page = "Menu" },
                        icon = {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "Menu"
                            )
                        },
                        label = {
                            Text("Menu")
                        }
                    )
                }
            },

            containerColor = Bg

        ) { padding ->

            when (page) {

                "Home" -> HomeScreen(
                    padding,
                    income,
                    expense,
                    outstandingDebt,
                    money
                )

                // V5.4 UNIFIED MENU
                "Menu" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        BusinessMenuScreen(
                            onNavigate = { selectedPage ->
                                page = selectedPage
                            }
                        )
                    }
                }

                "Records" -> RecordsScreen(
                    padding,
                    records,
                    money
                ) { title, amount, isIncome ->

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

                "Debts" -> DebtsScreen(
                    padding = padding,
                    debts = debts,
                    customers = customers,
                    money = money,

                    onAdd = { customer, amount, dueDate ->
                        scope.launch {
                            dao.insertDebt(
                                Debt(
                                    customerName = customer.name,
                                    customerId = customer.id,
                                    amount = amount,
                                    dueDate = dueDate
                                )
                            )
                        }
                    },

                    onPayment = { debtId, amount ->
                        scope.launch {
                            try {
                                val debtBefore = dao.getDebtById(debtId)
                                    ?: throw Exception("រកមិនឃើញបំណុល")

                                val customer = customers.firstOrNull {
                                    it.id == debtBefore.customerId
                                }

                                val paidAt = System.currentTimeMillis()

                                val payment = Payment(
                                    debtId = debtId,
                                    amount = amount,
                                    note = "Customer payment",
                                    paidAt = paidAt
                                )

                                val paymentId =
                                    dao.recordPayment(payment)

                                val remaining = (
                                    debtBefore.amount -
                                        debtBefore.paidAmount -
                                        amount
                                    ).coerceAtLeast(0.0)

                                receiptData = PaymentReceiptData(
                                    paymentId = paymentId,
                                    customerName = customer?.name
                                        ?: debtBefore.customerName,
                                    phone = customer?.phone ?: "",
                                    originalAmount = debtBefore.amount,
                                    previousPaid = debtBefore.paidAmount,
                                    paymentAmount = amount,
                                    remainingAmount = remaining,
                                    paymentDate = paidAt,
                                    note = payment.note
                                )

                            } catch (e: Exception) {
                                receiptError = e.message
                                    ?: "Payment failed"
                            }
                        }
                    },

                    onEdit = { debt, newAmount, newDueDate ->
                        scope.launch {
                            dao.updateDebt(
                                debt.copy(
                                    amount = newAmount,
                                    dueDate = newDueDate
                                )
                            )
                        }
                    },

                    onDelete = { debt ->
                        val paymentCount =
                            dao.getPaymentCountByDebt(debt.id)

                        if (paymentCount == 0) {
                            dao.deleteDebt(debt)
                            true
                        } else {
                            false
                        }
                    }
                )

                "Customers" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        CustomerScreen(dao)
                    }
                }

                "Reports" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        BusinessReportsScreen(
                            incomes = incomes,
                            expenses = expenses
                        )
                    }
                }

                "AI Advisor" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        AIAdvisorScreen(
                            incomes = incomes,
                            expenses = expenses
                        )
                    }
                }

                // V6.0: AI CHAT WITH SUBSCRIPTION FEATURE LOCK
                "AI Chat"AIChatScreen(
    businessContext = businessContext,
    onBack = { page = "Menu" },
    onUpgrade = { page = "License" }
) -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        FeatureGateScreen(
                            feature = PlanFeature.AI_CHAT,
                            onUpgrade = {
                                page = "License"
                            }
                        ) {
                            AIChatScreen(
                                businessContext = businessContext,
                                onBack = {
                                    page = "Menu"
                                }
                            )
                        }
                    }
                }

                "Financial" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        DSRCalculatorScreen()
                    }
                }

                // V5.3 AI BUSINESS INTELLIGENCE
                "AI Intelligence" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        FinancialIntelligenceScreen(
                            incomes = incomes,
                            expenses = expenses
                        )
                    }
                }

                "Backup" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        BackupScreen()
                    }
                }

                // V6.0 LICENSE & SUBSCRIPTION
                "License" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        LicenseScreen(
                            onBack = {
                                page = "Menu"
                            }
                        )
                    }
                }

                else -> HomeScreen(
                    padding,
                    income,
                    expense,
                    outstandingDebt,
                    money
                )
            }
        }

        // PAYMENT RECEIPT
        receiptData?.let { receipt ->

            AlertDialog(
                onDismissRequest = {
                    receiptData = null
                },

                title = {
                    Text(
                        "បង្កាន់ដៃទទួលប្រាក់\nPayment Receipt",
                        fontWeight = FontWeight.Bold
                    )
                },

                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Text(
                            "លេខបង្កាន់ដៃ / Receipt No.",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "RCT-" + receipt.paymentId
                                .toString().padStart(6, '0'),
                            color = Green,
                            fontWeight = FontWeight.Bold
                        )

                        HorizontalDivider()

                        Text("អតិថិជន / Customer: ${receipt.customerName}")

                        Text(
                            "ទូរស័ព្ទ / Phone: " +
                                receipt.phone.ifBlank { "-" }
                        )

                        Text(
                            "បំណុលដើម / Original Debt: " +
                                money(receipt.originalAmount)
                        )

                        Text(
                            "បានបង់មុន / Previously Paid: " +
                                money(receipt.previousPaid)
                        )

                        Text(
                            "បានបង់លើកនេះ / This Payment: " +
                                money(receipt.paymentAmount),
                            color = Green,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "ប្រាក់នៅសល់ / Remaining: " +
                                money(receipt.remainingAmount),
                            color = Red,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "កាលបរិច្ឆេទ / Date: " +
                                SimpleDateFormat(
                                    "dd/MM/yyyy HH:mm",
                                    Locale.getDefault()
                                ).format(Date(receipt.paymentDate))
                        )
                    }
                },

                confirmButton = {
                    Button(
                        onClick = {
                            try {
                                val file = ReceiptPdf.createPdf(
                                    context,
                                    receipt
                                )

                                ReceiptPdf.sharePdf(context, file)

                            } catch (e: Exception) {
                                receiptError =
                                    e.message ?: "PDF creation failed"
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(6.dp))

                        Text("ចែករំលែក PDF")
                    }
                },

                dismissButton = {
                    TextButton(
                        onClick = { receiptData = null }
                    ) {
                        Text("បិទ / Close")
                    }
                }
            )
        }

        receiptError?.let { error ->

            AlertDialog(
                onDismissRequest = {
                    receiptError = null
                },

                title = {
                    Text("មានបញ្ហា / Error")
                },

                text = {
                    Text(error)
                },

                confirmButton = {
                    TextButton(
                        onClick = { receiptError = null }
                    ) {
                        Text("យល់ព្រម / OK")
                    }
                }
            )
        }
    }
}

// =================================
// V5.4 BUSINESS MENU SCREEN
// =================================

@Composable
fun BusinessMenuScreen(
    onNavigate: (String) -> Unit
) {

    val menuItems = listOf(

        BusinessMenuItem(
            "Records",
            "ចំណូល និងចំណាយ",
            Icons.Default.ReceiptLong,
            "Records"
        ),

        BusinessMenuItem(
            "Debts",
            "គ្រប់គ្រងបំណុល",
            Icons.Default.AccountBalanceWallet,
            "Debts"
        ),

        BusinessMenuItem(
            "Customers",
            "គ្រប់គ្រងអតិថិជន",
            Icons.Default.People,
            "Customers"
        ),

        BusinessMenuItem(
            "Reports",
            "របាយការណ៍អាជីវកម្ម",
            Icons.Default.BarChart,
            "Reports"
        ),

        BusinessMenuItem(
            "AI Advisor",
            "ដំបូន្មានអាជីវកម្ម",
            Icons.Default.AutoAwesome,
            "AI Advisor"
        ),

        BusinessMenuItem(
            "AI Chat",
            "ជជែកជាមួយ AI",
            Icons.Default.Chat,
            "AI Chat"
        ),

        BusinessMenuItem(
            "Financial",
            "គណនាហិរញ្ញវត្ថុ និង DSR",
            Icons.Default.Calculate,
            "Financial"
        ),

        BusinessMenuItem(
            "AI Insight",
            "វិភាគ និងព្យាករណ៍ហិរញ្ញវត្ថុ",
            Icons.Default.TrendingUp,
            "AI Intelligence"
        ),

        BusinessMenuItem(
            "Backup",
            "រក្សាទុក និងស្ដារទិន្នន័យ",
            Icons.Default.Backup,
            "Backup"
        ),

        BusinessMenuItem(
            "License & Subscription",
            "Activate និងគ្រប់គ្រងសមាជិកភាព",
            Icons.Default.CardMembership,
            "License"
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),

        contentPadding = PaddingValues(
            top = 20.dp,
            bottom = 24.dp
        ),

        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        item {

            Text(
                "មុខងារទាំងអស់",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )

            Text(
                "ALL BUSINESS FEATURES",
                fontSize = 12.sp,
                color = Color.Gray,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(8.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Navy
                ),

                shape = RoundedCornerShape(18.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),

                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.Apps,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(38.dp)
                    )

                    Spacer(Modifier.width(14.dp))

                    Column {

                        Text(
                            "PISETH AI BUSINESS",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            "All-in-One Management System",
                            color = Gold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        items(menuItems) { item ->

            BusinessMenuCard(
                item = item,
                onClick = {
                    onNavigate(item.page)
                }
            )
        }
    }
}

// =================================
// MENU CARD
// =================================

@Composable
fun BusinessMenuCard(
    item: BusinessMenuItem,
    onClick: () -> Unit
) {

    Card(
        onClick = onClick,

        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp),

        shape = RoundedCornerShape(16.dp),

        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),

            horizontalAlignment = Alignment.CenterHorizontally,

            verticalArrangement = Arrangement.Center
        ) {

            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    item.icon,
                    contentDescription = item.title,
                    tint = Gold,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                item.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Navy,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                item.subtitle,
                fontSize = 10.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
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
    money: (Double) -> String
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
        InfoCard("បំណុលនៅសល់", money(debt), Navy)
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
                label = { Text("ឈ្មោះប្រតិបត្តិការ") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("ចំនួនទឹកប្រាក់ USD") },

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    padding: PaddingValues,
    debts: List<Debt>,
    customers: List<Customer>,
    money: (Double) -> String,
    onAdd: (Customer, Double, Long) -> Unit,
    onPayment: (Long, Double) -> Unit,
    onEdit: (Debt, Double, Long) -> Unit,
    onDelete: suspend (Debt) -> Boolean
) {

    var selectedCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var showCustomerPicker by remember {
        mutableStateOf(false)
    }

    var amount by remember { mutableStateOf("") }

    var showDatePicker by remember {
        mutableStateOf(false)
    }

    var selectedDueDate by remember {
        mutableStateOf<Long?>(null)
    }

    val datePickerState = rememberDatePickerState()

    val dateFormat = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    }

    val overdueDebts = debts.filter {
        it.dueDate > 0L &&
            it.dueDate < System.currentTimeMillis() &&
            it.paidAmount < it.amount
    }

    var editingDebt by remember {
        mutableStateOf<Debt?>(null)
    }

    var editAmount by remember { mutableStateOf("") }

    var editDueDate by remember {
        mutableStateOf<Long?>(null)
    }

    var showEditDatePicker by remember {
        mutableStateOf(false)
    }

    var showDeleteConfirm by remember {
        mutableStateOf<Debt?>(null)
    }

    var deleteMessage by remember {
        mutableStateOf<String?>(null)
    }

    var isDeleting by remember {
        mutableStateOf(false)
    }

    val editScope = rememberCoroutineScope()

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

            if (overdueDebts.isNotEmpty()) {

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFE5E5)
                    )
                ) {

                    Column(Modifier.padding(14.dp)) {

                        Text(
                            "⚠️ បំណុលហួសថ្ងៃសង",
                            color = Red,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "មាន ${overdueDebts.size} កម្ចីកំពុងហួសថ្ងៃសង",
                            color = Red
                        )

                        Text(
                            "ទឹកប្រាក់នៅសល់៖ " +
                                money(
                                    overdueDebts.sumOf {
                                        (it.amount - it.paidAmount)
                                            .coerceAtLeast(0.0)
                                    }
                                ),

                            color = Red,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "ជ្រើសរើសអតិថិជន",
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = { showCustomerPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {

                Icon(
                    Icons.Default.Person,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    selectedCustomer?.name
                        ?: "ជ្រើសរើសអតិថិជន"
                )

                Spacer(Modifier.weight(1f))

                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = null
                )
            }

            selectedCustomer?.let { customer ->

                Text(
                    "លេខទូរស័ព្ទ: ${customer.phone.ifBlank { "មិនមាន" }}",
                    color = Green,
                    fontSize = 12.sp
                )
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("ចំនួនបំណុល USD") },

                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),

                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {

                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    selectedDueDate?.let {
                        "ថ្ងៃសង៖ ${dateFormat.format(Date(it))}"
                    } ?: "ជ្រើសរើសថ្ងៃសងប្រាក់"
                )
            }

            Button(
                onClick = {

                    val value = amount.toDoubleOrNull()
                    val customer = selectedCustomer
                    val dueDate = selectedDueDate

                    if (
                        customer != null &&
                        value != null &&
                        value > 0 &&
                        dueDate != null
                    ) {

                        onAdd(customer, value, dueDate)

                        selectedCustomer = null
                        amount = ""
                        selectedDueDate = null
                    }
                },

                enabled = selectedCustomer != null &&
                    (amount.toDoubleOrNull() ?: 0.0) > 0.0 &&
                    selectedDueDate != null,

                modifier = Modifier.fillMaxWidth()
            ) {
                Text("បន្ថែមបំណុល")
            }

            if (customers.isEmpty()) {

                Text(
                    "សូមបន្ថែមអតិថិជនក្នុងផ្ទាំង Customers ជាមុនសិន។",
                    color = Red,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(15.dp))

            Text(
                "បញ្ជីបំណុលអតិថិជន",
                fontWeight = FontWeight.Bold
            )
        }

        items(debts, key = { "debt_${it.id}" }) { debt ->

            DebtItem(
                debt = debt,
                money = money,
                onPayment = onPayment,

                onEditClick = {
                    editingDebt = debt
                    editAmount = debt.amount.toString()
                    editDueDate = debt.dueDate.takeIf { it > 0L }
                },

                onDeleteClick = {
                    showDeleteConfirm = debt
                }
            )
        }
    }

    if (showDatePicker) {

        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },

            confirmButton = {
                TextButton(
                    onClick = {

                        selectedDueDate =
                            datePickerState.selectedDateMillis?.let {
                                it + 86_400_000L - 1L
                            }

                        showDatePicker = false
                    }
                ) {
                    Text("យល់ព្រម")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false }
                ) {
                    Text("បិទ")
                }
            }

        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCustomerPicker) {

        AlertDialog(
            onDismissRequest = {
                showCustomerPicker = false
            },

            title = {
                Text("ជ្រើសរើសអតិថិជន")
            },

            text = {

                if (customers.isEmpty()) {

                    Text("មិនទាន់មានអតិថិជនទេ។")

                } else {

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 350.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {

                        items(
                            customers,
                            key = { "customer_${it.id}" }
                        ) { customer ->

                            Card(
                                onClick = {
                                    selectedCustomer = customer
                                    showCustomerPicker = false
                                },

                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                )
                            ) {

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),

                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Navy
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Column {

                                        Text(
                                            customer.name,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Text(
                                            customer.phone.ifBlank {
                                                "គ្មានលេខទូរស័ព្ទ"
                                            },

                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },

            confirmButton = {
                TextButton(
                    onClick = { showCustomerPicker = false }
                ) {
                    Text("បិទ")
                }
            }
        )
    }

    editingDebt?.let { debt ->

        AlertDialog(
            onDismissRequest = {
                editingDebt = null
            },

            title = {
                Text("កែប្រែព័ត៌មានកម្ចី")
            },

            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Text(
                        "អតិថិជន៖ ${debt.customerName}",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "បានបង់រួច៖ ${money(debt.paidAmount)}",
                        color = Green
                    )

                    OutlinedTextField(
                        value = editAmount,
                        onValueChange = { editAmount = it },
                        label = { Text("ចំនួនកម្ចីថ្មី USD") },

                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),

                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            showEditDatePicker = true
                        },

                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            editDueDate?.let {
                                "ថ្ងៃសង៖ ${dateFormat.format(Date(it))}"
                            } ?: "ជ្រើសរើសថ្ងៃសង"
                        )
                    }

                    if (
                        (editAmount.toDoubleOrNull() ?: 0.0) <
                        debt.paidAmount
                    ) {

                        Text(
                            "ចំនួនកម្ចីថ្មីមិនអាចតិចជាងប្រាក់ដែលបានបង់រួចទេ។",
                            color = Red,
                            fontSize = 12.sp
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        val newAmount = editAmount.toDoubleOrNull()
                        val newDueDate = editDueDate

                        if (
                            newAmount != null &&
                            newAmount > 0.0 &&
                            newAmount >= debt.paidAmount &&
                            newDueDate != null
                        ) {

                            onEdit(
                                debt,
                                newAmount,
                                newDueDate
                            )

                            editingDebt = null
                        }
                    },

                    enabled = (editAmount.toDoubleOrNull() ?: 0.0) >=
                        debt.paidAmount &&
                        (editAmount.toDoubleOrNull() ?: 0.0) > 0.0 &&
                        editDueDate != null
                ) {
                    Text("រក្សាទុក")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = { editingDebt = null }
                ) {
                    Text("បោះបង់")
                }
            }
        )
    }

    if (showEditDatePicker && editingDebt != null) {

        key(editingDebt?.id) {

            val editDatePickerState = rememberDatePickerState(
                initialSelectedDateMillis = editDueDate?.let {

                    val calendar = java.util.Calendar.getInstance()

                    calendar.timeInMillis = it

                    calendar.set(
                        java.util.Calendar.HOUR_OF_DAY,
                        0
                    )

                    calendar.set(
                        java.util.Calendar.MINUTE,
                        0
                    )

                    calendar.set(
                        java.util.Calendar.SECOND,
                        0
                    )

                    calendar.set(
                        java.util.Calendar.MILLISECOND,
                        0
                    )

                    calendar.timeInMillis
                }
            )

            DatePickerDialog(
                onDismissRequest = {
                    showEditDatePicker = false
                },

                confirmButton = {
                    TextButton(
                        onClick = {

                            editDueDate =
                                editDatePickerState.selectedDateMillis?.let {
                                    it + 86_400_000L - 1L
                                }

                            showEditDatePicker = false
                        }
                    ) {
                        Text("យល់ព្រម")
                    }
                },

                dismissButton = {
                    TextButton(
                        onClick = {
                            showEditDatePicker = false
                        }
                    ) {
                        Text("បិទ")
                    }
                }

            ) {
                DatePicker(state = editDatePickerState)
            }
        }
    }

    showDeleteConfirm?.let { debt ->

        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    showDeleteConfirm = null
                }
            },

            icon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = Red
                )
            },

            title = {
                Text("បញ្ជាក់ការលុបកម្ចី")
            },

            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    Text(
                        "តើអ្នកពិតជាចង់លុបកម្ចីរបស់ ${debt.customerName} មែនទេ?"
                    )

                    Text(
                        "ចំនួនកម្ចី៖ ${money(debt.amount)}",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "សកម្មភាពនេះមិនអាចត្រឡប់វិញបានទេ។",
                        color = Red,
                        fontSize = 12.sp
                    )
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !isDeleting,

                    onClick = {

                        editScope.launch {

                            isDeleting = true

                            try {

                                val deleted = onDelete(debt)

                                deleteMessage = if (deleted) {
                                    "បានលុបកម្ចីដោយជោគជ័យ។"
                                } else {
                                    "មិនអាចលុបបានទេ ព្រោះកម្ចីនេះមានប្រវត្តិបង់ប្រាក់។"
                                }

                                showDeleteConfirm = null

                            } catch (e: Exception) {

                                deleteMessage =
                                    "មានបញ្ហាក្នុងការលុបកម្ចី។ សូមព្យាយាមម្ដងទៀត។"

                                showDeleteConfirm = null

                            } finally {
                                isDeleting = false
                            }
                        }
                    }
                ) {

                    Text(
                        if (isDeleting) "កំពុងលុប..." else "លុប",
                        color = Red
                    )
                }
            },

            dismissButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        showDeleteConfirm = null
                    }
                ) {
                    Text("បោះបង់")
                }
            }
        )
    }

    deleteMessage?.let { message ->

        AlertDialog(
            onDismissRequest = {
                deleteMessage = null
            },

            title = {
                Text("លទ្ធផល")
            },

            text = {
                Text(message)
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        deleteMessage = null
                    }
                ) {
                    Text("យល់ព្រម")
                }
            }
        )
    }
}

// =================================
// DEBT ITEM
// =================================

@Composable
fun DebtItem(
    debt: Debt,
    money: (Double) -> String,
    onPayment: (Long, Double) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {

    var paymentAmount by remember {
        mutableStateOf("")
    }

    val remaining = (
        debt.amount - debt.paidAmount
    ).coerceAtLeast(0.0)

    val isOverdue =
        debt.dueDate > 0L &&
            debt.dueDate < System.currentTimeMillis() &&
            remaining > 0.0

    val dateFormat = remember {
        SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        )
    }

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    debt.customerName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onEditClick) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit Loan",
                        tint = Navy
                    )
                }

                IconButton(onClick = onDeleteClick) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete Loan",
                        tint = Red
                    )
                }
            }

            if (debt.customerId != null) {

                Text(
                    "បានភ្ជាប់ជាមួយ Customer ID: ${debt.customerId}",
                    color = Green,
                    fontSize = 11.sp
                )

            } else {

                Text(
                    "បំណុលចាស់ - មិនទាន់ភ្ជាប់អតិថិជន",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }

            if (debt.dueDate > 0L) {

                Text(
                    "ថ្ងៃកំណត់សង៖ ${dateFormat.format(Date(debt.dueDate))}",
                    color = if (isOverdue) Red else Navy,
                    fontWeight = FontWeight.Bold
                )

                if (isOverdue) {

                    Text(
                        "⚠️ ហួសថ្ងៃសង",
                        color = Red,
                        fontWeight = FontWeight.Bold
                    )

                } else if (remaining <= 0.0) {

                    Text(
                        "បានទូទាត់រួច",
                        color = Green,
                        fontWeight = FontWeight.Bold
                    )

                } else {

                    Text(
                        "កំពុងរង់ចាំការសង",
                        color = Green
                    )
                }

            } else {

                Text(
                    "មិនទាន់កំណត់ថ្ងៃសង",
                    color = Color.Gray
                )
            }

            InfoCard("បំណុលដើម", money(debt.amount), Navy)
            InfoCard("បានបង់", money(debt.paidAmount), Green)
            InfoCard("នៅសល់", money(remaining), Red)

            if (remaining > 0.0) {

                OutlinedTextField(
                    value = paymentAmount,
                    onValueChange = { paymentAmount = it },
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
// OLD REPORTS SCREEN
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

        InfoCard("ចំណូល", money(income), Green)
        InfoCard("ចំណាយ", money(expense), Red)
        InfoCard("ប្រាក់ចំណេញ", money(income - expense), Navy)
        InfoCard("បំណុលនៅសល់", money(debt), Red)
    }
}
