package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomerEntity::class,
        BillPaymentEntity::class,
        ExpenseEntity::class,
        CustomerHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BillCollectDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun billPaymentDao(): BillPaymentDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun customerHistoryDao(): CustomerHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: BillCollectDatabase? = null

        fun getInstance(context: Context): BillCollectDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillCollectDatabase::class.java,
                    "bill_collect.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
