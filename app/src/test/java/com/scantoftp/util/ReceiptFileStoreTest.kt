package com.scantoftp.util

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.io.File
import java.util.Calendar

class ReceiptFileStoreTest {

    private lateinit var tempDir: File
    private lateinit var mockContext: Context

    @Before
    fun setup() {
        tempDir = File.createTempFile("test_receipts", "")
        tempDir.delete()
        tempDir.mkdirs()

        mockContext = mock {
            on { filesDir } doReturn tempDir
        }
    }

    @After
    fun teardown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun `createFileNamePrefix formats timestamp correctly`() {
        // Use default timezone and set to noon to avoid any timezone shift edge cases
        val calendar = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.YEAR, 2023)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val timestamp = calendar.timeInMillis
        val expected = "Jan_15"

        val actual = ReceiptFileStore.createFileNamePrefix(timestamp)
        assertEquals(expected, actual)
    }

    @Test
    fun `createRawCaptureFile creates file in raw directory with correct name`() {
        val timestamp = 1678886400000L // arbitrary timestamp
        val expectedFileName = "receipt_$timestamp.jpg"

        val resultFile = ReceiptFileStore.createRawCaptureFile(mockContext, timestamp)

        assertEquals(expectedFileName, resultFile.name)
        assertEquals("raw", resultFile.parentFile?.name)
        assertEquals(tempDir.absolutePath, resultFile.parentFile?.parentFile?.absolutePath)
        assertTrue(resultFile.parentFile?.exists() == true)
    }

    @Test
    fun `createProcessedFile creates file in processed directory with correct name`() {
        val timestamp = 1678886400000L // arbitrary timestamp
        val expectedFileName = "receipt_$timestamp.jpg"

        val resultFile = ReceiptFileStore.createProcessedFile(mockContext, timestamp)

        assertEquals(expectedFileName, resultFile.name)
        assertEquals("processed", resultFile.parentFile?.name)
        assertEquals(tempDir.absolutePath, resultFile.parentFile?.parentFile?.absolutePath)
        assertTrue(resultFile.parentFile?.exists() == true)
    }

}
