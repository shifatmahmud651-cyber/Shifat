package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.CustomerEntity
import com.example.data.preferences.AppPreferences
import com.example.util.DateMoneyUtils
import java.util.Calendar

object BillReminderScheduler {
    const val CHANNEL_ID = "bill_collect_reminders"
    const val ACTION_DAY_BEFORE = "com.example.billcollect.ACTION_DAY_BEFORE"
    const val ACTION_ON_DUE_DAY = "com.example.billcollect.ACTION_ON_DUE_DAY"
    const val ACTION_OVERDUE_DAILY = "com.example.billcollect.ACTION_OVERDUE_DAILY"

    const val EXTRA_CUSTOMER_ID = "extra_customer_id"
    const val EXTRA_DUE_DATE_MILLIS = "extra_due_date_millis"

    private const val OVERDUE_ALARM_REQUEST_CODE = 900_001

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "বিল আদায়ের রিমাইন্ডার",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "মাসিক বিল আদায়ের আগে, নির্ধারিত দিনে এবং বকেয়া বিলের নোটিফিকেশন"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleForCustomer(
        context: Context,
        customer: CustomerEntity,
        prefs: AppPreferences
    ) {
        cancelForCustomer(context, customer.id)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()

        if (prefs.notifyDayBefore) {
            val dayBefore = DateMoneyUtils.dayBeforeMillis(customer.nextDueDateMillis)
            val triggerAt = DateMoneyUtils.atTimeOfDay(
                dayBefore,
                prefs.notifyDayBeforeHour,
                prefs.notifyDayBeforeMinute
            )
            if (triggerAt > now + 5_000L) {
                val pending = customerPendingIntent(
                    context = context,
                    customerId = customer.id,
                    dueDateMillis = customer.nextDueDateMillis,
                    action = ACTION_DAY_BEFORE,
                    requestCode = dayBeforeRequestCode(customer.id)
                )
                scheduleAlarmSafely(alarmManager, triggerAt, pending)
            }
        }

        if (prefs.notifyOnDueDay) {
            val triggerAt = DateMoneyUtils.atTimeOfDay(
                customer.nextDueDateMillis,
                prefs.notifyOnDueDayHour,
                prefs.notifyOnDueDayMinute
            )
            if (triggerAt > now + 5_000L) {
                val pending = customerPendingIntent(
                    context = context,
                    customerId = customer.id,
                    dueDateMillis = customer.nextDueDateMillis,
                    action = ACTION_ON_DUE_DAY,
                    requestCode = onDueDayRequestCode(customer.id)
                )
                scheduleAlarmSafely(alarmManager, triggerAt, pending)
            }
        }
    }

    fun cancelForCustomer(context: Context, customerId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val dayBeforeIntent = customerPendingIntent(
            context,
            customerId,
            0L,
            ACTION_DAY_BEFORE,
            dayBeforeRequestCode(customerId)
        )
        val onDueIntent = customerPendingIntent(
            context,
            customerId,
            0L,
            ACTION_ON_DUE_DAY,
            onDueDayRequestCode(customerId)
        )
        alarmManager.cancel(dayBeforeIntent)
        alarmManager.cancel(onDueIntent)
    }

    fun scheduleDailyOverdueCheck(context: Context, prefs: AppPreferences) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = overduePendingIntent(context)
        alarmManager.cancel(pending)

        if (!prefs.notifyOverdueDaily) return

        val now = System.currentTimeMillis()
        var triggerAt = DateMoneyUtils.atTimeOfDay(
            now,
            prefs.notifyOverdueHour,
            prefs.notifyOverdueMinute
        )
        if (triggerAt <= now + 10_000L) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = triggerAt
                add(Calendar.DAY_OF_MONTH, 1)
            }
            triggerAt = cal.timeInMillis
        }
        scheduleAlarmSafely(alarmManager, triggerAt, pending)
    }

    fun rescheduleAll(
        context: Context,
        customers: List<CustomerEntity>,
        prefs: AppPreferences
    ) {
        ensureNotificationChannel(context)
        customers.forEach { customer ->
            scheduleForCustomer(context, customer, prefs)
        }
        scheduleDailyOverdueCheck(context, prefs)
    }

    fun showCustomerReminderNotification(
        context: Context,
        customer: CustomerEntity,
        kindLabel: String = "এই গ্রাহকের মাসিক বিল আদায়ের সময় হয়েছে।"
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val dateText = DateMoneyUtils.formatBanglaDate(customer.nextDueDateMillis)
        val billText = DateMoneyUtils.formatTakaPlain(customer.monthlyBill)
        val body = buildString {
            appendLine("গ্রাহকের নাম: ${customer.name}")
            appendLine("গ্রাহক আইডি: ${customer.customerCode}")
            appendLine("বিলের পরিমাণ: $billText")
            appendLine("বিল আদায়ের তারিখ: $dateText")
            appendLine("ঠিকানা: ${customer.address}")
            append("বার্তা: $kindLabel")
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            (customer.id.toInt() and 0x7FFF) + 50_000,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Bill Collect Reminder")
            .setContentText("${customer.name} (${customer.customerCode}) - $billText")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val notificationId = (customer.id.toInt() and 0x7FFF) + 10_000
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked externally
        }
    }

    fun showTestNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureNotificationChannel(context)
        val sample = CustomerEntity(
            id = 99999L,
            customerCode = "DI 101",
            name = "রহিম উদ্দিন",
            address = "মিয়ার বাজার",
            monthlyBill = 600L,
            previousPaid = false,
            nextDueDateMillis = DateMoneyUtils.computeNextDueDateMillis(System.currentTimeMillis())
        )
        showCustomerReminderNotification(
            context = context,
            customer = sample,
            kindLabel = "এটি একটি টেস্ট নোটিফিকেশন। রিমাইন্ডার সিস্টেম সক্রিয় আছে।"
        )
        return true
    }

    private fun scheduleAlarmSafely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun customerPendingIntent(
        context: Context,
        customerId: Long,
        dueDateMillis: Long,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_CUSTOMER_ID, customerId)
            putExtra(EXTRA_DUE_DATE_MILLIS, dueDateMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun overduePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            action = ACTION_OVERDUE_DAILY
        }
        return PendingIntent.getBroadcast(
            context,
            OVERDUE_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun dayBeforeRequestCode(customerId: Long): Int = (customerId.toInt() and 0x7FFF) + 100_000
    private fun onDueDayRequestCode(customerId: Long): Int = (customerId.toInt() and 0x7FFF) + 200_000
}
