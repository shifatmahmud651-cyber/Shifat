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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.ui.components.BillSearchBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.BillCollectUiState
import com.example.ui.viewmodel.CustomerFilter
import com.example.util.DateMoneyUtils

@Composable
fun CustomersScreen(
    uiState: BillCollectUiState,
    searchQuery: String,
    activeFilter: CustomerFilter,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (CustomerFilter) -> Unit,
    onAddCustomer: () -> Unit,
    onEditCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onViewHistory: (CustomerEntity) -> Unit,
    onCollectBill: (CustomerEntity) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<CustomerEntity?>(null) }

    val thisMonthKey = remember { DateMoneyUtils.monthKey() }
    val todayKey = remember { DateMoneyUtils.dateKey() }
    val todayStart = remember { DateMoneyUtils.startOfDayMillis() }
    val todayEnd = remember { DateMoneyUtils.endOfDayMillis() }

    val paidCodesThisMonth = remember(uiState.payments, thisMonthKey) {
        uiState.payments
            .filter { it.billingMonthKey == thisMonthKey }
            .map { it.customerCode.lowercase() }
            .toSet()
    }

    val filteredCustomers = remember(uiState.customers, searchQuery, activeFilter, paidCodesThisMonth) {
        val q = searchQuery.trim().lowercase()
        uiState.customers.filter { customer ->
            val matchesQuery = q.isEmpty() ||
                customer.customerCode.lowercase().contains(q) ||
                customer.name.lowercase().contains(q) ||
                customer.address.lowercase().contains(q)

            val isPaidThisMonth = paidCodesThisMonth.contains(customer.customerCode.lowercase())
            val matchesFilter = when (activeFilter) {
                CustomerFilter.ALL -> true
                CustomerFilter.PAID_THIS_MONTH -> isPaidThisMonth
                CustomerFilter.DUE_OR_OVERDUE -> customer.nextDueDateMillis <= todayEnd
                CustomerFilter.TODAY_DUE -> DateMoneyUtils.dateKey(customer.nextDueDateMillis) == todayKey
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCustomer,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("customers_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন গ্রাহক যোগ করুন")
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "গ্রাহক তালিকা",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusBadge(
                        text = "মোট ${filteredCustomers.size} জন",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                BillSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "আইডি (DI 101) বা নাম দিয়ে সার্চ করুন..."
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        CustomerFilter.ALL to "সব (${uiState.customers.size})",
                        CustomerFilter.DUE_OR_OVERDUE to "বকেয়া",
                        CustomerFilter.TODAY_DUE to "আজকের বিল",
                        CustomerFilter.PAID_THIS_MONTH to "পরিশোধিত"
                    )
                    chips.forEach { (filter, label) ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredCustomers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.GroupOff,
                    title = "কোনো গ্রাহক পাওয়া যায়নি",
                    subtitle = "নতুন গ্রাহক যোগ করতে নিচের + বাটনে ট্যাপ করুন।"
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        val isPaidThisMonth = paidCodesThisMonth.contains(customer.customerCode.lowercase())
                        val isOverdue = customer.nextDueDateMillis < todayStart
                        val isDueToday = DateMoneyUtils.dateKey(customer.nextDueDateMillis) == todayKey

                        val (badgeText, badgeBg, badgeFg) = when {
                            isPaidThisMonth -> Triple(
                                "পরিশোধিত",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            isOverdue -> Triple(
                                "বকেয়া",
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.error
                            )
                            isDueToday -> Triple(
                                "আজকের বিল",
                                MaterialTheme.colorScheme.tertiaryContainer,
                                MaterialTheme.colorScheme.tertiary
                            )
                            else -> Triple(
                                if (customer.previousPaid) "সক্রিয়" else "অপরিশোধিত",
                                MaterialTheme.colorScheme.secondaryContainer,
                                MaterialTheme.colorScheme.secondary
                            )
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_card_${customer.customerCode.replace(" ", "_")}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusBadge(
                                                text = customer.customerCode,
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            StatusBadge(
                                                text = badgeText,
                                                containerColor = badgeBg,
                                                contentColor = badgeFg
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = customer.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = customer.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = DateMoneyUtils.formatBdt(customer.monthlyBill),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "মাসিক বিল",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "পরবর্তী বিল: ${DateMoneyUtils.formatBanglaDate(customer.nextDueDateMillis)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isPaidThisMonth) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "এই মাসে পরিশোধিত",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = { onCollectBill(customer) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.testTag("collect_bill_btn_${customer.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Payments,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("বিল আদায়", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = { onViewHistory(customer) },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.testTag("view_history_btn_${customer.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = "ইতিহাস দেখুন",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("History", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(
                                            onClick = { onEditCustomer(customer) },
                                            modifier = Modifier.testTag("edit_customer_btn_${customer.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "সম্পাদনা করুন",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { pendingDelete = customer },
                                            modifier = Modifier.testTag("delete_customer_btn_${customer.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "মুছে ফেলুন",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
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
    }

    pendingDelete?.let { customer ->
        ConfirmDeleteDialog(
            title = "গ্রাহক মুছে ফেলবেন?",
            message = "${customer.customerCode} (${customer.name}) কে তালিকা থেকে মুছে ফেলতে চান? অতীতের পেমেন্ট ও পরিবর্তনের ইতিহাস নিরাপদ থাকবে।",
            onConfirm = {
                onDeleteCustomer(customer)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}
