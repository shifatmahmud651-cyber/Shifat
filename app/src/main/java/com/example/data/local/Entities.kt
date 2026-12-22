package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object AppConstants {
    const val DEVELOPER_CREDIT_LINE_1 = "Developer By Shifat Mahmud"
    const val DEVELOPER_CREDIT_LINE_2 = "Contact: 01859214857"

    val ADDRESS_LIST = listOf(
        "বণিক / লস্কর পাড়া",
        "পাইরাং",
        "নেয়াজর পাড়া",
        "চিন্নি পুকুর",
        "মিয়ার বাজার",
        "নোয়া পাড়া",
        "বাহার উল্লাহ",
        "চুম্মা পাড়া",
        "ফকিরা মুড়া বালুর চর"
    )

    val PRESET_BILLS = listOf(500L, 600L, 700L, 800L, 900L, 1000L, 1100L, 1200L)

    val EXPENSE_CATEGORIES = listOf(
        "যাতায়াত খরচ",
        "খাবার খরচ",
        "অফিস খরচ",
        "অন্যান্য খরচ"
    )

    val AUTO_LOCK_OPTIONS = listOf(
        0 to "বন্ধ",
        1 to "1 মিনিট",
        5 to "5 মিনিট",
        10 to "10 মিনিট",
        15 to "15 মিনিট",
        30 to "30 মিনিট"
    )
}

@Entity(
    tableName = "customers",
    indices = [Index(value = ["customerCode"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerCode: String,
    val name: String,
    val address: String,
    val monthlyBill: Long,
    val previousPaid: Boolean,
    val nextDueDateMillis: Long,
    val lastCollectedDateMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bill_payments",
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["collectedDateKey"]),
        Index(value = ["billingMonthKey"]),
        Index(value = ["customerCode", "billingMonthKey"], unique = true)
    ]
)
data class BillPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long?,
    val customerCode: String,
    val customerName: String,
    val address: String,
    val amount: Long,
    val collectedAtMillis: Long,
    val collectedDateKey: String,
    val billingMonthKey: String,
    val nextDueDateMillis: Long,
    val isDepositedToOffice: Boolean = false,
    val depositedAmount: Long = 0L,
    val depositedDateMillis: Long? = null,
    val depositedDateKey: String? = null,
    val note: String = ""
)

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["expenseDateKey"]),
        Index(value = ["monthKey"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val amount: Long,
    val category: String,
    val expenseDateMillis: Long,
    val expenseDateKey: String,
    val monthKey: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customer_history",
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["customerCode"])
    ]
)
data class CustomerHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerCode: String,
    val changedBy: String,
    val changedAtMillis: Long,
    val oldName: String? = null,
    val newName: String? = null,
    val oldAddress: String? = null,
    val newAddress: String? = null,
    val oldBill: Long? = null,
    val newBill: Long? = null,
    val oldPreviousPaid: Boolean? = null,
    val newPreviousPaid: Boolean? = null,
    val oldNextDueDateMillis: Long? = null,
    val newNextDueDateMillis: Long? = null,
    val summary: String
)
