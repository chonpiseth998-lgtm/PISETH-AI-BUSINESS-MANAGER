
package com.piseth.businessmanager.data

import kotlinx.coroutines.flow.Flow

class BusinessRepository(
    private val dao: BusinessDao
) {

    // CUSTOMER
    val customers: Flow<List<Customer>> = dao.getCustomers()

    suspend fun addCustomer(customer: Customer): Long {
        require(customer.name.isNotBlank()) {
            "Customer name is required"
        }
        return dao.insertCustomer(customer)
    }

    suspend fun updateCustomer(customer: Customer) {
        dao.updateCustomer(customer)
    }

    suspend fun deleteCustomer(customer: Customer) {
        dao.deleteCustomer(customer)
    }

    // INCOME
    val incomes: Flow<List<Income>> = dao.getIncomes()
    val totalIncome: Flow<Double> = dao.getTotalIncome()

    suspend fun addIncome(income: Income): Long {
        require(income.title.isNotBlank())
        require(income.amount > 0.0)
        return dao.insertIncome(income)
    }

    suspend fun updateIncome(income: Income) {
        dao.updateIncome(income)
    }

    suspend fun deleteIncome(income: Income) {
        dao.deleteIncome(income)
    }

    // EXPENSE
    val expenses: Flow<List<Expense>> = dao.getExpenses()
    val totalExpense: Flow<Double> = dao.getTotalExpense()

    suspend fun addExpense(expense: Expense): Long {
        require(expense.title.isNotBlank())
        require(expense.amount > 0.0)
        return dao.insertExpense(expense)
    }

    suspend fun updateExpense(expense: Expense) {
        dao.updateExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) {
        dao.deleteExpense(expense)
    }

    // DEBT
    val debts: Flow<List<Debt>> = dao.getDebts()
    val outstandingDebt: Flow<Double> = dao.getOutstandingDebt()

    suspend fun addDebt(debt: Debt): Long {
        require(debt.customerName.isNotBlank())
        require(debt.amount > 0.0)
        require(debt.paidAmount >= 0.0)
        require(debt.paidAmount <= debt.amount)
        return dao.insertDebt(debt)
    }

    suspend fun recordPayment(payment: Payment): Long {
        return dao.recordPayment(payment)
    }

    fun getPayments(debtId: Long): Flow<List<Payment>> {
        return dao.getPaymentsByDebt(debtId)
    }

    // DASHBOARD
    val customerCount = dao.getCustomerCount()
    val unpaidDebtCount = dao.getUnpaidDebtCount()
    val incomeCount = dao.getIncomeCount()
    val expenseCount = dao.getExpenseCount()
}
