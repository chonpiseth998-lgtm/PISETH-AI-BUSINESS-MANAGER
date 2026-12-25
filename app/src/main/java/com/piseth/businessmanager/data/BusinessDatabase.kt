
package com.piseth.businessmanager.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Entity(
    tableName = "debts",
    indices = [Index(value = ["customerId"])]
)
data class Debt(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val customerName: String,
    val amount: Double,
    val paidAmount: Double = 0.0,
    val dueDate: Long = 0L,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val customerId: Long? = null
)

@Entity(
    tableName = "payments",
    indices = [Index(value = ["debtId"])]
)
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

    // CUSTOMER
    @Insert
    suspend fun insertCustomer(customer: Customer): Long

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    @Query("SELECT * FROM customers ORDER BY createdAt DESC")
    fun getCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): Customer?

    @Query("SELECT COUNT(*) FROM customers")
    fun getCustomerCount(): Flow<Int>

    // INCOME
    @Insert
    suspend fun insertIncome(income: Income): Long

    @Update
    suspend fun updateIncome(income: Income)

    @Delete
    suspend fun deleteIncome(income: Income)

    @Query("SELECT * FROM incomes ORDER BY createdAt DESC")
    fun getIncomes(): Flow<List<Income>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM incomes")
    fun getTotalIncome(): Flow<Double>

    @Query("SELECT COUNT(*) FROM incomes")
    fun getIncomeCount(): Flow<Int>

    // EXPENSE
    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Update
    suspend fun updateExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun getExpenses(): Flow<List<Expense>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses")
    fun getTotalExpense(): Flow<Double>

    @Query("SELECT COUNT(*) FROM expenses")
    fun getExpenseCount(): Flow<Int>

    // DEBT
    @Insert
    suspend fun insertDebt(debt: Debt): Long

    @Update
    suspend fun updateDebt(debt: Debt)

    @Delete
    suspend fun deleteDebt(debt: Debt)

    @Query("SELECT * FROM debts ORDER BY createdAt DESC")
    fun getDebts(): Flow<List<Debt>>

    @Query("SELECT * FROM debts WHERE id = :debtId LIMIT 1")
    suspend fun getDebtById(debtId: Long): Debt?

    @Query(
        "SELECT * FROM debts WHERE customerId = :customerId " +
        "ORDER BY createdAt DESC"
    )
    fun getDebtsByCustomer(customerId: Long): Flow<List<Debt>>

    @Query("SELECT COALESCE(SUM(amount - paidAmount), 0) FROM debts")
    fun getOutstandingDebt(): Flow<Double>

    @Query(
        "SELECT COUNT(*) FROM debts " +
        "WHERE amount > paidAmount"
    )
    fun getUnpaidDebtCount(): Flow<Int>

    // PAYMENT
    @Insert
    suspend fun insertPayment(payment: Payment): Long

    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    fun getPayments(): Flow<List<Payment>>

    @Query(
        "SELECT * FROM payments WHERE debtId = :debtId " +
        "ORDER BY paidAt DESC"
    )
    fun getPaymentsByDebt(debtId: Long): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE id = :paymentId LIMIT 1")
    suspend fun getPaymentById(paymentId: Long): Payment?

    @Query("SELECT COUNT(*) FROM payments WHERE debtId = :debtId")
    suspend fun getPaymentCountByDebt(debtId: Long): Int

    @Query(
        "UPDATE debts SET paidAmount = :amount WHERE id = :debtId"
    )
    suspend fun updateDebtPaidAmount(
        debtId: Long,
        amount: Double
    )

    // RECORD PAYMENT TRANSACTION
    @Transaction
    suspend fun recordPayment(payment: Payment): Long {

        require(payment.amount > 0) {
            "Payment amount must be greater than zero."
        }

        val debt = getDebtById(payment.debtId)
            ?: throw IllegalArgumentException("Debt not found.")

        val remaining = debt.amount - debt.paidAmount

        require(payment.amount <= remaining) {
            "Payment exceeds remaining debt."
        }

        val paymentId = insertPayment(payment)

        updateDebtPaidAmount(
            payment.debtId,
            debt.paidAmount + payment.amount
        )

        return paymentId
    }
}

@Database(
    entities = [
        Customer::class,
        Income::class,
        Expense::class,
        Debt::class,
        Payment::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BusinessDatabase : RoomDatabase() {

    abstract fun businessDao(): BusinessDao

    companion object {

        @Volatile
        private var INSTANCE: BusinessDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE debts ADD COLUMN customerId INTEGER"
                )

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_debts_customerId " +
                    "ON debts(customerId)"
                )
            }
        }

        fun getDatabase(context: Context): BusinessDatabase {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BusinessDatabase::class.java,
                    "piseth_business_manager.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun closeDatabase() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
