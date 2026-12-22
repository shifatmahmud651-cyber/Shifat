package com.example

import android.app.Application
import com.example.data.local.BillCollectDatabase
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.BillCollectRepository
import com.example.notifications.BillReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BillCollectApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: BillCollectDatabase
        private set
    lateinit var repository: BillCollectRepository
        private set
    lateinit var preferencesRepository: AppPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = BillCollectDatabase.getInstance(this)
        repository = BillCollectRepository(this, database)
        preferencesRepository = AppPreferencesRepository(this)
        BillReminderScheduler.ensureNotificationChannel(this)

        applicationScope.launch {
            val prefs = preferencesRepository.getPreferencesOnce()
            repository.rescheduleAllReminders(prefs)
        }
    }
}
