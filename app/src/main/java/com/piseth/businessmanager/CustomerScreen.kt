
package com.piseth.businessmanager

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piseth.businessmanager.data.BusinessDao
import com.piseth.businessmanager.data.Customer
import kotlinx.coroutines.launch

private val CustomerNavy = Color(0xFF101827)
private val CustomerGold = Color(0xFFD6AD55)
private val CustomerBg = Color(0xFFF4F6FA)

@Composable
fun CustomerScreen(dao: BusinessDao) {

    val scope = rememberCoroutineScope()

    val customers by dao.getCustomers()
        .collectAsState(initial = emptyList())

    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var editingCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var deletingCustomer by remember {
        mutableStateOf<Customer?>(null)
    }

    var showForm by remember {
        mutableStateOf(false)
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

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("ស្វែងរកឈ្មោះ ឬលេខទូរស័ព្ទ") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = {
                clearForm()
                showForm = true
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
                    key = { it.id }
                ) { customer ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {

                            Text(
                                customer.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = CustomerNavy
                            )

                            Text("ទូរស័ព្ទ៖ ${customer.phone}")
                            Text("អាសយដ្ឋាន៖ ${customer.address}")

                            if (customer.notes.isNotBlank()) {
                                Text("កំណត់ចំណាំ៖ ${customer.notes}")
                            }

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
                                        contentColor = Color.Red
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

                            val customer = Customer(
                                id = editingCustomer?.id ?: 0,
                                name = name.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                notes = notes.trim(),
                                createdAt = editingCustomer?.createdAt
                                    ?: System.currentTimeMillis()
                            )

                            scope.launch {

                                if (editingCustomer == null) {
                                    dao.insertCustomer(customer)
                                } else {
                                    dao.updateCustomer(customer)
                                }

                                clearForm()
                            }
                        }
                    }
                ) {
                    Text("រក្សាទុក")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = { clearForm() }
                ) {
                    Text("បោះបង់")
                }
            }
        )
    }

    // DELETE CONFIRMATION

    deletingCustomer?.let { customer ->

        AlertDialog(
            onDismissRequest = {
                deletingCustomer = null
            },

            title = {
                Text("បញ្ជាក់ការលុប")
            },

            text = {
                Text("តើអ្នកចង់លុបអតិថិជន ${customer.name} មែនទេ?")
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        scope.launch {
                            dao.deleteCustomer(customer)
                            deletingCustomer = null
                        }
                    }
                ) {
                    Text(
                        "លុប",
                        color = Color.Red
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        deletingCustomer = null
                    }
                ) {
                    Text("បោះបង់")
                }
            }
        )
    }
}
