package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY customerCode ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY customerCode ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE LOWER(customerCode) = LOWER(:code) LIMIT 1")
    suspend fun getCustomerByCode(code: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: Long)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CustomerEntity>)
}

@Dao
interface BillPaymentDao {
    @Query("SELECT * FROM bill_payments ORDER BY collectedAtMillis DESC")
    fun observeAllPayments(): Flow<List<BillPaymentEntity>>

    @Query("SELECT * FROM bill_payments ORDER BY collectedAtMillis DESC")
    suspend fun getAllPaymentsOnce(): List<BillPaymentEntity>

    @Query("SELECT * FROM bill_payments WHERE customerCode = :code AND billingMonthKey = :monthKey LIMIT 1")
    suspend fun findByCodeAndMonth(code: String, monthKey: String): BillPaymentEntity?

    @Query("SELECT * FROM bill_payments WHERE id = :id LIMIT 1")
    suspend fun getPaymentById(id: Long): BillPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: BillPaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: BillPaymentEntity)

    @Query("DELETE FROM bill_payments WHERE id = :id")
    suspend fun deletePaymentById(id: Long)

    @Query("DELETE FROM bill_payments")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BillPaymentEntity>)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY expenseDateMillis DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY expenseDateMillis DESC, id DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExpenseEntity>)
}

@Dao
interface CustomerHistoryDao {
    @Query("SELECT * FROM customer_history WHERE customerId = :customerId OR LOWER(customerCode) = LOWER(:customerCode) ORDER BY changedAtMillis DESC, id DESC")
    fun observeHistoryForCustomer(customerId: Long, customerCode: String): Flow<List<CustomerHistoryEntity>>

    @Query("SELECT * FROM customer_history ORDER BY changedAtMillis DESC, id DESC")
    fun observeAllHistory(): Flow<List<CustomerHistoryEntity>>

    @Query("SELECT * FROM customer_history ORDER BY changedAtMillis DESC, id DESC")
    suspend fun getAllHistoryOnce(): List<CustomerHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHistory(entry: CustomerHistoryEntity): Long

    @Query("DELETE FROM customer_history")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CustomerHistoryEntity>)
}
