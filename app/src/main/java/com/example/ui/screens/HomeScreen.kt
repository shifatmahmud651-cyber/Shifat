package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.ui.components.BillSearchBar
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientMid
import com.example.ui.theme.HeroGradientStart
import com.example.ui.viewmodel.BillCollectUiState
import com.example.util.DateMoneyUtils

@Composable
fun HomeScreen(
    uiState: BillCollectUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onAddNewBill: () -> Unit,
    onOpenTodayDue: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenAccountsTab: (Int) -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onLockClick: () -> Unit,
    onCollectBill: (CustomerEntity) -> Unit,
    onViewHistory: (CustomerEntity) -> Unit,
    onEditCustomer: (CustomerEntity) -> Unit
) {
    val metrics = uiState.metrics
    val todayKey = remember { DateMoneyUtils.dateKey() }
    val todayEnd = remember { DateMoneyUtils.endOfDayMillis() }

    val searchResults = remember(searchQuery, uiState.customers) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else uiState.customers.filter {
            it.customerCode.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.address.lowercase().contains(q)
        }.take(6)
    }

    val duePreviewList = remember(uiState.customers) {
        uiState.customers
            .filter { it.nextDueDateMillis <= todayEnd }
            .sortedBy { it.nextDueDateMillis }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = "Bill Collect লোগো",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Bill Collect",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = DateMoneyUtils.formatBanglaDate(System.currentTimeMillis()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.preferences.isAppLockEnabled && uiState.preferences.hasPinConfigured) {
                        IconButton(
                            onClick = onLockClick,
                            modifier = Modifier.testTag("home_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "অ্যাপ লক করুন",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "সেটিংস",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Instant Top Search Bar
        item {
            BillSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "আইডি (DI 101) বা গ্রাহকের নাম লিখুন..."
            )
        }

        // Inline Live Search Results
        item {
            AnimatedVisibility(visible = searchQuery.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "সার্চ ফলাফল (${searchResults.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (searchResults.isEmpty()) {
                            Text(
                                text = "কোনো গ্রাহক পাওয়া যায়নি।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            searchResults.forEachIndexed { idx, customer ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEditCustomer(customer) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusBadge(
                                                text = customer.customerCode,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = customer.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${customer.address} • ${DateMoneyUtils.formatBdt(customer.monthlyBill)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onViewHistory(customer) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = "ইতিহাস দেখুন",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        TextButton(onClick = { onCollectBill(customer) }) {
                                            Text("বিল নিন")
                                        }
                                    }
                                }
                                if (idx != searchResults.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hero Financial Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "আজকের মোট বিল আদায়",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "বাকি: ${metrics.todayDueOrOverdueCount} জন",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = DateMoneyUtils.formatBdt(metrics.todayCollected),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "নিজের কাছে থাকা টাকা",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = DateMoneyUtils.formatBdt(metrics.cashInHand),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "এই মাসের মোট আদায়",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = DateMoneyUtils.formatBdt(metrics.thisMonthCollected),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Prominent New Bill / Customer CTA Button
        item {
            Button(
                onClick = onAddNewBill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("add_new_bill_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "নতুন বিল যোগ করুন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        // Dashboard Cards Section Title
        item {
            Text(
                text = "সারসংক্ষেপ হিসাব",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Row 1: Total Customers & Today Collected
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "মোট গ্রাহক সংখ্যা",
                    value = "${metrics.totalCustomers} জন",
                    subtitle = "মোট সংযুক্ত গ্রাহক",
                    icon = Icons.Outlined.Group,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCustomers,
                    testTag = "card_total_customers"
                )
                MetricCard(
                    title = "আজকের মোট বিল আদায়",
                    value = DateMoneyUtils.formatBdt(metrics.todayCollected),
                    subtitle = "আজকের সংগ্রহ",
                    icon = Icons.Outlined.Payments,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAccountsTab(2) },
                    testTag = "card_today_collected"
                )
            }
        }

        // Row 2: Cash in Hand & Office Deposited
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "নিজের কাছে থাকা মোট টাকা",
                    value = DateMoneyUtils.formatBdt(metrics.cashInHand),
                    subtitle = "আদায় - জমা - খরচ",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAccountsTab(2) },
                    testTag = "card_cash_in_hand"
                )
                MetricCard(
                    title = "অফিসে জমা দেওয়া মোট টাকা",
                    value = DateMoneyUtils.formatBdt(metrics.totalDepositedToOffice),
                    subtitle = "জমা সম্পন্ন",
                    icon = Icons.Outlined.AccountBalance,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAccountsTab(0) },
                    testTag = "card_office_deposited"
                )
            }
        }

        // Row 3: Remaining Office Deposit & Today's Expenses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "অফিসে জমা দেওয়ার বাকি টাকা",
                    value = DateMoneyUtils.formatBdt(metrics.remainingToDeposit),
                    subtitle = "অপেক্ষমান জমা",
                    icon = Icons.Outlined.PendingActions,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAccountsTab(0) },
                    testTag = "card_remaining_deposit"
                )
                MetricCard(
                    title = "আজকের মোট খরচ",
                    value = DateMoneyUtils.formatBdt(metrics.todayExpenses),
                    subtitle = "এই মাস: ${DateMoneyUtils.formatBdt(metrics.thisMonthExpenses)}",
                    icon = Icons.Outlined.ReceiptLong,
                    iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAccountsTab(1) },
                    testTag = "card_today_expenses"
                )
            }
        }

        // Row 4: This Month Collected & Today's Due Customers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "এই মাসের মোট বিল আদায়",
                    value = DateMoneyUtils.formatBdt(metrics.thisMonthCollected),
                    subtitle = "রিপোর্ট দেখুন",
                    icon = Icons.Outlined.CalendarMonth,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReports,
                    testTag = "card_month_collected"
                )
                MetricCard(
                    title = "আজ যাদের বিল আদায় করতে হবে",
                    value = "${metrics.todayDueOrOverdueCount} জন",
                    subtitle = "বকেয়া: ${DateMoneyUtils.formatBdt(metrics.totalDueAmount)}",
                    icon = Icons.Outlined.NotificationsActive,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTodayDue,
                    testTag = "card_today_due"
                )
            }
        }

        // Inline Today Due Preview Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "আজ যাদের বিল আদায় করতে হবে",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onOpenTodayDue,
                    modifier = Modifier.testTag("see_all_today_due_button")
                ) {
                    Text("সব দেখুন")
                }
            }
        }

        if (duePreviewList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "আজকের কোনো বকেয়া বিল নেই",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "নতুন গ্রাহক যোগ করলে স্বয়ংক্রিয় রিমাইন্ডার এখানে দেখাবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(duePreviewList, key = { "due_${it.id}" }) { customer ->
                val isOverdue = customer.nextDueDateMillis < DateMoneyUtils.startOfDayMillis()
                val isPaidToday = customer.lastCollectedDateMillis?.let {
                    DateMoneyUtils.dateKey(it) == todayKey
                } ?: false

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isPaidToday,
                            onCheckedChange = { checked ->
                                if (checked && !isPaidToday) onCollectBill(customer)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("home_due_check_${customer.id}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                StatusBadge(
                                    text = customer.customerCode,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "${customer.address} • ${DateMoneyUtils.formatBanglaDate(customer.nextDueDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = DateMoneyUtils.formatBdt(customer.monthlyBill),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusBadge(
                                text = if (isOverdue) "বকেয়া" else "আজকের",
                                containerColor = if (isOverdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
