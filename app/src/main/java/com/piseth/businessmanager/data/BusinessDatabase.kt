package com.piseth.businessmanager.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "incomes")
data class Income(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val category: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val category: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val customerName: String,
    val amount: Double,
    val paidAmount: Double = 0.0,
    val dueDate: Long = 0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val debtId: Long,
    val amount: Double,
    val note: String = "",
    val paidAt: Long = System.currentTimeMillis()
)

@Dao
interface BusinessDao {

    @Insert
    suspend fun insertCustomer(customer: Customer): Long

    @Query("SELECT * FROM customers ORDER BY id DESC")
    fun getCustomers(): Flow<List<Customer>>

    @Insert
    suspend fun insertIncome(income: Income): Long

    @Query("SELECT * FROM incomes ORDER BY createdAt DESC")
    fun getIncomes(): Flow<List<Income>>

    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun getExpenses(): Flow<List<Expense>>

    @Insert
    suspend fun insertDebt(debt: Debt): Long

    @Query("SELECT * FROM debts ORDER BY id DESC")
    fun getDebts(): Flow<List<Debt>>

    @Insert
    suspend fun insertPayment(payment: Payment): Long

    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    fun getPayments(): Flow<List<Payment>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM incomes")
    fun getTotalIncome(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses")
    fun getTotalExpense(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount - paidAmount), 0) FROM debts")
    fun getOutstandingDebt(): Flow<Double>
}

@Database(
    entities = [
        Customer::class,
        Income::class,
        Expense::class,
        Debt::class,
        Payment::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BusinessDatabase : RoomDatabase() {

    abstract fun businessDao(): BusinessDao

    companion object {
        @Volatile
        private var INSTANCE: BusinessDatabase? = null

        fun getDatabase(context: Context): BusinessDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BusinessDatabase::class.java,
                    "piseth_business_manager.db"
                ).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
