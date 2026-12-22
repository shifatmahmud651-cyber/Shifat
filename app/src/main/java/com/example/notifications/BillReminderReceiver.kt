package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.BillCollectDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.util.DateMoneyUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BillReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = BillCollectDatabase.getInstance(appContext)
                val prefs = AppPreferencesRepository(appContext).getPreferencesOnce()

                when (action) {
                    BillReminderScheduler.ACTION_DAY_BEFORE -> {
                        if (prefs.notifyDayBefore) {
                            val customerId = intent.getLongExtra(BillReminderScheduler.EXTRA_CUSTOMER_ID, -1L)
                            val expectedDue = intent.getLongExtra(BillReminderScheduler.EXTRA_DUE_DATE_MILLIS, 0L)
                            val customer = db.customerDao().getCustomerById(customerId)
                            if (customer != null && (expectedDue == 0L || DateMoneyUtils.dateKey(customer.nextDueDateMillis) == DateMoneyUtils.dateKey(expectedDue))) {
                                BillReminderScheduler.showCustomerReminderNotification(
                                    context = appContext,
                                    customer = customer,
                                    kindLabel = "আগামীকাল এই গ্রাহকের মাসিক বিল আদায়ের নির্ধারিত তারিখ।"
                                )
                            }
                        }
                    }

                    BillReminderScheduler.ACTION_ON_DUE_DAY -> {
                        if (prefs.notifyOnDueDay) {
                            val customerId = intent.getLongExtra(BillReminderScheduler.EXTRA_CUSTOMER_ID, -1L)
                            val expectedDue = intent.getLongExtra(BillReminderScheduler.EXTRA_DUE_DATE_MILLIS, 0L)
                            val customer = db.customerDao().getCustomerById(customerId)
                            if (customer != null && (expectedDue == 0L || DateMoneyUtils.dateKey(customer.nextDueDateMillis) == DateMoneyUtils.dateKey(expectedDue))) {
                                BillReminderScheduler.showCustomerReminderNotification(
                                    context = appContext,
                                    customer = customer,
                                    kindLabel = "আজ এই গ্রাহকের মাসিক বিল আদায়ের নির্ধারিত দিন।"
                                )
                            }
                        }
                    }

                    BillReminderScheduler.ACTION_OVERDUE_DAILY -> {
                        if (prefs.notifyOverdueDaily) {
                            val todayStart = DateMoneyUtils.startOfDayMillis()
                            val customers = db.customerDao().getAllCustomersOnce()
                            val overdue = customers.filter { it.nextDueDateMillis < todayStart }
                            overdue.take(15).forEach { customer ->
                                BillReminderScheduler.showCustomerReminderNotification(
                                    context = appContext,
                                    customer = customer,
                                    kindLabel = "বকেয়া বিল! নির্ধারিত তারিখে বিল আদায় হয়নি, দ্রুত সংগ্রহ করুন।"
                                )
                            }
                            BillReminderScheduler.scheduleDailyOverdueCheck(appContext, prefs)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
