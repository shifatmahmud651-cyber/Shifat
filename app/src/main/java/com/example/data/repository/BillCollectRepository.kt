package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.backup.BackupPayload
import com.example.data.local.BillCollectDatabase
import com.example.data.local.BillPaymentEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerHistoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.preferences.AppPreferences
import com.example.notifications.BillReminderScheduler
import com.example.util.DateMoneyUtils
import kotlinx.coroutines.flow.Flow

class BillCollectRepository(
    private val context: Context,
    private val database: BillCollectDatabase
) {
    private val customerDao = database.customerDao()
    private val paymentDao = database.billPaymentDao()
    private val expenseDao = database.expenseDao()
    private val historyDao = database.customerHistoryDao()

    val allCustomers: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    val allPayments: Flow<List<BillPaymentEntity>> = paymentDao.observeAllPayments()
    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val allHistory: Flow<List<CustomerHistoryEntity>> = historyDao.observeAllHistory()

    fun observeHistoryForCustomer(customerId: Long, customerCode: String): Flow<List<CustomerHistoryEntity>> {
        return historyDao.observeHistoryForCustomer(customerId, customerCode)
    }

    suspend fun addCustomer(
        codeSuffix: String,
        name: String,
        address: String,
        monthlyBill: Long,
        previousPaid: Boolean,
        nextDueDateMillis: Long,
        collectImmediately: Boolean,
        prefs: AppPreferences
    ): Result<CustomerEntity> = runCatching {
        val normalizedCode = DateMoneyUtils.normalizeCustomerCode(codeSuffix)
        require(normalizedCode.isNotBlank()) { "গ্রাহক আইডি (DI এর পরের সংখ্যা) লিখুন।" }
        require(name.trim().isNotBlank()) { "গ্রাহকের নাম লিখুন।" }
        require(address.trim().isNotBlank()) { "ঠিকানা নির্বাচন করুন।" }
        require(monthlyBill > 0L) { "সঠিক বিলের পরিমাণ লিখুন।" }

        val existing = customerDao.getCustomerByCode(normalizedCode)
        require(existing == null) { "$normalizedCode আইডি দিয়ে ইতিমধ্যে একজন গ্রাহক আছে!" }

        val now = System.currentTimeMillis()
        val effectiveNextDue = if (collectImmediately) {
            DateMoneyUtils.computeNextDueDateMillis(now)
        } else {
            DateMoneyUtils.startOfDayMillis(nextDueDateMillis)
        }

        val created = database.withTransaction {
            val entity = CustomerEntity(
                customerCode = normalizedCode,
                name = name.trim(),
                address = address.trim(),
                monthlyBill = monthlyBill,
                previousPaid = previousPaid || collectImmediately,
                nextDueDateMillis = effectiveNextDue,
                lastCollectedDateMillis = if (collectImmediately) now else null,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val newId = customerDao.insertCustomer(entity)
            val savedCustomer = entity.copy(id = newId)

            historyDao.insertHistory(
                CustomerHistoryEntity(
                    customerId = newId,
                    customerCode = normalizedCode,
                    changedBy = prefs.operatorName,
                    changedAtMillis = now,
                    newName = savedCustomer.name,
                    newAddress = savedCustomer.address,
                    newBill = savedCustomer.monthlyBill,
                    newPreviousPaid = savedCustomer.previousPaid,
                    newNextDueDateMillis = savedCustomer.nextDueDateMillis,
                    summary = "নতুন গ্রাহক যুক্ত করা হয়েছে (${DateMoneyUtils.formatTakaPlain(monthlyBill)})"
                )
            )

            if (collectImmediately) {
                paymentDao.insertPayment(
                    BillPaymentEntity(
                        customerId = newId,
                        customerCode = normalizedCode,
                        customerName = savedCustomer.name,
                        address = savedCustomer.address,
                        amount = monthlyBill,
                        collectedAtMillis = now,
                        collectedDateKey = DateMoneyUtils.dateKey(now),
                        billingMonthKey = DateMoneyUtils.monthKey(now),
                        nextDueDateMillis = effectiveNextDue,
                        note = "নতুন গ্রাহক যুক্ত করার সময় বিল আদায়"
                    )
                )
            }
            savedCustomer
        }

        BillReminderScheduler.scheduleForCustomer(context, created, prefs)
        BillReminderScheduler.scheduleDailyOverdueCheck(context, prefs)
        created
    }

    suspend fun updateCustomer(
        customerId: Long,
        newName: String,
        newAddress: String,
        newMonthlyBill: Long,
        newPreviousPaid: Boolean,
        newNextDueDateMillis: Long,
        prefs: AppPreferences
    ): Result<CustomerEntity> = runCatching {
        val cleanName = newName.trim()
        val cleanAddress = newAddress.trim()
        require(cleanName.isNotBlank()) { "গ্রাহকের নাম লিখুন।" }
        require(cleanAddress.isNotBlank()) { "ঠিকানা নির্বাচন করুন।" }
        require(newMonthlyBill > 0L) { "সঠিক বিলের পরিমাণ লিখুন।" }

        val updated = database.withTransaction {
            val old = customerDao.getCustomerById(customerId)
                ?: error("গ্রাহক খুঁজে পাওয়া যায়নি।")

            val normalizedDue = DateMoneyUtils.startOfDayMillis(newNextDueDateMillis)
            val now = System.currentTimeMillis()
            val changes = mutableListOf<String>()

            if (old.name != cleanName) changes.add("নাম: ${old.name} → $cleanName")
            if (old.address != cleanAddress) changes.add("ঠিকানা: ${old.address} → $cleanAddress")
            if (old.monthlyBill != newMonthlyBill) {
                changes.add("বিল: ${DateMoneyUtils.formatTakaPlain(old.monthlyBill)} → ${DateMoneyUtils.formatTakaPlain(newMonthlyBill)}")
            }
            if (old.previousPaid != newPreviousPaid) {
                val oldText = if (old.previousPaid) "হ্যাঁ" else "না"
                val newText = if (newPreviousPaid) "হ্যাঁ" else "না"
                changes.add("পূর্ববর্তী পেমেন্ট: $oldText → $newText")
            }
            if (DateMoneyUtils.dateKey(old.nextDueDateMillis) != DateMoneyUtils.dateKey(normalizedDue)) {
                changes.add(
                    "পরবর্তী তারিখ: ${DateMoneyUtils.formatBanglaDate(old.nextDueDateMillis)} → ${DateMoneyUtils.formatBanglaDate(normalizedDue)}"
                )
            }

            val updatedEntity = old.copy(
                name = cleanName,
                address = cleanAddress,
                monthlyBill = newMonthlyBill,
                previousPaid = newPreviousPaid,
                nextDueDateMillis = normalizedDue,
                updatedAtMillis = now
            )
            customerDao.updateCustomer(updatedEntity)

            if (changes.isNotEmpty()) {
                historyDao.insertHistory(
                    CustomerHistoryEntity(
                        customerId = old.id,
                        customerCode = old.customerCode,
                        changedBy = prefs.operatorName,
                        changedAtMillis = now,
                        oldName = if (old.name != cleanName) old.name else null,
                        newName = if (old.name != cleanName) cleanName else null,
                        oldAddress = if (old.address != cleanAddress) old.address else null,
                        newAddress = if (old.address != cleanAddress) cleanAddress else null,
                        oldBill = if (old.monthlyBill != newMonthlyBill) old.monthlyBill else null,
                        newBill = if (old.monthlyBill != newMonthlyBill) newMonthlyBill else null,
                        oldPreviousPaid = if (old.previousPaid != newPreviousPaid) old.previousPaid else null,
                        newPreviousPaid = if (old.previousPaid != newPreviousPaid) newPreviousPaid else null,
                        oldNextDueDateMillis = if (DateMoneyUtils.dateKey(old.nextDueDateMillis) != DateMoneyUtils.dateKey(normalizedDue)) old.nextDueDateMillis else null,
                        newNextDueDateMillis = if (DateMoneyUtils.dateKey(old.nextDueDateMillis) != DateMoneyUtils.dateKey(normalizedDue)) normalizedDue else null,
                        summary = changes.joinToString(" • ")
                    )
                )
            }

            updatedEntity
        }

        // Cancel old notification & reschedule with new due date / amount
        BillReminderScheduler.scheduleForCustomer(context, updated, prefs)
        BillReminderScheduler.scheduleDailyOverdueCheck(context, prefs)
        updated
    }

    suspend fun deleteCustomer(customerId: Long) {
        customerDao.deleteCustomerById(customerId)
        BillReminderScheduler.cancelForCustomer(context, customerId)
    }

    suspend fun collectMonthlyBill(
        customerId: Long,
        amountOverride: Long?,
        collectedAtMillis: Long = System.currentTimeMillis(),
        note: String = "",
        prefs: AppPreferences
    ): Result<BillPaymentEntity> = runCatching {
        val result = database.withTransaction {
            val customer = customerDao.getCustomerById(customerId)
                ?: error("গ্রাহক খুঁজে পাওয়া যায়নি।")

            val billAmount = amountOverride ?: customer.monthlyBill
            require(billAmount > 0L) { "সঠিক বিলের পরিমাণ লিখুন।" }

            val monthKey = DateMoneyUtils.monthKey(collectedAtMillis)
            val existing = paymentDao.findByCodeAndMonth(customer.customerCode, monthKey)
            require(existing == null) {
                "${customer.customerCode} গ্রাহকের এই মাসের বিল ইতিমধ্যে আদায় করা হয়েছে!"
            }

            val nextDue = DateMoneyUtils.computeNextDueDateMillis(collectedAtMillis)
            val payment = BillPaymentEntity(
                customerId = customer.id,
                customerCode = customer.customerCode,
                customerName = customer.name,
                address = customer.address,
                amount = billAmount,
                collectedAtMillis = collectedAtMillis,
                collectedDateKey = DateMoneyUtils.dateKey(collectedAtMillis),
                billingMonthKey = monthKey,
                nextDueDateMillis = nextDue,
                note = note.trim()
            )
            val payId = paymentDao.insertPayment(payment)

            val updatedCustomer = customer.copy(
                previousPaid = true,
                lastCollectedDateMillis = collectedAtMillis,
                nextDueDateMillis = nextDue,
                updatedAtMillis = System.currentTimeMillis()
            )
            customerDao.updateCustomer(updatedCustomer)

            historyDao.insertHistory(
                CustomerHistoryEntity(
                    customerId = customer.id,
                    customerCode = customer.customerCode,
                    changedBy = prefs.operatorName,
                    changedAtMillis = System.currentTimeMillis(),
                    oldNextDueDateMillis = customer.nextDueDateMillis,
                    newNextDueDateMillis = nextDue,
                    summary = "বিল আদায়: ${DateMoneyUtils.formatTakaPlain(billAmount)} • পরবর্তী তারিখ: ${DateMoneyUtils.formatBanglaDate(nextDue)}"
                )
            )

            payment.copy(id = payId) to updatedCustomer
        }

        // Cancel old due/overdue notification and schedule next month's reminder
        BillReminderScheduler.scheduleForCustomer(context, result.second, prefs)
        BillReminderScheduler.scheduleDailyOverdueCheck(context, prefs)
        result.first
    }

    suspend fun updateOfficeDeposit(
        paymentId: Long,
        deposited: Boolean,
        amount: Long,
        depositDateMillis: Long = System.currentTimeMillis()
    ): Result<Unit> = runCatching {
        val payment = paymentDao.getPaymentById(paymentId) ?: error("পেমেন্ট রেকর্ড পাওয়া যায়নি।")
        val updated = if (deposited) {
            val safeAmount = amount.coerceIn(0L, payment.amount)
            require(safeAmount > 0L) { "অফিসে জমার পরিমাণ 0 এর বেশি হতে হবে।" }
            payment.copy(
                isDepositedToOffice = true,
                depositedAmount = safeAmount,
                depositedDateMillis = depositDateMillis,
                depositedDateKey = DateMoneyUtils.dateKey(depositDateMillis)
            )
        } else {
            payment.copy(
                isDepositedToOffice = false,
                depositedAmount = 0L,
                depositedDateMillis = null,
                depositedDateKey = null
            )
        }
        paymentDao.updatePayment(updated)
    }

    suspend fun saveExpense(
        existingId: Long = 0L,
        title: String,
        description: String,
        amount: Long,
        category: String,
        expenseDateMillis: Long
    ): Result<Unit> = runCatching {
        require(title.trim().isNotBlank()) { "খরচের নাম লিখুন।" }
        require(amount > 0L) { "সঠিক খরচের পরিমাণ লিখুন।" }

        val entity = ExpenseEntity(
            id = existingId,
            title = title.trim(),
            description = description.trim(),
            amount = amount,
            category = category.trim().ifEmpty { "অন্যান্য খরচ" },
            expenseDateMillis = expenseDateMillis,
            expenseDateKey = DateMoneyUtils.dateKey(expenseDateMillis),
            monthKey = DateMoneyUtils.monthKey(expenseDateMillis)
        )
        if (existingId == 0L) {
            expenseDao.insertExpense(entity)
        } else {
            expenseDao.updateExpense(entity)
        }
    }

    suspend fun deleteExpense(expenseId: Long) {
        expenseDao.deleteExpenseById(expenseId)
    }

    suspend fun buildBackupPayload(): BackupPayload {
        return BackupPayload(
            customers = customerDao.getAllCustomersOnce(),
            payments = paymentDao.getAllPaymentsOnce(),
            expenses = expenseDao.getAllExpensesOnce(),
            history = historyDao.getAllHistoryOnce()
        )
    }

    suspend fun restoreBackupPayload(payload: BackupPayload, prefs: AppPreferences) {
        database.withTransaction {
            paymentDao.deleteAll()
            historyDao.deleteAll()
            expenseDao.deleteAll()
            customerDao.deleteAll()

            customerDao.insertAll(payload.customers)
            paymentDao.insertAll(payload.payments)
            expenseDao.insertAll(payload.expenses)
            historyDao.insertAll(payload.history)
        }
        BillReminderScheduler.rescheduleAll(context, payload.customers, prefs)
    }

    suspend fun rescheduleAllReminders(prefs: AppPreferences) {
        val customers = customerDao.getAllCustomersOnce()
        BillReminderScheduler.rescheduleAll(context, customers, prefs)
    }
}
