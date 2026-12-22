package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.local.BillPaymentEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerHistoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.BillCollectRepository
import com.example.util.DateMoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalCustomers: Int = 0,
    val todayCollected: Long = 0L,
    val totalCollected: Long = 0L,
    val totalDepositedToOffice: Long = 0L,
    val remainingToDeposit: Long = 0L,
    val todayExpenses: Long = 0L,
    val totalExpenses: Long = 0L,
    val cashInHand: Long = 0L,
    val thisMonthCollected: Long = 0L,
    val thisMonthExpenses: Long = 0L,
    val totalDueAmount: Long = 0L,
    val todayDueCount: Int = 0,
    val overdueCount: Int = 0,
    val todayDueOrOverdueCount: Int = 0
)

data class BillCollectUiState(
    val customers: List<CustomerEntity> = emptyList(),
    val payments: List<BillPaymentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val history: List<CustomerHistoryEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val isLoaded: Boolean = false
)

enum class CustomerFilter {
    ALL, PAID_THIS_MONTH, DUE_OR_OVERDUE, TODAY_DUE
}

class BillCollectViewModel(
    private val repository: BillCollectRepository,
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _customerFilter = MutableStateFlow(CustomerFilter.ALL)
    val customerFilter: StateFlow<CustomerFilter> = _customerFilter.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lockInitialized = MutableStateFlow(false)
    val lockInitialized: StateFlow<Boolean> = _lockInitialized.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var lastBackgroundTimestamp: Long = 0L

    val uiState: StateFlow<BillCollectUiState> = combine(
        repository.allCustomers,
        repository.allPayments,
        repository.allExpenses,
        repository.allHistory,
        preferencesRepository.preferencesFlow
    ) { customers, payments, expenses, history, prefs ->
        val todayKey = DateMoneyUtils.dateKey()
        val monthKey = DateMoneyUtils.monthKey()
        val todayStart = DateMoneyUtils.startOfDayMillis()
        val todayEnd = DateMoneyUtils.endOfDayMillis()

        val todayCollected = payments
            .filter { it.collectedDateKey == todayKey }
            .sumOf { it.amount }
        val totalCollected = payments.sumOf { it.amount }
        val totalDeposited = payments
            .filter { it.isDepositedToOffice }
            .sumOf { it.depositedAmount }
        val remainingDeposit = (totalCollected - totalDeposited).coerceAtLeast(0L)

        val todayExpenses = expenses
            .filter { it.expenseDateKey == todayKey }
            .sumOf { it.amount }
        val thisMonthExpenses = expenses
            .filter { it.monthKey == monthKey }
            .sumOf { it.amount }
        val totalExpenses = expenses.sumOf { it.amount }

        val cashInHand = totalCollected - totalDeposited - totalExpenses
        val thisMonthCollected = payments
            .filter { it.billingMonthKey == monthKey || it.collectedDateKey.startsWith(monthKey) }
            .sumOf { it.amount }

        val todayDueCustomers = customers.filter { DateMoneyUtils.dateKey(it.nextDueDateMillis) == todayKey }
        val overdueCustomers = customers.filter { it.nextDueDateMillis < todayStart }
        val dueOrOverdue = customers.filter { it.nextDueDateMillis <= todayEnd }
        val totalDueAmount = dueOrOverdue.sumOf { it.monthlyBill }

        BillCollectUiState(
            customers = customers,
            payments = payments,
            expenses = expenses,
            history = history,
            preferences = prefs,
            metrics = DashboardMetrics(
                totalCustomers = customers.size,
                todayCollected = todayCollected,
                totalCollected = totalCollected,
                totalDepositedToOffice = totalDeposited,
                remainingToDeposit = remainingDeposit,
                todayExpenses = todayExpenses,
                totalExpenses = totalExpenses,
                cashInHand = cashInHand,
                thisMonthCollected = thisMonthCollected,
                thisMonthExpenses = thisMonthExpenses,
                totalDueAmount = totalDueAmount,
                todayDueCount = todayDueCustomers.size,
                overdueCount = overdueCustomers.size,
                todayDueOrOverdueCount = dueOrOverdue.size
            ),
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BillCollectUiState()
    )

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            _isLocked.value = prefs.isAppLockEnabled && prefs.hasPinConfigured
            _lockInitialized.value = true
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundTimestamp = System.currentTimeMillis()
        viewModelScope.launch {
            preferencesRepository.updateLastActive(lastBackgroundTimestamp)
        }
    }

    fun onAppForegrounded() {
        viewModelScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            if (!prefs.isAppLockEnabled || !prefs.hasPinConfigured) {
                _isLocked.value = false
                return@launch
            }
            val autoMinutes = prefs.autoLockMinutes
            if (autoMinutes <= 0) return@launch
            val reference = if (lastBackgroundTimestamp > 0L) lastBackgroundTimestamp else prefs.lastActiveMillis
            if (reference > 0L) {
                val elapsedMillis = System.currentTimeMillis() - reference
                if (elapsedMillis >= autoMinutes * 60_000L) {
                    _isLocked.value = true
                }
            }
        }
    }

    fun lockNow() {
        val prefs = uiState.value.preferences
        if (prefs.isAppLockEnabled && prefs.hasPinConfigured) {
            _isLocked.value = true
        } else {
            emitMessage("প্রথমে সেটিংস থেকে PIN/Password সেট করুন।")
        }
    }

    suspend fun verifyAndUnlock(secret: String): Boolean {
        val ok = preferencesRepository.verifyPin(secret)
        if (ok) {
            _isLocked.value = false
            lastBackgroundTimestamp = 0L
            preferencesRepository.updateLastActive(System.currentTimeMillis())
        }
        return ok
    }

    fun setPin(secret: String, isPasswordMode: Boolean, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            if (secret.length < 4) {
                emitMessage("কমপক্ষে ৪ অক্ষর বা সংখ্যার PIN/Password দিন।")
                onDone(false)
                return@launch
            }
            preferencesRepository.setPin(secret, isPasswordMode)
            _isLocked.value = false
            emitMessage("অ্যাপ সিকিউরিটি PIN সফলভাবে সংরক্ষণ হয়েছে।")
            onDone(true)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            if (enabled && !prefs.hasPinConfigured) {
                emitMessage("অ্যাপ লক চালু করার আগে PIN/Password সেট করুন।")
                return@launch
            }
            preferencesRepository.setAppLockEnabled(enabled)
            if (!enabled) _isLocked.value = false
            emitMessage(if (enabled) "অ্যাপ লক চালু হয়েছে।" else "অ্যাপ লক বন্ধ করা হয়েছে।")
        }
    }

    fun setAutoLockMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setAutoLockMinutes(minutes)
            val label = if (minutes == 0) "বন্ধ" else "$minutes মিনিট"
            emitMessage("Auto Lock সময় সেট হয়েছে: $label")
        }
    }

    fun setOperatorName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setOperatorName(name)
            emitMessage("অপারেটরের নাম আপডেট হয়েছে।")
        }
    }

    fun updateNotificationSettings(
        notifyDayBefore: Boolean,
        dayBeforeHour: Int,
        dayBeforeMinute: Int,
        notifyOnDueDay: Boolean,
        onDueDayHour: Int,
        onDueDayMinute: Int,
        notifyOverdueDaily: Boolean,
        overdueHour: Int,
        overdueMinute: Int
    ) {
        viewModelScope.launch {
            preferencesRepository.updateNotificationSettings(
                notifyDayBefore = notifyDayBefore,
                dayBeforeHour = dayBeforeHour,
                dayBeforeMinute = dayBeforeMinute,
                notifyOnDueDay = notifyOnDueDay,
                onDueDayHour = onDueDayHour,
                onDueDayMinute = onDueDayMinute,
                notifyOverdueDaily = notifyOverdueDaily,
                overdueHour = overdueHour,
                overdueMinute = overdueMinute
            )
            val updated = preferencesRepository.getPreferencesOnce()
            repository.rescheduleAllReminders(updated)
            emitMessage("নোটিফিকেশন সেটিংস সংরক্ষণ ও রিমাইন্ডার আপডেট হয়েছে।")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateCustomerFilter(filter: CustomerFilter) {
        _customerFilter.value = filter
    }

    fun observeCustomerHistory(customerId: Long, customerCode: String): Flow<List<CustomerHistoryEntity>> {
        return repository.observeHistoryForCustomer(customerId, customerCode)
    }

    fun addCustomer(
        codeSuffix: String,
        name: String,
        address: String,
        monthlyBill: Long,
        previousPaid: Boolean,
        nextDueDateMillis: Long,
        collectImmediately: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            val result = repository.addCustomer(
                codeSuffix = codeSuffix,
                name = name,
                address = address,
                monthlyBill = monthlyBill,
                previousPaid = previousPaid,
                nextDueDateMillis = nextDueDateMillis,
                collectImmediately = collectImmediately,
                prefs = prefs
            )
            result.fold(
                onSuccess = {
                    emitMessage("${it.customerCode} (${it.name}) সফলভাবে সংরক্ষণ হয়েছে।")
                    onResult(true, null)
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "তথ্য সংরক্ষণ করা যায়নি।")
                }
            )
        }
    }

    fun updateCustomer(
        customerId: Long,
        name: String,
        address: String,
        monthlyBill: Long,
        previousPaid: Boolean,
        nextDueDateMillis: Long,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            val result = repository.updateCustomer(
                customerId = customerId,
                newName = name,
                newAddress = address,
                newMonthlyBill = monthlyBill,
                newPreviousPaid = previousPaid,
                newNextDueDateMillis = nextDueDateMillis,
                prefs = prefs
            )
            result.fold(
                onSuccess = {
                    emitMessage("${it.customerCode} এর তথ্য আপডেট ও History সংরক্ষণ হয়েছে।")
                    onResult(true, null)
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "তথ্য আপডেট করা যায়নি।")
                }
            )
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer.id)
            emitMessage("${customer.customerCode} (${customer.name}) মুছে ফেলা হয়েছে।")
        }
    }

    fun collectBill(
        customer: CustomerEntity,
        amountOverride: Long? = null,
        collectedAtMillis: Long = System.currentTimeMillis(),
        note: String = ""
    ) {
        viewModelScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            val result = repository.collectMonthlyBill(
                customerId = customer.id,
                amountOverride = amountOverride,
                collectedAtMillis = collectedAtMillis,
                note = note,
                prefs = prefs
            )
            result.fold(
                onSuccess = { pay ->
                    emitMessage(
                        "${pay.customerCode} বিল আদায় সফল (${DateMoneyUtils.formatBdt(pay.amount)})। পরবর্তী: ${DateMoneyUtils.formatBanglaDate(pay.nextDueDateMillis)}"
                    )
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "বিল আদায় সংরক্ষণ করা যায়নি।")
                }
            )
        }
    }

    fun updateOfficeDeposit(
        paymentId: Long,
        deposited: Boolean,
        amount: Long,
        depositDateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val result = repository.updateOfficeDeposit(
                paymentId = paymentId,
                deposited = deposited,
                amount = amount,
                depositDateMillis = depositDateMillis
            )
            result.fold(
                onSuccess = {
                    emitMessage(
                        if (deposited) "অফিসে জমা (${DateMoneyUtils.formatBdt(amount)}) সংরক্ষণ হয়েছে।"
                        else "অফিস জমার চেকমার্ক সরানো হয়েছে।"
                    )
                },
                onFailure = { err -> emitMessage(err.message ?: "আপডেট করা যায়নি।") }
            )
        }
    }

    fun saveExpense(
        existingId: Long = 0L,
        title: String,
        description: String,
        amount: Long,
        category: String,
        expenseDateMillis: Long,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.saveExpense(
                existingId = existingId,
                title = title,
                description = description,
                amount = amount,
                category = category,
                expenseDateMillis = expenseDateMillis
            )
            result.fold(
                onSuccess = {
                    emitMessage(if (existingId == 0L) "খরচ সংরক্ষণ হয়েছে।" else "খরচ আপডেট হয়েছে।")
                    onResult(true, null)
                },
                onFailure = { err ->
                    onResult(false, err.message ?: "খরচ সংরক্ষণ করা যায়নি।")
                }
            )
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense.id)
            emitMessage("খরচ (${expense.title}) মুছে ফেলা হয়েছে।")
        }
    }

    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val payload = repository.buildBackupPayload()
            val result = BackupManager.exportToUri(context, uri, payload)
            result.fold(
                onSuccess = {
                    emitMessage("ব্যাকআপ সফলভাবে সংরক্ষণ হয়েছে (${payload.customers.size} জন গ্রাহক)।")
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "ব্যাকআপ তৈরি করা যায়নি।")
                }
            )
        }
    }

    fun restoreBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.importFromUri(context, uri)
            result.fold(
                onSuccess = { payload ->
                    val prefs = preferencesRepository.getPreferencesOnce()
                    repository.restoreBackupPayload(payload, prefs)
                    emitMessage("ব্যাকআপ সফলভাবে রিস্টোর হয়েছে (${payload.customers.size} জন গ্রাহক)।")
                },
                onFailure = { err ->
                    emitMessage(err.message ?: "ব্যাকআপ রিস্টোর করা যায়নি।")
                }
            )
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun isCustomerPaidThisMonth(customerCode: String, payments: List<BillPaymentEntity>): Boolean {
        val thisMonth = DateMoneyUtils.monthKey()
        return payments.any { it.customerCode.equals(customerCode, ignoreCase = true) && it.billingMonthKey == thisMonth }
    }

    class Factory(
        private val repository: BillCollectRepository,
        private val preferencesRepository: AppPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BillCollectViewModel::class.java)) {
                return BillCollectViewModel(repository, preferencesRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
