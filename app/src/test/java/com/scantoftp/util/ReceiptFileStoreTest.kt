package com.scantoftp.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ReceiptFileStoreTest {

    @Test
    fun `createFileNamePrefix formats timestamp correctly for Jan 15`() {
        val calendar = Calendar.getInstance()
        calendar.set(2023, Calendar.JANUARY, 15)
        val timestamp = calendar.timeInMillis

        val result = ReceiptFileStore.createFileNamePrefix(timestamp)

        assertEquals("Jan_15", result)
    }

    @Test
    fun `createFileNamePrefix formats timestamp correctly for Oct 05`() {
        val calendar = Calendar.getInstance()
        calendar.set(2023, Calendar.OCTOBER, 5)
        val timestamp = calendar.timeInMillis

        val result = ReceiptFileStore.createFileNamePrefix(timestamp)

        assertEquals("Oct_05", result)
    }
}
