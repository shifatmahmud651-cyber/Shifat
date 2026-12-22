package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.BillPaymentEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerHistoryEntity
import com.example.data.local.ExpenseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val customers: List<CustomerEntity>,
    val payments: List<BillPaymentEntity>,
    val expenses: List<ExpenseEntity>,
    val history: List<CustomerHistoryEntity>
)

object BackupManager {
    private const val BACKUP_VERSION = 1

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        payload: BackupPayload
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("app", "Bill Collect")
                put("version", BACKUP_VERSION)
                put("exportedAtMillis", System.currentTimeMillis())

                put("customers", JSONArray().apply {
                    payload.customers.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("customerCode", c.customerCode)
                            put("name", c.name)
                            put("address", c.address)
                            put("monthlyBill", c.monthlyBill)
                            put("previousPaid", c.previousPaid)
                            put("nextDueDateMillis", c.nextDueDateMillis)
                            put("lastCollectedDateMillis", c.lastCollectedDateMillis ?: JSONObject.NULL)
                            put("createdAtMillis", c.createdAtMillis)
                            put("updatedAtMillis", c.updatedAtMillis)
                        })
                    }
                })

                put("payments", JSONArray().apply {
                    payload.payments.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("customerId", p.customerId ?: JSONObject.NULL)
                            put("customerCode", p.customerCode)
                            put("customerName", p.customerName)
                            put("address", p.address)
                            put("amount", p.amount)
                            put("collectedAtMillis", p.collectedAtMillis)
                            put("collectedDateKey", p.collectedDateKey)
                            put("billingMonthKey", p.billingMonthKey)
                            put("nextDueDateMillis", p.nextDueDateMillis)
                            put("isDepositedToOffice", p.isDepositedToOffice)
                            put("depositedAmount", p.depositedAmount)
                            put("depositedDateMillis", p.depositedDateMillis ?: JSONObject.NULL)
                            put("depositedDateKey", p.depositedDateKey ?: JSONObject.NULL)
                            put("note", p.note)
                        })
                    }
                })

                put("expenses", JSONArray().apply {
                    payload.expenses.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id)
                            put("title", e.title)
                            put("description", e.description)
                            put("amount", e.amount)
                            put("category", e.category)
                            put("expenseDateMillis", e.expenseDateMillis)
                            put("expenseDateKey", e.expenseDateKey)
                            put("monthKey", e.monthKey)
                            put("createdAtMillis", e.createdAtMillis)
                        })
                    }
                })

                put("history", JSONArray().apply {
                    payload.history.forEach { h ->
                        put(JSONObject().apply {
                            put("id", h.id)
                            put("customerId", h.customerId)
                            put("customerCode", h.customerCode)
                            put("changedBy", h.changedBy)
                            put("changedAtMillis", h.changedAtMillis)
                            put("oldName", h.oldName ?: JSONObject.NULL)
                            put("newName", h.newName ?: JSONObject.NULL)
                            put("oldAddress", h.oldAddress ?: JSONObject.NULL)
                            put("newAddress", h.newAddress ?: JSONObject.NULL)
                            put("oldBill", h.oldBill ?: JSONObject.NULL)
                            put("newBill", h.newBill ?: JSONObject.NULL)
                            put("oldPreviousPaid", h.oldPreviousPaid ?: JSONObject.NULL)
                            put("newPreviousPaid", h.newPreviousPaid ?: JSONObject.NULL)
                            put("oldNextDueDateMillis", h.oldNextDueDateMillis ?: JSONObject.NULL)
                            put("newNextDueDateMillis", h.newNextDueDateMillis ?: JSONObject.NULL)
                            put("summary", h.summary)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("ব্যাকআপ ফাইল তৈরি করা যায়নি।")
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri
    ): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("ব্যাকআপ ফাইল পড়া যায়নি।")

            val root = JSONObject(raw)
            if (root.optString("app") != "Bill Collect") {
                error("এটি সঠিক Bill Collect ব্যাকআপ ফাইল নয়।")
            }

            val customers = mutableListOf<CustomerEntity>()
            val cArr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until cArr.length()) {
                val o = cArr.getJSONObject(i)
                customers.add(
                    CustomerEntity(
                        id = o.optLong("id", 0L),
                        customerCode = o.getString("customerCode"),
                        name = o.getString("name"),
                        address = o.getString("address"),
                        monthlyBill = o.getLong("monthlyBill"),
                        previousPaid = o.optBoolean("previousPaid", false),
                        nextDueDateMillis = o.getLong("nextDueDateMillis"),
                        lastCollectedDateMillis = if (o.isNull("lastCollectedDateMillis")) null else o.optLong("lastCollectedDateMillis"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }

            val payments = mutableListOf<BillPaymentEntity>()
            val pArr = root.optJSONArray("payments") ?: JSONArray()
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                payments.add(
                    BillPaymentEntity(
                        id = o.optLong("id", 0L),
                        customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                        customerCode = o.getString("customerCode"),
                        customerName = o.getString("customerName"),
                        address = o.getString("address"),
                        amount = o.getLong("amount"),
                        collectedAtMillis = o.getLong("collectedAtMillis"),
                        collectedDateKey = o.getString("collectedDateKey"),
                        billingMonthKey = o.getString("billingMonthKey"),
                        nextDueDateMillis = o.getLong("nextDueDateMillis"),
                        isDepositedToOffice = o.optBoolean("isDepositedToOffice", false),
                        depositedAmount = o.optLong("depositedAmount", 0L),
                        depositedDateMillis = if (o.isNull("depositedDateMillis")) null else o.optLong("depositedDateMillis"),
                        depositedDateKey = if (o.isNull("depositedDateKey")) null else o.optString("depositedDateKey"),
                        note = o.optString("note", "")
                    )
                )
            }

            val expenses = mutableListOf<ExpenseEntity>()
            val eArr = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until eArr.length()) {
                val o = eArr.getJSONObject(i)
                expenses.add(
                    ExpenseEntity(
                        id = o.optLong("id", 0L),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        amount = o.getLong("amount"),
                        category = o.getString("category"),
                        expenseDateMillis = o.getLong("expenseDateMillis"),
                        expenseDateKey = o.getString("expenseDateKey"),
                        monthKey = o.getString("monthKey"),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }

            val history = mutableListOf<CustomerHistoryEntity>()
            val hArr = root.optJSONArray("history") ?: JSONArray()
            for (i in 0 until hArr.length()) {
                val o = hArr.getJSONObject(i)
                history.add(
                    CustomerHistoryEntity(
                        id = o.optLong("id", 0L),
                        customerId = o.getLong("customerId"),
                        customerCode = o.getString("customerCode"),
                        changedBy = o.optString("changedBy", "অ্যাডমিন"),
                        changedAtMillis = o.getLong("changedAtMillis"),
                        oldName = if (o.isNull("oldName")) null else o.optString("oldName"),
                        newName = if (o.isNull("newName")) null else o.optString("newName"),
                        oldAddress = if (o.isNull("oldAddress")) null else o.optString("oldAddress"),
                        newAddress = if (o.isNull("newAddress")) null else o.optString("newAddress"),
                        oldBill = if (o.isNull("oldBill")) null else o.optLong("oldBill"),
                        newBill = if (o.isNull("newBill")) null else o.optLong("newBill"),
                        oldPreviousPaid = if (o.isNull("oldPreviousPaid")) null else o.optBoolean("oldPreviousPaid"),
                        newPreviousPaid = if (o.isNull("newPreviousPaid")) null else o.optBoolean("newPreviousPaid"),
                        oldNextDueDateMillis = if (o.isNull("oldNextDueDateMillis")) null else o.optLong("oldNextDueDateMillis"),
                        newNextDueDateMillis = if (o.isNull("newNextDueDateMillis")) null else o.optLong("newNextDueDateMillis"),
                        summary = o.optString("summary", "তথ্য পরিবর্তন করা হয়েছে")
                    )
                )
            }

            BackupPayload(customers, payments, expenses, history)
        }
    }
}
