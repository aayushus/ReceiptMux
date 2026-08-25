package com.scantoftp.ui.viewmodel

import com.scantoftp.domain.model.ScannedReceipt
import com.scantoftp.domain.model.UploadStatus
import com.scantoftp.domain.repository.ReceiptRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val receiptRepository: ReceiptRepository = mock()
    private val queueFlow = MutableStateFlow<List<ScannedReceipt>>(emptyList())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        whenever(receiptRepository.observeQueue()).thenReturn(queueFlow)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial pendingUploadCount is 0`() = runTest {
        val viewModel = AppViewModel(receiptRepository)
        val collectJob = launch { viewModel.pendingUploadCount.collect {} }

        advanceUntilIdle()

        assertEquals(0, viewModel.pendingUploadCount.value)

        collectJob.cancel()
    }

    @Test
    fun `pendingUploadCount correctly counts Pending and Uploading statuses`() = runTest {
        val viewModel = AppViewModel(receiptRepository)
        val collectJob = launch { viewModel.pendingUploadCount.collect {} }

        val receipts = listOf(
            createReceipt(1, UploadStatus.Pending),
            createReceipt(2, UploadStatus.Uploading),
            createReceipt(3, UploadStatus.Failed),
            createReceipt(4, UploadStatus.Completed),
            createReceipt(5, UploadStatus.Pending)
        )
        queueFlow.value = receipts

        advanceUntilIdle()

        // 2 Pending + 1 Uploading = 3
        assertEquals(3, viewModel.pendingUploadCount.value)

        collectJob.cancel()
    }

    private fun createReceipt(id: Long, status: UploadStatus): ScannedReceipt {
        return ScannedReceipt(
            id = id,
            localPath = "local/path/$id",
            processedPath = "processed/path/$id",
            fileName = "receipt_$id.jpg",
            vendor = "Vendor",
            amount = "10.00",
            receiptDate = "2023-01-01",
            createdAt = 123456789L,
            status = status
        )
    }
}
