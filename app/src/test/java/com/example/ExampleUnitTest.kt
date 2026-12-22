package com.example

import com.example.util.DateMoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun nextDueDate_dec21_givesJan20() {
        val dec21 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val nextDue = DateMoneyUtils.computeNextDueDateMillis(dec21)
        assertEquals("2027-01-20", DateMoneyUtils.dateKey(nextDue))
        assertEquals("20 জানুয়ারি 2027", DateMoneyUtils.formatBanglaDate(nextDue))
    }

    @Test
    fun nextDueDate_dec10_givesJan09() {
        val dec10 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 10, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val nextDue = DateMoneyUtils.computeNextDueDateMillis(dec10)
        assertEquals("2027-01-09", DateMoneyUtils.dateKey(nextDue))
    }

    @Test
    fun nextDueDate_jan05_givesFeb04() {
        val jan05 = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 5, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val nextDue = DateMoneyUtils.computeNextDueDateMillis(jan05)
        assertEquals("2027-02-04", DateMoneyUtils.dateKey(nextDue))
    }

    @Test
    fun customerCodeNormalization_alwaysUsesDIPrefix() {
        assertEquals("DI 101", DateMoneyUtils.normalizeCustomerCode("101"))
        assertEquals("DI 102", DateMoneyUtils.normalizeCustomerCode("DI 102"))
        assertEquals("DI 103", DateMoneyUtils.normalizeCustomerCode("di103"))
        assertEquals("104", DateMoneyUtils.extractCodeSuffix("DI 104"))
    }

    @Test
    fun pinHash_saltedVerificationMatches() {
        val salt = DateMoneyUtils.generateSalt()
        val hash = DateMoneyUtils.hashSecret("2580", salt)
        assertEquals(hash, DateMoneyUtils.hashSecret("2580", salt))
        assertNotEquals(hash, DateMoneyUtils.hashSecret("1234", salt))
    }
}
