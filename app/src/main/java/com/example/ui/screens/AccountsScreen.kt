package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConstants
import com.example.data.local.BillPaymentEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.rememberDatePickerLauncher
import com.example.ui.viewmodel.BillCollectUiState
import com.example.util.DateMoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    uiState: BillCollectUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onUpdateDeposit: (paymentId: Long, deposited: Boolean, amount: Long, dateMillis: Long) -> Unit,
    onSaveExpense: (
        existingId: Long,
        title: String,
        description: String,
        amount: Long,
        category: String,
        dateMillis: Long,
        onDone: (Boolean, String?) -> Unit
    ) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    var depositDialogTarget by remember { mutableStateOf<BillPaymentEntity?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var selectedDailyDateMillis by remember { mutableLongStateOf(DateMoneyUtils.startOfDayMillis()) }
    var expenseCategoryFilter by remember { mutableStateOf("সব") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingExpense = null
                        showExpenseDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.testTag("add_expense_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "নতুন খরচ যোগ করুন")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "হিসাব ও লেনদেন",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf("অফিস জমা", "খরচ", "দৈনিক হিসাব")
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { onSelectTab(idx) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("accounts_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> OfficeDepositTab(
                    uiState = uiState,
                    onToggleDeposit = { pay, checked ->
                        if (checked) {
                            depositDialogTarget = pay
                        } else {
                            onUpdateDeposit(pay.id, false, 0L, System.currentTimeMillis())
                        }
                    },
                    onEditDeposit = { pay -> depositDialogTarget = pay }
                )

                1 -> ExpenseTab(
                    uiState = uiState,
                    categoryFilter = expenseCategoryFilter,
                    onCategoryFilterChange = { expenseCategoryFilter = it },
                    onEditExpense = { exp ->
                        editingExpense = exp
                        showExpenseDialog = true
                    },
                    onDeleteExpense = { exp -> deletingExpense = exp }
                )

                2 -> DailyLedgerTab(
                    uiState = uiState,
                    selectedDateMillis = selectedDailyDateMillis,
                    onDateChange = { selectedDailyDateMillis = DateMoneyUtils.startOfDayMillis(it) }
                )
            }
        }
    }

    depositDialogTarget?.let { payment ->
        OfficeDepositDialog(
            payment = payment,
            onConfirm = { amount, dateMillis ->
                onUpdateDeposit(payment.id, true, amount, dateMillis)
                depositDialogTarget = null
            },
            onDismiss = { depositDialogTarget = null }
        )
    }

    if (showExpenseDialog) {
        ExpenseFormDialog(
            existing = editingExpense,
            onSave = { id, title, desc, amt, cat, date ->
                onSaveExpense(id, title, desc, amt, cat, date) { ok, _ ->
                    if (ok) {
                        showExpenseDialog = false
                        editingExpense = null
                    }
                }
            },
            onDismiss = {
                showExpenseDialog = false
                editingExpense = null
            }
        )
    }

    deletingExpense?.let { expense ->
        ConfirmDeleteDialog(
            title = "খরচ মুছে ফেলবেন?",
            message = "${expense.title} (${DateMoneyUtils.formatBdt(expense.amount)}) খরচটি স্থায়ীভাবে মুছে ফেলতে চান?",
            onConfirm = {
                onDeleteExpense(expense)
                deletingExpense = null
            },
            onDismiss = { deletingExpense = null }
        )
    }
}

@Composable
private fun OfficeDepositTab(
    uiState: BillCollectUiState,
    onToggleDeposit: (BillPaymentEntity, Boolean) -> Unit,
    onEditDeposit: (BillPaymentEntity) -> Unit
) {
    val m = uiState.metrics
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("মোট আদায়", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(DateMoneyUtils.formatBdt(m.totalCollected), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("অফিসে জমা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(DateMoneyUtils.formatBdt(m.totalDepositedToOffice), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("জমা বাকি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        Text(DateMoneyUtils.formatBdt(m.remainingToDeposit), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }

        if (uiState.payments.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.AccountBalance,
                    title = "এখনো কোনো বিল আদায় হয়নি",
                    subtitle = "গ্রাহকদের কাছ থেকে বিল আদায় করলে এখানে অফিস জমার চেকমার্ক দিতে পারবেন।"
                )
            }
        } else {
            items(uiState.payments, key = { it.id }) { pay ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (pay.isDepositedToOffice) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = pay.isDepositedToOffice,
                            onCheckedChange = { checked -> onToggleDeposit(pay, checked) },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("deposit_check_${pay.id}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(
                                    text = pay.customerCode,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = pay.customerName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "আদায়: ${DateMoneyUtils.formatBanglaDate(pay.collectedAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (pay.isDepositedToOffice && pay.depositedDateMillis != null) {
                                Text(
                                    text = "অফিস জমা: ${DateMoneyUtils.formatBdt(pay.depositedAmount)} • ${DateMoneyUtils.formatBanglaDate(pay.depositedDateMillis)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Text(
                                    text = "অফিসে জমা দেওয়া হয়নি",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = DateMoneyUtils.formatBdt(pay.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            TextButton(
                                onClick = { onEditDeposit(pay) },
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (pay.isDepositedToOffice) "আপডেট" else "জমা দিন",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseTab(
    uiState: BillCollectUiState,
    categoryFilter: String,
    onCategoryFilterChange: (String) -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    val filtered = remember(uiState.expenses, categoryFilter) {
        if (categoryFilter == "সব") uiState.expenses
        else uiState.expenses.filter { it.category == categoryFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("আজকের মোট খরচ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(DateMoneyUtils.formatBdt(uiState.metrics.todayExpenses), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("এই মাসের মোট খরচ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(DateMoneyUtils.formatBdt(uiState.metrics.thisMonthExpenses), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("সব") + AppConstants.EXPENSE_CATEGORIES).forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { onCategoryFilterChange(cat) },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "কোনো খরচের হিসাব নেই",
                    subtitle = "নতুন খরচ যুক্ত করতে নিচের + বাটনে ট্যাপ করুন।"
                )
            }
        } else {
            items(filtered, key = { it.id }) { exp ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge(
                                text = exp.category,
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = exp.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            if (exp.description.isNotBlank()) {
                                Text(
                                    text = exp.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = DateMoneyUtils.formatBanglaDate(exp.expenseDateMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = DateMoneyUtils.formatBdt(exp.amount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error
                            )
                            Row {
                                IconButton(onClick = { onEditExpense(exp) }) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "সম্পাদনা",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteExpense(exp) }) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "মুছে ফেলুন",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyLedgerTab(
    uiState: BillCollectUiState,
    selectedDateMillis: Long,
    onDateChange: (Long) -> Unit
) {
    val openDatePicker = rememberDatePickerLauncher(onDateChange)
    val selectedKey = remember(selectedDateMillis) { DateMoneyUtils.dateKey(selectedDateMillis) }

    val dayPayments = remember(uiState.payments, selectedKey) {
        uiState.payments.filter { it.collectedDateKey == selectedKey }
    }
    val dayDeposits = remember(uiState.payments, selectedKey) {
        uiState.payments.filter { it.isDepositedToOffice && it.depositedDateKey == selectedKey }
    }
    val dayExpenses = remember(uiState.expenses, selectedKey) {
        uiState.expenses.filter { it.expenseDateKey == selectedKey }
    }

    val collectedSum = dayPayments.sumOf { it.amount }
    val depositedSum = dayDeposits.sumOf { it.depositedAmount }
    val expenseSum = dayExpenses.sumOf { it.amount }
    val cashInHandDay = collectedSum - depositedSum - expenseSum
    val remainingUnDepositedDay = (collectedSum - depositedSum).coerceAtLeast(0L)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Date Selector
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onDateChange(DateMoneyUtils.addDays(selectedDateMillis, -1)) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের দিন")
                    }
                    TextButton(onClick = { openDatePicker(selectedDateMillis) }) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = DateMoneyUtils.formatBanglaDate(selectedDateMillis),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    IconButton(onClick = { onDateChange(DateMoneyUtils.addDays(selectedDateMillis, 1)) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের দিন")
                    }
                }
            }
        }

        // Daily Summary Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "দৈনিক সারসংক্ষেপ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    LedgerRow("বিল আদায় (${dayPayments.size} টি)", DateMoneyUtils.formatBdt(collectedSum), MaterialTheme.colorScheme.primary)
                    LedgerRow("অফিসে জমা", DateMoneyUtils.formatBdt(depositedSum), MaterialTheme.colorScheme.secondary)
                    LedgerRow("খরচ (${dayExpenses.size} টি)", DateMoneyUtils.formatBdt(expenseSum), MaterialTheme.colorScheme.error)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LedgerRow("নিজের কাছে থাকা টাকা", DateMoneyUtils.formatBdt(cashInHandDay), MaterialTheme.colorScheme.onSurface)
                    LedgerRow("মোট বাকি (অফিস জমা বাকি)", DateMoneyUtils.formatBdt(remainingUnDepositedDay), MaterialTheme.colorScheme.tertiary)
                }
            }
        }

        if (dayPayments.isNotEmpty()) {
            item {
                Text(
                    text = "এই দিনের বিল আদায়",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(dayPayments, key = { "dp_${it.id}" }) { p ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${p.customerCode} • ${p.customerName}", style = MaterialTheme.typography.titleSmall)
                            Text(p.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(DateMoneyUtils.formatBdt(p.amount), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (dayExpenses.isNotEmpty()) {
            item {
                Text(
                    text = "এই দিনের খরচ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(dayExpenses, key = { "de_${it.id}" }) { e ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(e.title, style = MaterialTheme.typography.titleSmall)
                            Text(e.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(DateMoneyUtils.formatBdt(e.amount), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (dayPayments.isEmpty() && dayExpenses.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.CalendarToday,
                    title = "এই তারিখে কোনো লেনদেন নেই",
                    subtitle = "উপরের তীর চিহ্ন বা তারিখ বাটনে ট্যাপ করে অন্য দিন দেখুন।"
                )
            }
        }
    }
}

@Composable
private fun LedgerRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@Composable
private fun OfficeDepositDialog(
    payment: BillPaymentEntity,
    onConfirm: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember(payment) {
        mutableStateOf(
            if (payment.depositedAmount > 0L) payment.depositedAmount.toString()
            else payment.amount.toString()
        )
    }
    var dateMillis by remember(payment) {
        mutableLongStateOf(payment.depositedDateMillis ?: System.currentTimeMillis())
    }
    val openDatePicker = rememberDatePickerLauncher { dateMillis = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("অফিসে টাকা জমা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${payment.customerCode} (${payment.customerName})\nমোট বিল: ${DateMoneyUtils.formatBdt(payment.amount)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("জমা দেওয়ার পরিমাণ") },
                    prefix = { Text("৳ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input")
                )
                OutlinedCard(
                    onClick = { openDatePicker(dateMillis) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("তারিখ: ${DateMoneyUtils.formatBanglaDate(dateMillis)}")
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: payment.amount
                    onConfirm(amt.coerceIn(1L, payment.amount), dateMillis)
                },
                modifier = Modifier.testTag("confirm_deposit_button")
            ) { Text("জমা নিশ্চিত করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormDialog(
    existing: ExpenseEntity?,
    onSave: (Long, String, String, Long, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var amountText by remember(existing) { mutableStateOf(existing?.amount?.toString() ?: "") }
    var category by remember(existing) {
        mutableStateOf(existing?.category ?: AppConstants.EXPENSE_CATEGORIES.first())
    }
    var dateMillis by remember(existing) {
        mutableLongStateOf(existing?.expenseDateMillis ?: System.currentTimeMillis())
    }
    var catExpanded by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val openDatePicker = rememberDatePickerLauncher { dateMillis = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন খরচ যুক্ত করুন" else "খরচ সম্পাদনা করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("খরচের নাম") },
                    placeholder = { Text("যেমন: মোটরসাইকেল তেল") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }; errorMsg = null },
                    label = { Text("খরচের পরিমাণ") },
                    prefix = { Text("৳ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("খরচের ক্যাটাগরি") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        AppConstants.EXPENSE_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("খরচের বিবরণ (ঐচ্ছিক)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedCard(
                    onClick = { openDatePicker(dateMillis) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("তারিখ: ${DateMoneyUtils.formatBanglaDate(dateMillis)}")
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
                errorMsg?.let {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (title.trim().isEmpty()) {
                        errorMsg = "খরচের নাম লিখুন।"
                        return@Button
                    }
                    if (amt <= 0L) {
                        errorMsg = "সঠিক পরিমাণ লিখুন।"
                        return@Button
                    }
                    onSave(existing?.id ?: 0L, title, description, amt, category, dateMillis)
                },
                modifier = Modifier.testTag("save_expense_button")
            ) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
