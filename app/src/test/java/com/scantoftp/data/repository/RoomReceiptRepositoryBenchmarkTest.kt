package com.scantoftp.data.repository

import com.scantoftp.data.local.ReceiptDao
import com.scantoftp.data.local.ReceiptEntity
import com.scantoftp.domain.model.UploadStatus
import com.scantoftp.notification.UploadNotificationManager
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import kotlin.system.measureTimeMillis

class RoomReceiptRepositoryBenchmarkTest {

    private lateinit var dao: ReceiptDao
    private lateinit var uploadNotificationManager: UploadNotificationManager
    private lateinit var repository: RoomReceiptRepository

    @Before
    fun setup() {
        dao = mock()
        uploadNotificationManager = mock()
        repository = RoomReceiptRepository(dao, uploadNotificationManager)
    }

    @Test
    fun benchmarkClearCompleted() = runTest {
        val numItems = 100000 // Increase items
        val items = (1..numItems).map {
            ReceiptEntity(
                id = it.toLong(),
                localPath = "local$it",
                processedPath = "processed$it",
                fileName = "file$it",
                vendor = "vendor",
                amount = "10.0",
                receiptDate = "1000",
                createdAt = 1000L,
                status = UploadStatus.Completed,
                errorMessage = null
            )
        }

        whenever(dao.getCompleted()).thenReturn(items)
        whenever(dao.getPendingCount()).thenReturn(0)

        // Warm up
        repository.clearCompleted()

        // Measure
        val time = measureTimeMillis {
            repository.clearCompleted()
        }
        println("CLEAR_COMPLETED_TIME: clearCompleted took $time ms for $numItems items")
    }
}
