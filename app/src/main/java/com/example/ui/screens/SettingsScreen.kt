package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.AppConstants
import com.example.notifications.BillReminderScheduler
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.rememberTimePickerLauncher
import com.example.ui.viewmodel.BillCollectUiState
import com.example.util.DateMoneyUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: BillCollectUiState,
    onSetPin: (String, Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSetOperatorName: (String) -> Unit,
    onUpdateNotifications: (
        notifyDayBefore: Boolean,
        dayBeforeHour: Int,
        dayBeforeMinute: Int,
        notifyOnDueDay: Boolean,
        onDueDayHour: Int,
        onDueDayMinute: Int,
        notifyOverdueDaily: Boolean,
        overdueHour: Int,
        overdueMinute: Int
    ) -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onRestoreBackup: (android.net.Uri) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = uiState.preferences

    var showPinDialog by remember { mutableStateOf(false) }
    var showOperatorDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val hasNotifPerm = remember(prefs) { BillReminderScheduler.hasNotificationPermission(context) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    val pickDayBeforeTime = rememberTimePickerLauncher { h, m ->
        onUpdateNotifications(
            prefs.notifyDayBefore, h, m,
            prefs.notifyOnDueDay, prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute,
            prefs.notifyOverdueDaily, prefs.notifyOverdueHour, prefs.notifyOverdueMinute
        )
    }
    val pickDueDayTime = rememberTimePickerLauncher { h, m ->
        onUpdateNotifications(
            prefs.notifyDayBefore, prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute,
            prefs.notifyOnDueDay, h, m,
            prefs.notifyOverdueDaily, prefs.notifyOverdueHour, prefs.notifyOverdueMinute
        )
    }
    val pickOverdueTime = rememberTimePickerLauncher { h, m ->
        onUpdateNotifications(
            prefs.notifyDayBefore, prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute,
            prefs.notifyOnDueDay, prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute,
            prefs.notifyOverdueDaily, h, m
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "সেটিংস ও নিরাপত্তা",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Security Section
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("অ্যাপ সিকিউরিটি (PIN / Password)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("অ্যাপ লক চালু রাখুন", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text(
                                text = if (prefs.hasPinConfigured) "PIN/Password সেট করা আছে" else "প্রথমে PIN/Password সেট করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.isAppLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !prefs.hasPinConfigured) {
                                    showPinDialog = true
                                } else {
                                    onToggleAppLock(enabled)
                                }
                            },
                            modifier = Modifier.testTag("toggle_app_lock")
                        )
                    }

                    OutlinedButton(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("change_pin_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (prefs.hasPinConfigured) "PIN / Password পরিবর্তন করুন" else "নতুন PIN / Password সেট করুন")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Auto Lock সময়", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppConstants.AUTO_LOCK_OPTIONS.forEach { (minutes, label) ->
                            FilterChip(
                                selected = prefs.autoLockMinutes == minutes,
                                onClick = { onSetAutoLockMinutes(minutes) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("autolock_chip_$minutes")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("অপারেটরের নাম (History)", style = MaterialTheme.typography.bodyMedium)
                                Text(prefs.operatorName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        TextButton(onClick = { showOperatorDialog = true }) {
                            Text("পরিবর্তন")
                        }
                    }
                }
            }
        }

        // Notification Settings Section
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("নোটিফিকেশন সেটিংস", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    if (!hasNotifPerm) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "রিমাইন্ডার পেতে Notification অনুমতি দিন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRequestNotificationPermission) {
                                    Text("অনুমতি দিন")
                                }
                            }
                        }
                    }

                    NotificationRow(
                        title = "বিল আদায়ের এক দিন আগে",
                        timeText = DateMoneyUtils.formatTime12Hour(prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute),
                        checked = prefs.notifyDayBefore,
                        onCheckedChange = { checked ->
                            onUpdateNotifications(
                                checked, prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute,
                                prefs.notifyOnDueDay, prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute,
                                prefs.notifyOverdueDaily, prefs.notifyOverdueHour, prefs.notifyOverdueMinute
                            )
                        },
                        onTimeClick = { pickDayBeforeTime(prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute) }
                    )

                    NotificationRow(
                        title = "বিল আদায়ের নির্ধারিত দিনে",
                        timeText = DateMoneyUtils.formatTime12Hour(prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute),
                        checked = prefs.notifyOnDueDay,
                        onCheckedChange = { checked ->
                            onUpdateNotifications(
                                prefs.notifyDayBefore, prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute,
                                checked, prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute,
                                prefs.notifyOverdueDaily, prefs.notifyOverdueHour, prefs.notifyOverdueMinute
                            )
                        },
                        onTimeClick = { pickDueDayTime(prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute) }
                    )

                    NotificationRow(
                        title = "বিল বকেয়া থাকলে প্রতিদিন রিমাইন্ডার",
                        timeText = DateMoneyUtils.formatTime12Hour(prefs.notifyOverdueHour, prefs.notifyOverdueMinute),
                        checked = prefs.notifyOverdueDaily,
                        onCheckedChange = { checked ->
                            onUpdateNotifications(
                                prefs.notifyDayBefore, prefs.notifyDayBeforeHour, prefs.notifyDayBeforeMinute,
                                prefs.notifyOnDueDay, prefs.notifyOnDueDayHour, prefs.notifyOnDueDayMinute,
                                checked, prefs.notifyOverdueHour, prefs.notifyOverdueMinute
                            )
                        },
                        onTimeClick = { pickOverdueTime(prefs.notifyOverdueHour, prefs.notifyOverdueMinute) }
                    )

                    Button(
                        onClick = {
                            if (!BillReminderScheduler.hasNotificationPermission(context)) {
                                onRequestNotificationPermission()
                                onMessage("প্রথমে Notification অনুমতি দিন, তারপর আবার চেষ্টা করুন।")
                            } else {
                                val sent = BillReminderScheduler.showTestNotification(context)
                                onMessage(if (sent) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে!" else "নোটিফিকেশন পাঠানো যায়নি।")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("test_notification_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("টেস্ট নোটিফিকেশন পাঠান")
                    }
                }
            }
        }

        // Backup & Restore Section
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ডাটা ব্যাকআপ ও রিস্টোর", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        text = "গ্রাহক (${uiState.customers.size}), পেমেন্ট (${uiState.payments.size}), খরচ (${uiState.expenses.size}) ও History (${uiState.history.size}) নিরাপদ JSON ফাইলে সংরক্ষণ ও পুনরুদ্ধার করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val fileName = "BillCollect_Backup_${DateMoneyUtils.dateKey()}.json"
                                createBackupLauncher.launch(fileName)
                            },
                            modifier = Modifier.weight(1f).testTag("export_backup_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup")
                        }
                        OutlinedButton(
                            onClick = {
                                openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f).testTag("restore_backup_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }
        }

        // Developer Info Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = AppConstants.DEVELOPER_CREDIT_LINE_1,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = AppConstants.DEVELOPER_CREDIT_LINE_2,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showPinDialog) {
        SetPinDialog(
            onSave = { secret, isPassword ->
                onSetPin(secret, isPassword)
                showPinDialog = false
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showOperatorDialog) {
        var opName by remember { mutableStateOf(prefs.operatorName) }
        AlertDialog(
            onDismissRequest = { showOperatorDialog = false },
            title = { Text("অপারেটরের নাম") },
            text = {
                OutlinedTextField(
                    value = opName,
                    onValueChange = { opName = it },
                    label = { Text("কে পরিবর্তন করছে") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetOperatorName(opName)
                    showOperatorDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showOperatorDialog = false }) { Text("বাতিল") }
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        ConfirmDeleteDialog(
            title = "ব্যাকআপ রিস্টোর করবেন?",
            message = "রিস্টোর করলে বর্তমান ডাটাবেজ ব্যাকআপ ফাইলের তথ্য দিয়ে প্রতিস্থাপিত হবে। নিশ্চিত করতে চান?",
            confirmText = "রিস্টোর করুন",
            onConfirm = {
                onRestoreBackup(uri)
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }
}

@Composable
private fun NotificationRow(
    title: String,
    timeText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onTimeClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            TextButton(
                onClick = onTimeClick,
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("সময়: $timeText", style = MaterialTheme.typography.labelMedium)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SetPinDialog(
    onSave: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var isPasswordMode by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PIN / Password সেট করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isPasswordMode,
                        onClick = { isPasswordMode = false; secret = ""; confirmSecret = ""; errorMsg = null },
                        label = { Text("PIN (4-6 সংখ্যা)") }
                    )
                    FilterChip(
                        selected = isPasswordMode,
                        onClick = { isPasswordMode = true; secret = ""; confirmSecret = ""; errorMsg = null },
                        label = { Text("Password") }
                    )
                }
                OutlinedTextField(
                    value = secret,
                    onValueChange = {
                        secret = if (isPasswordMode) it else it.filter { ch -> ch.isDigit() }.take(6)
                        errorMsg = null
                    },
                    label = { Text(if (isPasswordMode) "নতুন Password" else "নতুন PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPasswordMode) KeyboardType.Password else KeyboardType.NumberPassword
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_pin_input")
                )
                OutlinedTextField(
                    value = confirmSecret,
                    onValueChange = {
                        confirmSecret = if (isPasswordMode) it else it.filter { ch -> ch.isDigit() }.take(6)
                        errorMsg = null
                    },
                    label = { Text(if (isPasswordMode) "Password পুনরায় লিখুন" else "PIN পুনরায় লিখুন") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPasswordMode) KeyboardType.Password else KeyboardType.NumberPassword
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_pin_input")
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (secret.length < 4) {
                        errorMsg = "কমপক্ষে ৪ অক্ষর বা সংখ্যা দিন।"
                        return@Button
                    }
                    if (secret != confirmSecret) {
                        errorMsg = "দুটি ইনপুট এক হয়নি।"
                        return@Button
                    }
                    onSave(secret, isPasswordMode)
                },
                modifier = Modifier.testTag("save_pin_dialog_button")
            ) { Text("সেট করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
