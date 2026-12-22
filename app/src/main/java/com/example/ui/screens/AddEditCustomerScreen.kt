package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.data.local.CustomerEntity
import com.example.ui.components.rememberDatePickerLauncher
import com.example.util.DateMoneyUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditCustomerScreen(
    existingCustomer: CustomerEntity?,
    allCustomers: List<CustomerEntity>,
    onSaveNew: (
        codeSuffix: String,
        name: String,
        address: String,
        monthlyBill: Long,
        previousPaid: Boolean,
        nextDueDateMillis: Long,
        collectImmediately: Boolean,
        onDone: (Boolean, String?) -> Unit
    ) -> Unit,
    onSaveEdit: (
        customerId: Long,
        name: String,
        address: String,
        monthlyBill: Long,
        previousPaid: Boolean,
        nextDueDateMillis: Long,
        onDone: (Boolean, String?) -> Unit
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isEdit = existingCustomer != null

    var codeSuffix by remember(existingCustomer) {
        mutableStateOf(
            if (existingCustomer != null) DateMoneyUtils.extractCodeSuffix(existingCustomer.customerCode)
            else ""
        )
    }
    var name by remember(existingCustomer) { mutableStateOf(existingCustomer?.name ?: "") }
    var address by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.address ?: AppConstants.ADDRESS_LIST.first())
    }
    var addressExpanded by remember { mutableStateOf(false) }

    val initialBill = existingCustomer?.monthlyBill ?: 500L
    var isCustomAmount by remember(existingCustomer) {
        mutableStateOf(initialBill !in AppConstants.PRESET_BILLS)
    }
    var selectedPresetBill by remember(existingCustomer) {
        mutableLongStateOf(if (initialBill in AppConstants.PRESET_BILLS) initialBill else 500L)
    }
    var customAmountText by remember(existingCustomer) {
        mutableStateOf(if (initialBill !in AppConstants.PRESET_BILLS) initialBill.toString() else "")
    }

    var previousPaid by remember(existingCustomer) { mutableStateOf(existingCustomer?.previousPaid ?: false) }
    var collectImmediately by remember(existingCustomer) { mutableStateOf(!isEdit) }
    var nextDueDateMillis by remember(existingCustomer) {
        mutableLongStateOf(
            existingCustomer?.nextDueDateMillis ?: DateMoneyUtils.startOfDayMillis()
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val normalizedPreviewCode = remember(codeSuffix) { DateMoneyUtils.normalizeCustomerCode(codeSuffix) }
    val isDuplicateCode = remember(normalizedPreviewCode, allCustomers, isEdit) {
        !isEdit && normalizedPreviewCode.isNotBlank() && allCustomers.any {
            it.customerCode.equals(normalizedPreviewCode, ignoreCase = true)
        }
    }

    val openDatePicker = rememberDatePickerLauncher { picked ->
        nextDueDateMillis = DateMoneyUtils.startOfDayMillis(picked)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "গ্রাহকের তথ্য সম্পাদনা" else "নতুন বিল / গ্রাহক যোগ করুন",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("add_edit_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ফিরে যান"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isEdit) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "যে কোনো পরিবর্তন স্বয়ংক্রিয়ভাবে History তে তারিখ ও সময়সহ সংরক্ষিত থাকবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 1. Customer ID with automatic DI prefix
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "১. গ্রাহক আইডি (স্বয়ংক্রিয় DI প্রিফিক্স)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = codeSuffix,
                        onValueChange = { input ->
                            if (!isEdit) {
                                codeSuffix = input.removePrefix("DI").removePrefix("di").trimStart()
                                errorMessage = null
                            }
                        },
                        enabled = !isEdit,
                        prefix = {
                            Text(
                                text = "DI ",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        placeholder = { Text("101") },
                        supportingText = {
                            when {
                                isDuplicateCode -> Text(
                                    "$normalizedPreviewCode আইডি দিয়ে ইতিমধ্যে একজন গ্রাহক আছে!",
                                    color = MaterialTheme.colorScheme.error
                                )
                                normalizedPreviewCode.isNotBlank() -> Text(
                                    "সংরক্ষিত আইডি হবে: $normalizedPreviewCode",
                                    color = MaterialTheme.colorScheme.primary
                                )
                                else -> Text("উদাহরণ: 101 লিখলে DI 101 হিসেবে সংরক্ষিত হবে")
                            }
                        },
                        isError = isDuplicateCode,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_code_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // 2. Customer Name & 3. Address Dropdown
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "২. গ্রাহকের নাম ও ৩. ঠিকানা",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            errorMessage = null
                        },
                        label = { Text("গ্রাহকের সম্পূর্ণ নাম") },
                        placeholder = { Text("যেমন: রহিম উদ্দিন") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    ExposedDropdownMenuBox(
                        expanded = addressExpanded,
                        onExpandedChange = { addressExpanded = !addressExpanded }
                    ) {
                        OutlinedTextField(
                            value = address,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("ঠিকানা নির্বাচন করুন") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = addressExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("customer_address_dropdown"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = addressExpanded,
                            onDismissRequest = { addressExpanded = false }
                        ) {
                            AppConstants.ADDRESS_LIST.forEachIndexed { idx, area ->
                                DropdownMenuItem(
                                    text = { Text("${idx + 1}. $area") },
                                    onClick = {
                                        address = area
                                        addressExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Monthly Bill Amount
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "৪. মাসিক বিলের মূল্য (৳ BDT)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppConstants.PRESET_BILLS.forEach { amount ->
                            val selected = !isCustomAmount && selectedPresetBill == amount
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    isCustomAmount = false
                                    selectedPresetBill = amount
                                    errorMessage = null
                                },
                                label = { Text("৳ $amount") },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        FilterChip(
                            selected = isCustomAmount,
                            onClick = {
                                isCustomAmount = true
                                errorMessage = null
                            },
                            label = { Text("Custom Amount") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("custom_amount_chip")
                        )
                    }
                    if (isCustomAmount) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customAmountText,
                            onValueChange = {
                                customAmountText = it.filter { ch -> ch.isDigit() }
                                errorMessage = null
                            },
                            label = { Text("নিজের ইচ্ছামতো বিলের পরিমাণ") },
                            prefix = { Text("৳ ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_amount_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            // 5. Previous Payment & Billing Date
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "৫. পূর্ববর্তী পেমেন্ট (আগে বিল পরিশোধ হয়েছে কি না?)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { previousPaid = true },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = previousPaid,
                                onCheckedChange = { previousPaid = it },
                                modifier = Modifier.testTag("prev_paid_yes")
                            )
                            Text("হ্যাঁ (পরিশোধিত)")
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { previousPaid = false },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = !previousPaid,
                                onCheckedChange = { previousPaid = !it },
                                modifier = Modifier.testTag("prev_paid_no")
                            )
                            Text("না (বকেয়া)")
                        }
                    }

                    if (!isEdit) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { collectImmediately = !collectImmediately },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = collectImmediately,
                                onCheckedChange = { collectImmediately = it },
                                modifier = Modifier.testTag("collect_immediately_checkbox")
                            )
                            Column {
                                Text(
                                    text = "এখনই এই মাসের বিল আদায় হিসেবে যুক্ত করুন",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    text = "পরবর্তী রিমাইন্ডার: ${DateMoneyUtils.formatBanglaDate(DateMoneyUtils.computeNextDueDateMillis(System.currentTimeMillis()))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (isEdit || !collectImmediately) {
                        OutlinedCard(
                            onClick = { openDatePicker(nextDueDateMillis) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_due_date_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "পরবর্তী বিল আদায়ের তারিখ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DateMoneyUtils.formatBanglaDate(nextDueDateMillis),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                                Text(
                                    text = "পরিবর্তন",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            errorMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val amount = if (isCustomAmount) customAmountText.toLongOrNull() ?: 0L else selectedPresetBill
                    if (!isEdit && codeSuffix.trim().isEmpty()) {
                        errorMessage = "গ্রাহক আইডি (DI এর পরের অংশ) লিখুন।"
                        return@Button
                    }
                    if (isDuplicateCode) {
                        errorMessage = "$normalizedPreviewCode আইডি দিয়ে ইতিমধ্যে একজন গ্রাহক আছে!"
                        return@Button
                    }
                    if (name.trim().isEmpty()) {
                        errorMessage = "গ্রাহকের নাম লিখুন।"
                        return@Button
                    }
                    if (amount <= 0L) {
                        errorMessage = "সঠিক বিলের পরিমাণ লিখুন।"
                        return@Button
                    }
                    isSaving = true
                    if (isEdit && existingCustomer != null) {
                        onSaveEdit(
                            existingCustomer.id,
                            name,
                            address,
                            amount,
                            previousPaid,
                            nextDueDateMillis
                        ) { ok, err ->
                            isSaving = false
                            if (ok) onBack() else errorMessage = err
                        }
                    } else {
                        onSaveNew(
                            codeSuffix,
                            name,
                            address,
                            amount,
                            previousPaid,
                            nextDueDateMillis,
                            collectImmediately
                        ) { ok, err ->
                            isSaving = false
                            if (ok) onBack() else errorMessage = err
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_customer_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isEdit) "পরিবর্তন সংরক্ষণ করুন" else "Save করুন",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
