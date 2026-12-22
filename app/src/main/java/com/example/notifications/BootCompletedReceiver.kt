package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.BillCollectDatabase
import com.example.data.preferences.AppPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = BillCollectDatabase.getInstance(appContext)
                val prefs = AppPreferencesRepository(appContext).getPreferencesOnce()
                val customers = db.customerDao().getAllCustomersOnce()
                BillReminderScheduler.rescheduleAll(appContext, customers, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
