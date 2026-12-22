package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

object DateMoneyUtils {
    private val banglaMonths = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    /**
     * Next month minus 1 day rule:
     * 21 Dec 2026 -> 20 Jan 2027
     * 10 Dec -> 9 Jan
     * 5 Jan -> 4 Feb
     */
    fun computeNextDueDateMillis(collectedDateMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = collectedDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
            add(Calendar.DAY_OF_MONTH, -1)
        }.timeInMillis
    }

    fun dayBeforeMillis(dateMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -1)
        }.timeInMillis
    }

    fun addDays(dateMillis: Long, days: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = dateMillis
            add(Calendar.DAY_OF_MONTH, days)
        }.timeInMillis
    }

    fun addMonths(year: Int, monthZeroBased: Int, delta: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun atTimeOfDay(dateMillis: Long, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun dateKey(millis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun monthKey(millis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", y, m)
    }

    fun monthKey(year: Int, monthZeroBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
    }

    fun formatBanglaDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = banglaMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    fun formatBanglaMonth(year: Int, monthZeroBased: Int): String {
        val safeMonth = monthZeroBased.coerceIn(0, 11)
        return "${banglaMonths[safeMonth]} $year"
    }

    fun formatBanglaDateTime(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = banglaMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d %s %d, %02d:%02d %s", day, month, year, hour12, minute, amPm)
    }

    fun formatTime12Hour(hour24: Int, minute: Int): String {
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    fun formatBdt(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "BD"))
        return "৳ ${nf.format(amount)}"
    }

    fun formatTakaPlain(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "BD"))
        return "${nf.format(amount)} টাকা"
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSecret(secret: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$secret".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun normalizeCustomerCode(suffixOrCode: String): String {
        val cleaned = suffixOrCode.trim()
            .removePrefix("DI")
            .removePrefix("di")
            .removePrefix("Di")
            .removePrefix("dI")
            .trim()
            .replace(Regex("\\s+"), " ")
        return if (cleaned.isEmpty()) "" else "DI $cleaned"
    }

    fun extractCodeSuffix(customerCode: String): String {
        return customerCode.trim()
            .removePrefix("DI")
            .removePrefix("di")
            .trim()
    }
}
