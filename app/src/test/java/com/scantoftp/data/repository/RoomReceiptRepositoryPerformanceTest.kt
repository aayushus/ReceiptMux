package com.scantoftp.data.repository

import com.scantoftp.data.local.ReceiptDao
import com.scantoftp.data.local.ReceiptEntity
import com.scantoftp.domain.model.UploadStatus
import com.scantoftp.notification.UploadNotificationManager
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import kotlin.system.measureNanoTime

class RoomReceiptRepositoryPerformanceTest {

    @Test
    fun `benchmark N+1 vs batch update overhead`() = runBlocking {
        val simulatedDelayMs = 2L // Simulate DB I/O delay

        // Setup 100 receipts
        val receipts = (1..100).map {
            ReceiptEntity(
                id = it.toLong(),
                localPath = "local/$it",
                processedPath = "processed/$it",
                fileName = "file$it.jpg",
                vendor = "vendor",
                amount = "10.00",
                receiptDate = "today",
                createdAt = 1234L,
                status = UploadStatus.Failed, // This makes it retryable and requires update
                errorMessage = "error",
            )
        }

        // Mock DAO that simulates N+1 behavior vs batch update behavior
        val mockDao = mock<ReceiptDao>()
        whenever(mockDao.getRetryable()).thenReturn(receipts)
        whenever(mockDao.getPendingCount()).thenReturn(0)

        // Mock for N+1 scenario
        whenever(mockDao.update(org.mockito.kotlin.any())).thenAnswer {
            Thread.sleep(simulatedDelayMs)
            null
        }

        // Mock for Batch scenario
        whenever(mockDao.updateAll(org.mockito.kotlin.any())).thenAnswer {
            Thread.sleep(simulatedDelayMs)
            null
        }

        val notificationManager = mock<UploadNotificationManager>()

        // --- 1. Measure Old (N+1) Behavior ---
        // We will simulate the old behavior locally since we modified the actual repository.
        val oldBehaviorNPlusOne = suspend {
            val retryable = mockDao.getRetryable()
            retryable
                .filter { it.status == UploadStatus.Failed || it.status == UploadStatus.Uploading }
                .forEach {
                    mockDao.update(it.copy(status = UploadStatus.Pending, errorMessage = null))
                }
        }

        val timeOldNs = measureNanoTime {
            oldBehaviorNPlusOne()
        }

        // --- 2. Measure New (Batch) Behavior ---
        val repository = RoomReceiptRepository(mockDao, notificationManager)

        val timeNewNs = measureNanoTime {
            repository.retryFailed()
        }

        println("Performance Baseline (N+1, 100 items): ${timeOldNs / 1_000_000} ms")
        println("Performance New (Batch, 100 items): ${timeNewNs / 1_000_000} ms")
        println("Improvement: ${(timeOldNs - timeNewNs) / 1_000_000} ms")

        assert(timeNewNs < timeOldNs) { "New behavior should be faster than N+1" }
    }
}
