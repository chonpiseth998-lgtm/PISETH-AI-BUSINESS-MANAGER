
package com.piseth.businessmanager

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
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
import com.piseth.businessmanager.subscription.FeatureAccessManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CustomerNavy = Color(0xFF101827)
private val CustomerGold = Color(0xFFD6AD55)
private val CustomerGreen = Color(0xFF16865B)
private val CustomerRed = Color(0xFFC44848)

@Composable
fun CustomerScreen(dao: BusinessDao) {

    val scope = rememberCoroutineScope()

    val customers by dao.getCustomers()
        .collectAsState(initial = emptyList())

    val debts by dao.getDebts()
        .collectAsState(initial = emptyList())

    val payments by dao.getPayments()
        .collectAsState(initial = emptyList())

    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var editingCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var selectedCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var deletingCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var showForm by remember { mutableStateOf(false) }
    var deleteWarning by remember { mutableStateOf(false) }
    var showUpgradeDialog by remember { mutableStateOf(false) }

    var planRefresh by remember { mutableIntStateOf(0) }

    val money: (Double) -> String = {
        "$" + String.format(Locale.US, "%.2f", it)
    }

    val customerLimit = remember(planRefresh) {
        FeatureAccessManager.getCurrentPlan().maxCustomers
    }

    val canAddCustomer = remember(customers.size, planRefresh) {
        FeatureAccessManager.canAddCustomer(customers.size)
    }

    val filteredCustomers = customers.filter {
        it.name.contains(search, ignoreCase = true) ||
            it.phone.contains(search, ignoreCase = true)
    }

    fun clearForm() {
        name = ""
        phone = ""
        address = ""
        notes = ""
        editingCustomer = null
        showForm = false
    }

    // CUSTOMER PROFILE

    val profileCustomer = customers.firstOrNull {
        it.id == selectedCustomer?.id
    }

    if (selectedCustomer != null && profileCustomer != null) {

        CustomerProfileScreen(
            customer = profileCustomer,
            debts = debts.filter {
                it.customerId == profileCustomer.id
            },
            payments = payments,
            money = money,
            onBack = {
                selectedCustomer = null
            },
            onEdit = {
                editingCustomer = profileCustomer
                name = profileCustomer.name
                phone = profileCustomer.phone
                address = profileCustomer.address
                notes = profileCustomer.notes
                showForm = true
            }
        )

    } else {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                "គ្រប់គ្រងអតិថិជន",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = CustomerNavy
            )

            Text(
                "អតិថិជនសរុប៖ ${customers.size}",
                color = Color.Gray
            )

            Text(
                text = if (customerLimit < 0) {
                    "Customer Limit: ${customers.size} / Unlimited"
                } else {
                    "Customer Limit: ${customers.size} / $customerLimit"
                },
                color = CustomerNavy,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = {
                    Text("ស្វែងរកឈ្មោះ ឬលេខទូរស័ព្ទ")
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    clearForm()

                    if (FeatureAccessManager.canAddCustomer(customers.size)) {
                        showForm = true
                    } else {
                        showUpgradeDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CustomerNavy
                )
            ) {
                Text(
                    "+ បន្ថែមអតិថិជនថ្មី",
                    color = CustomerGold
                )
            }

            if (filteredCustomers.isEmpty()) {

                Text(
                    "មិនទាន់មានទិន្នន័យអតិថិជន",
                    color = Color.Gray,
                    modifier = Modifier.padding(12.dp)
                )

            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    items(
                        filteredCustomers,
                        key = { "customer_${it.id}" }
                    ) { customer ->

                        val customerDebts = debts.filter {
                            it.customerId == customer.id
                        }

                        val balance = customerDebts.sumOf {
                            (it.amount - it.paidAmount)
                                .coerceAtLeast(0.0)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCustomer = customer
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {

                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = CustomerNavy
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Text(
                                        customer.name,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CustomerNavy
                                    )
                                }

                                Text("ទូរស័ព្ទ៖ ${customer.phone}")
                                Text("អាសយដ្ឋាន៖ ${customer.address}")

                                Text(
                                    "បំណុលនៅសល់៖ ${money(balance)}",
                                    color = if (balance > 0) CustomerRed
                                    else CustomerGreen,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "ចុចដើម្បីមើលព័ត៌មានលម្អិត →",
                                    color = CustomerNavy,
                                    fontSize = 12.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {

                                    OutlinedButton(
                                        onClick = {
                                            editingCustomer = customer
                                            name = customer.name
                                            phone = customer.phone
                                            address = customer.address
                                            notes = customer.notes
                                            showForm = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("កែប្រែ")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            deletingCustomer = customer
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = CustomerRed
                                        )
                                    ) {
                                        Text("លុប")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ADD / EDIT FORM

    if (showForm) {

        AlertDialog(
            onDismissRequest = { clearForm() },

            title = {
                Text(
                    if (editingCustomer == null)
                        "បន្ថែមអតិថិជន"
                    else
                        "កែប្រែព័ត៌មានអតិថិជន"
                )
            },

            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("ឈ្មោះអតិថិជន *") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("លេខទូរស័ព្ទ") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        ),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("អាសយដ្ឋាន") }
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("កំណត់ចំណាំ") }
                    )
                }
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {

                            val isNewCustomer = editingCustomer == null

                            scope.launch {

                                // Check limit again before insertion.
                                if (
                                    isNewCustomer &&
                                    !FeatureAccessManager.canAddCustomer(customers.size)
                                ) {
                                    showForm = false
                                    showUpgradeDialog = true
                                    return@launch
                                }

                                val customer = Customer(
                                    id = editingCustomer?.id ?: 0,
                                    name = name.trim(),
                                    phone = phone.trim(),
                                    address = address.trim(),
                                    notes = notes.trim(),
                                    createdAt = editingCustomer?.createdAt
                                        ?: System.currentTimeMillis()
                                )

                                if (isNewCustomer) {
                                    dao.insertCustomer(customer)
                                } else {
                                    dao.updateCustomer(customer)
                                }

                                planRefresh++
                                clearForm()
                            }
                        }
                    }
                ) {
                    Text("រក្សាទុក")
                }
            },

            dismissButton = {
                TextButton(onClick = { clearForm() }) {
                    Text("បោះបង់")
                }
            }
        )
    }

    // SUBSCRIPTION UPGRADE DIALOG

    if (showUpgradeDialog) {

        AlertDialog(
            onDismissRequest = {
                showUpgradeDialog = false
            },
            title = {
                Text("Customer Limit Reached")
            },
            text = {
                Text(
                    "អ្នកបានប្រើប្រាស់ចំនួនអតិថិជនអតិបរមារបស់ Plan បច្ចុប្បន្នហើយ។ សូម Upgrade ទៅ Professional ឬ Premium ដើម្បីបន្ថែមអតិថិជន។"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUpgradeDialog = false
                    }
                ) {
                    Text("យល់ព្រម")
                }
            }
        )
    }

    // DELETE CONFIRMATION

    deletingCustomer?.let { customer ->

        val hasLinkedDebt = debts.any {
            it.customerId == customer.id
        }

        AlertDialog(
            onDismissRequest = {
                deletingCustomer = null
            },

            title = {
                Text(
                    if (hasLinkedDebt)
                        "មិនអាចលុបអតិថិជននេះបានទេ"
                    else
                        "បញ្ជាក់ការលុប"
                )
            },

            text = {
                Text(
                    if (hasLinkedDebt)
                        "អតិថិជន ${customer.name} មានប្រវត្តិបំណុលភ្ជាប់។ សូមរក្សាទុកអតិថិជននេះ ដើម្បីការពារប្រវត្តិបំណុល។"
                    else
                        "តើអ្នកចង់លុបអតិថិជន ${customer.name} មែនទេ?"
                )
            },

            confirmButton = {
                if (!hasLinkedDebt) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                dao.deleteCustomer(customer)
                                deletingCustomer = null
                            }
                        }
                    ) {
                        Text("លុប", color = CustomerRed)
                    }
                } else {
                    TextButton(
                        onClick = {
                            deletingCustomer = null
                        }
                    ) {
                        Text("យល់ព្រម")
                    }
                }
            },

            dismissButton = {
                if (!hasLinkedDebt) {
                    TextButton(
                        onClick = {
                            deletingCustomer = null
                        }
                    ) {
                        Text("បោះបង់")
                    }
                }
            }
        )
    }
}

// =================================
// CUSTOMER PROFILE
// =================================

@Composable
fun CustomerProfileScreen(
    customer: Customer,
    debts: List<Debt>,
    payments: List<Payment>,
    money: (Double) -> String,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {

    val totalLoan = debts.sumOf { it.amount }
    val totalPaid = debts.sumOf { it.paidAmount }

    val outstanding = debts.sumOf {
        (it.amount - it.paidAmount).coerceAtLeast(0.0)
    }

    val now = System.currentTimeMillis()

    val activeCount = debts.count {
        it.paidAmount < it.amount &&
            (it.dueDate == 0L || it.dueDate >= now)
    }

    val overdueCount = debts.count {
        it.paidAmount < it.amount &&
            it.dueDate > 0L &&
            it.dueDate < now
    }

    val paidCount = debts.count {
        it.amount <= it.paidAmount
    }

    val customerPayments = payments.filter { payment ->
        debts.any { it.id == payment.debtId }
    }.sortedByDescending { it.paidAt }

    val dateFormat = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back"
                    )
                }

                Text(
                    "Customer Profile",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = CustomerNavy
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = CustomerNavy
                ),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        customer.name,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Phone: ${customer.phone.ifBlank { "N/A" }}",
                        color = Color.White
                    )

                    Text(
                        "Address: ${customer.address.ifBlank { "N/A" }}",
                        color = Color.White
                    )

                    if (customer.notes.isNotBlank()) {
                        Text(
                            "Notes: ${customer.notes}",
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CustomerGold
                        )
                    ) {
                        Text(
                            "កែប្រែព័ត៌មាន",
                            color = CustomerNavy
                        )
                    }
                }
            }

            Text(
                "Loan Summary",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = CustomerNavy
            )

            ProfileInfoCard("Total Loan", money(totalLoan), CustomerNavy)
            ProfileInfoCard("Total Paid", money(totalPaid), CustomerGreen)
            ProfileInfoCard("Outstanding Balance", money(outstanding), CustomerRed)

            Text(
                "Loan Status",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            ProfileInfoCard("Active Loans", activeCount.toString(), CustomerNavy)
            ProfileInfoCard("Paid Loans", paidCount.toString(), CustomerGreen)
            ProfileInfoCard("Overdue Loans", overdueCount.toString(), CustomerRed)

            Text(
                "Loan Details",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            if (debts.isEmpty()) {
                Text(
                    "មិនទាន់មានបំណុលភ្ជាប់ជាមួយអតិថិជននេះទេ។",
                    color = Color.Gray
                )
            }
        }

        items(
            debts,
            key = { "debt_${it.id}" }
        ) { debt ->

            val remaining = (
                debt.amount - debt.paidAmount
            ).coerceAtLeast(0.0)

            val status = when {
                debt.paidAmount >= debt.amount -> "PAID"
                debt.dueDate > 0L && debt.dueDate < now -> "OVERDUE"
                else -> "ACTIVE"
            }

            val statusColor = when (status) {
                "PAID" -> CustomerGreen
                "OVERDUE" -> CustomerRed
                else -> CustomerNavy
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {

                    Text(
                        "Loan #${debt.id}",
                        fontWeight = FontWeight.Bold
                    )

                    Text("Loan Amount: ${money(debt.amount)}")
                    Text("Paid: ${money(debt.paidAmount)}")
                    Text("Remaining: ${money(remaining)}")

                    Text(
                        "Status: $status",
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Text(
                "Payment History",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            if (customerPayments.isEmpty()) {
                Text(
                    "មិនទាន់មានប្រវត្តិបង់ប្រាក់ទេ។",
                    color = Color.Gray
                )
            }
        }

        items(
            customerPayments,
            key = { "payment_${it.id}" }
        ) { payment ->

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {

                    Text(
                        "+ ${money(payment.amount)}",
                        color = CustomerGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )

                    Text("Loan ID: ${payment.debtId}")

                    Text(
                        "Date: ${dateFormat.format(Date(payment.paidAt))}",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )

                    if (payment.note.isNotBlank()) {
                        Text("Note: ${payment.note}")
                    }
                }
            }
        }
    }
}

// =================================
// PROFILE INFO CARD
// =================================

@Composable
fun ProfileInfoCard(
    title: String,
    value: String,
    color: Color
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
