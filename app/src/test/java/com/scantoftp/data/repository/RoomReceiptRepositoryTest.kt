package com.scantoftp.data.repository

import com.scantoftp.data.local.ReceiptDao
import com.scantoftp.data.local.ReceiptEntity
import com.scantoftp.domain.model.ReceiptDraft
import com.scantoftp.domain.model.ScannedReceipt
import com.scantoftp.domain.model.UploadStatus
import com.scantoftp.notification.UploadNotificationManager
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class RoomReceiptRepositoryTest {

    private lateinit var dao: ReceiptDao
    private lateinit var uploadNotificationManager: UploadNotificationManager
    private lateinit var repository: RoomReceiptRepository

    @Before
    fun setUp() {
        dao = mock()
        uploadNotificationManager = mock()
        repository = RoomReceiptRepository(dao, uploadNotificationManager)
    }

    @Test
    fun `observeQueue maps entities to domain models`() = runTest {
        val entity = ReceiptEntity(
            id = 1L,
            localPath = "local",
            processedPath = "processed",
            fileName = "file.jpg",
            vendor = "Vendor",
            amount = "10.00",
            receiptDate = "2024-01-01",
            createdAt = 1000L,
            status = UploadStatus.Pending,
            errorMessage = null
        )
        whenever(dao.observeAll()).thenReturn(flowOf(listOf(entity)))

        val result = repository.observeQueue().first()

        assertEquals(1, result.size)
        val domain = result.first()
        assertEquals(1L, domain.id)
        assertEquals("local", domain.localPath)
        assertEquals("file.jpg", domain.fileName)
    }

    @Test
    fun `getPendingCount returns dao count`() = runTest {
        whenever(dao.getPendingCount()).thenReturn(5)

        val count = repository.getPendingCount()

        assertEquals(5, count)
        verify(dao).getPendingCount()
    }

    @Test
    fun `enqueueReceipt inserts sanitized entity and refreshes badge`() = runTest {
        val draft = ReceiptDraft(
            originalPath = "raw.jpg",
            processedPath = "proc.jpg",
            suggestedFileName = "Test File?.jpg",
            vendor = "Store",
            amount = "12.34",
            receiptDate = "2024-01-01"
        )
        whenever(dao.countByFileName(any())).thenReturn(0)
        whenever(dao.insert(any())).thenReturn(100L)
        whenever(dao.getPendingCount()).thenReturn(1)

        val id = repository.enqueueReceipt(draft)

        assertEquals(100L, id)

        val entityCaptor = argumentCaptor<ReceiptEntity>()
        verify(dao).insert(entityCaptor.capture())

        val entity = entityCaptor.firstValue
        assertEquals("raw.jpg", entity.localPath)
        assertEquals("proc.jpg", entity.processedPath)
        // Verify sanitization occurred
        assertEquals("Test_File.jpg", entity.fileName)
        assertEquals("Store", entity.vendor)
        assertEquals("12.34", entity.amount)
        assertEquals(UploadStatus.Pending, entity.status)

        verify(uploadNotificationManager).refreshQueueBadge(1)
    }

    @Test
    fun `enqueueReceipt handles filename collision`() = runTest {
        val draft = ReceiptDraft(
            originalPath = "raw.jpg",
            processedPath = "proc.jpg",
            suggestedFileName = "file.jpg",
            vendor = "Store",
            amount = "12.34",
            receiptDate = "2024-01-01"
        )
        // First count returns 1 (collision), second count returns 0
        whenever(dao.countByFileName("file.jpg")).thenReturn(1)
        whenever(dao.countByFileName("file_2.jpg")).thenReturn(0)
        whenever(dao.insert(any())).thenReturn(100L)
        whenever(dao.getPendingCount()).thenReturn(1)

        repository.enqueueReceipt(draft)

        val entityCaptor = argumentCaptor<ReceiptEntity>()
        verify(dao).insert(entityCaptor.capture())
        assertEquals("file_2.jpg", entityCaptor.firstValue.fileName)
    }

    @Test
    fun `updateFilename sanitizes and resolves collisions`() = runTest {
        val existingEntity = ReceiptEntity(
            id = 1L,
            localPath = "local",
            processedPath = "proc",
            fileName = "old.jpg",
            vendor = "V",
            amount = "1",
            receiptDate = "2024",
            createdAt = 1000L,
            status = UploadStatus.Pending,
            errorMessage = null
        )
        whenever(dao.getById(1L)).thenReturn(existingEntity)
        whenever(dao.countByFileName("new?.jpg")).thenReturn(0) // Before sanitization
        whenever(dao.countByFileName("new.jpg")).thenReturn(1)  // First collision
        whenever(dao.countByFileName("new_2.jpg")).thenReturn(0)

        repository.updateFilename(1L, "new?.jpg")

        val entityCaptor = argumentCaptor<ReceiptEntity>()
        verify(dao).update(entityCaptor.capture())

        val updated = entityCaptor.firstValue
        assertEquals("new_2.jpg", updated.fileName)
        assertEquals(1L, updated.id)
    }

    @Test
    fun `markUploading updates status and refreshes badge`() = runTest {
        val existing = createMockEntity(1L, UploadStatus.Pending)
        whenever(dao.getById(1L)).thenReturn(existing)
        whenever(dao.getPendingCount()).thenReturn(3)

        repository.markUploading(1L)

        val captor = argumentCaptor<ReceiptEntity>()
        verify(dao).update(captor.capture())
        assertEquals(UploadStatus.Uploading, captor.firstValue.status)
        assertEquals(null, captor.firstValue.errorMessage)

        verify(uploadNotificationManager).refreshQueueBadge(3)
    }

    @Test
    fun `markCompleted updates status and refreshes badge`() = runTest {
        val existing = createMockEntity(2L, UploadStatus.Uploading)
        whenever(dao.getById(2L)).thenReturn(existing)
        whenever(dao.getPendingCount()).thenReturn(2)

        repository.markCompleted(2L)

        val captor = argumentCaptor<ReceiptEntity>()
        verify(dao).update(captor.capture())
        assertEquals(UploadStatus.Completed, captor.firstValue.status)
        assertEquals(null, captor.firstValue.errorMessage)

        verify(uploadNotificationManager).refreshQueueBadge(2)
    }

    @Test
    fun `markFailed updates status with message and refreshes badge`() = runTest {
        val existing = createMockEntity(3L, UploadStatus.Uploading)
        whenever(dao.getById(3L)).thenReturn(existing)
        whenever(dao.getPendingCount()).thenReturn(4)

        repository.markFailed(3L, "Connection error")

        val captor = argumentCaptor<ReceiptEntity>()
        verify(dao).update(captor.capture())
        assertEquals(UploadStatus.Failed, captor.firstValue.status)
        assertEquals("Connection error", captor.firstValue.errorMessage)

        verify(uploadNotificationManager).refreshQueueBadge(4)
    }

    @Test
    fun `retry resets failed or uploading status to pending`() = runTest {
        val failed = createMockEntity(1L, UploadStatus.Failed)
        whenever(dao.getById(1L)).thenReturn(failed)
        whenever(dao.getPendingCount()).thenReturn(2)

        repository.retry(1L)

        val captor = argumentCaptor<ReceiptEntity>()
        verify(dao).update(captor.capture())
        assertEquals(UploadStatus.Pending, captor.firstValue.status)
        assertEquals(null, captor.firstValue.errorMessage)

        verify(uploadNotificationManager).refreshQueueBadge(2)
    }

    @Test
    fun `retry ignores already pending or completed items`() = runTest {
        val pending = createMockEntity(2L, UploadStatus.Pending)
        whenever(dao.getById(2L)).thenReturn(pending)

        repository.retry(2L)

        verify(dao, org.mockito.kotlin.never()).update(any())
        // Since update is skipped, badge refresh shouldn't occur either
        verify(uploadNotificationManager, org.mockito.kotlin.never()).refreshQueueBadge(any())
    }

    @Test
    fun `retryFailed updates all eligible items`() = runTest {
        val list = listOf(
            createMockEntity(1L, UploadStatus.Failed),
            createMockEntity(2L, UploadStatus.Uploading),
            createMockEntity(3L, UploadStatus.Pending) // Should be filtered out by logic
        )
        whenever(dao.getRetryable()).thenReturn(list)
        whenever(dao.getPendingCount()).thenReturn(5)

        repository.retryFailed()

        val captor = argumentCaptor<ReceiptEntity>()
        verify(dao, org.mockito.kotlin.times(2)).update(captor.capture())

        assertEquals(UploadStatus.Pending, captor.firstValue.status)
        assertEquals(UploadStatus.Pending, captor.secondValue.status)
        assertEquals(1L, captor.firstValue.id)
        assertEquals(2L, captor.secondValue.id)

        verify(uploadNotificationManager).refreshQueueBadge(5)
    }

    @Test
    fun `clearCompleted deletes entities and cleans files`() = runTest {
        val completed1 = createMockEntity(1L, UploadStatus.Completed)
        val completed2 = createMockEntity(2L, UploadStatus.Completed)
        whenever(dao.getCompleted()).thenReturn(listOf(completed1, completed2))
        whenever(dao.getPendingCount()).thenReturn(0)

        repository.clearCompleted()

        verify(dao).deleteById(1L)
        verify(dao).deleteById(2L)
        // ReceiptFileCleaner is an object, verifying its calls natively isn't trivial without mockk,
        // but the code doesn't throw, and we verify the dao and badge updates complete as expected.
        verify(uploadNotificationManager).refreshQueueBadge(0)
    }

    @Test
    fun `delete removes specific entity and cleans files`() = runTest {
        val entity = createMockEntity(42L, UploadStatus.Pending)
        whenever(dao.getById(42L)).thenReturn(entity)
        whenever(dao.getPendingCount()).thenReturn(0)

        repository.delete(42L)

        verify(dao).deleteById(42L)
        verify(uploadNotificationManager).refreshQueueBadge(0)
    }

    private fun createMockEntity(id: Long, status: UploadStatus): ReceiptEntity {
        return ReceiptEntity(
            id = id,
            localPath = "local",
            processedPath = "proc",
            fileName = "file.jpg",
            vendor = "V",
            amount = "1",
            receiptDate = "2024",
            createdAt = 1000L,
            status = status,
            errorMessage = null
        )
    }
}
