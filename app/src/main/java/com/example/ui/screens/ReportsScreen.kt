package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConstants
import com.example.ui.components.MetricCard
import com.example.ui.components.rememberDatePickerLauncher
import com.example.ui.viewmodel.BillCollectUiState
import com.example.util.DateMoneyUtils
import java.util.Calendar

@Composable
fun ReportsScreen(uiState: BillCollectUiState) {
    var reportMode by remember { mutableIntStateOf(1) } // 0 = Daily, 1 = Monthly
    var selectedDateMillis by remember { mutableLongStateOf(DateMoneyUtils.startOfDayMillis()) }
    val initCal = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }

    val openDatePicker = rememberDatePickerLauncher { selectedDateMillis = DateMoneyUtils.startOfDayMillis(it) }

    val dayKey = remember(selectedDateMillis) { DateMoneyUtils.dateKey(selectedDateMillis) }
    val monthKey = remember(selectedYear, selectedMonth) { DateMoneyUtils.monthKey(selectedYear, selectedMonth) }

    val filteredPayments = remember(uiState.payments, reportMode, dayKey, monthKey) {
        if (reportMode == 0) {
            uiState.payments.filter { it.collectedDateKey == dayKey }
        } else {
            uiState.payments.filter { it.billingMonthKey == monthKey || it.collectedDateKey.startsWith(monthKey) }
        }
    }
    val filteredDeposits = remember(uiState.payments, reportMode, dayKey, monthKey) {
        if (reportMode == 0) {
            uiState.payments.filter { it.isDepositedToOffice && it.depositedDateKey == dayKey }
        } else {
            uiState.payments.filter {
                it.isDepositedToOffice && (it.depositedDateKey?.startsWith(monthKey) == true || it.billingMonthKey == monthKey)
            }
        }
    }
    val filteredExpenses = remember(uiState.expenses, reportMode, dayKey, monthKey) {
        if (reportMode == 0) {
            uiState.expenses.filter { it.expenseDateKey == dayKey }
        } else {
            uiState.expenses.filter { it.monthKey == monthKey }
        }
    }

    val totalCollected = filteredPayments.sumOf { it.amount }
    val totalDeposited = filteredDeposits.sumOf { it.depositedAmount }
    val totalExpenses = filteredExpenses.sumOf { it.amount }
    val cashInHand = totalCollected - totalDeposited - totalExpenses
    val totalDueAmount = uiState.metrics.totalDueAmount

    // Area-wise breakdown
    val areaStats = remember(uiState.customers, filteredPayments) {
        AppConstants.ADDRESS_LIST.map { area ->
            val customerCount = uiState.customers.count { it.address == area }
            val collected = filteredPayments.filter { it.address == area }.sumOf { it.amount }
            Triple(area, customerCount, collected)
        }.filter { it.second > 0 || it.third > 0 }
            .sortedByDescending { it.third }
    }
    val maxAreaCollected = (areaStats.maxOfOrNull { it.third } ?: 1L).coerceAtLeast(1L)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "রিপোর্ট ও বিশ্লেষণ",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Daily / Monthly Switch
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf("দৈনিক রিপোর্ট", "মাসিক রিপোর্ট")
                options.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = reportMode == idx,
                        onClick = { reportMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                        modifier = Modifier.testTag("report_mode_tab_$idx")
                    ) {
                        Text(label)
                    }
                }
            }
        }

        // Date / Month Selector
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
                    IconButton(
                        onClick = {
                            if (reportMode == 0) {
                                selectedDateMillis = DateMoneyUtils.addDays(selectedDateMillis, -1)
                            } else {
                                val (y, m) = DateMoneyUtils.addMonths(selectedYear, selectedMonth, -1)
                                selectedYear = y
                                selectedMonth = m
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "পূর্ববর্তী")
                    }

                    TextButton(
                        onClick = {
                            if (reportMode == 0) openDatePicker(selectedDateMillis)
                        }
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (reportMode == 0) DateMoneyUtils.formatBanglaDate(selectedDateMillis)
                            else DateMoneyUtils.formatBanglaMonth(selectedYear, selectedMonth),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (reportMode == 0) {
                                selectedDateMillis = DateMoneyUtils.addDays(selectedDateMillis, 1)
                            } else {
                                val (y, m) = DateMoneyUtils.addMonths(selectedYear, selectedMonth, 1)
                                selectedYear = y
                                selectedMonth = m
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরবর্তী")
                    }
                }
            }
        }

        // 5 Core Report Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "মোট বিল আদায়",
                    value = DateMoneyUtils.formatBdt(totalCollected),
                    subtitle = "${filteredPayments.size} টি পেমেন্ট",
                    icon = Icons.Outlined.Payments,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "মোট অফিস জমা",
                    value = DateMoneyUtils.formatBdt(totalDeposited),
                    subtitle = "${filteredDeposits.size} টি জমা",
                    icon = Icons.Outlined.AccountBalance,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "মোট বকেয়া টাকা",
                    value = DateMoneyUtils.formatBdt(totalDueAmount),
                    subtitle = "${uiState.metrics.todayDueOrOverdueCount} জন গ্রাহক",
                    icon = Icons.Outlined.PendingActions,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "মোট খরচ",
                    value = DateMoneyUtils.formatBdt(totalExpenses),
                    subtitle = "${filteredExpenses.size} টি খরচ",
                    icon = Icons.Outlined.ReceiptLong,
                    iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            MetricCard(
                title = "হাতে থাকা টাকা",
                value = DateMoneyUtils.formatBdt(cashInHand),
                subtitle = "বিল আদায় − অফিস জমা − খরচ",
                icon = Icons.Outlined.AccountBalanceWallet,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Visual Financial Bar Chart
        item {
            FinancialBarChartCard(
                collected = totalCollected,
                deposited = totalDeposited,
                expenses = totalExpenses,
                due = totalDueAmount
            )
        }

        // Area-wise breakdown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ঠিকানা ভিত্তিক আদায় রিপোর্ট",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (areaStats.isEmpty()) {
                        Text(
                            text = "এলাকাভিত্তিক তথ্য দেখতে গ্রাহক ও পেমেন্ট যুক্ত করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        areaStats.forEach { (area, count, collected) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$area ($count জন)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = DateMoneyUtils.formatBdt(collected),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (collected.toFloat() / maxAreaCollected.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun FinancialBarChartCard(
    collected: Long,
    deposited: Long,
    expenses: Long,
    due: Long
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val errorColor = MaterialTheme.colorScheme.error
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val items = listOf(
        Triple("আদায়", collected, primaryColor),
        Triple("জমা", deposited, secondaryColor),
        Triple("খরচ", expenses, errorColor),
        Triple("বকেয়া", due, tertiaryColor)
    )
    val maxVal = (items.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "তুলনামূলক চিত্র",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val barCount = items.size
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.48f).coerceAtMost(54.dp.toPx())
                val chartHeight = size.height - 8.dp.toPx()

                items.forEachIndexed { idx, (_, value, color) ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val left = centerX - barWidth / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barH = (chartHeight * ratio).coerceAtLeast(if (value > 0) 6.dp.toPx() else 0f)
                    if (barH > 0f) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, chartHeight - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                items.forEach { (label, value, color) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            text = DateMoneyUtils.formatBdt(value),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
