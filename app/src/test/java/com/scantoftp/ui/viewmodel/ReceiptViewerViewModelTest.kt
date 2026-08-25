package com.scantoftp.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.scantoftp.domain.model.ScannedReceipt
import com.scantoftp.domain.model.UploadStatus
import com.scantoftp.domain.repository.ReceiptRepository
import com.scantoftp.ui.navigation.Destination
import com.scantoftp.worker.UploadWorkScheduler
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiptViewerViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val repository: ReceiptRepository = mock()
    private val uploadWorkScheduler: UploadWorkScheduler = mock()
    private val queueFlow = MutableStateFlow<List<ScannedReceipt>>(emptyList())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        whenever(repository.observeQueue()).thenReturn(queueFlow)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state returns correct receipt when receiptId is valid`() = runTest {
        val testReceipt = createReceipt(id = 42, status = UploadStatus.Failed)
        queueFlow.value = listOf(
            createReceipt(id = 1, status = UploadStatus.Completed),
            testReceipt
        )

        val savedStateHandle = SavedStateHandle(mapOf(Destination.ReceiptViewer.ARG_RECEIPT_ID to "42"))
        val viewModel = ReceiptViewerViewModel(repository, uploadWorkScheduler, savedStateHandle)

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.loaded)
        assertEquals(testReceipt, viewModel.uiState.value.receipt)

        collectJob.cancel()
    }

    @Test
    fun `initial state returns null when receiptId is invalid`() = runTest {
        queueFlow.value = listOf(
            createReceipt(id = 1, status = UploadStatus.Completed)
        )

        val savedStateHandle = SavedStateHandle(mapOf(Destination.ReceiptViewer.ARG_RECEIPT_ID to "invalid"))
        val viewModel = ReceiptViewerViewModel(repository, uploadWorkScheduler, savedStateHandle)

        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.loaded)
        assertNull(viewModel.uiState.value.receipt)

        collectJob.cancel()
    }

    @Test
    fun `retry triggers repository retry and schedules work for valid receiptId`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Destination.ReceiptViewer.ARG_RECEIPT_ID to "42"))
        val viewModel = ReceiptViewerViewModel(repository, uploadWorkScheduler, savedStateHandle)

        viewModel.retry()
        advanceUntilIdle()

        verify(repository).retry(42L)
        verify(uploadWorkScheduler).enqueueUploadQueue()
    }

    @Test
    fun `retry does nothing for invalid receiptId`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Destination.ReceiptViewer.ARG_RECEIPT_ID to "invalid"))
        val viewModel = ReceiptViewerViewModel(repository, uploadWorkScheduler, savedStateHandle)

        viewModel.retry()
        advanceUntilIdle()

        verify(repository).observeQueue()
        org.mockito.kotlin.verifyNoMoreInteractions(repository)
        verifyNoInteractions(uploadWorkScheduler)
    }

    @Test
    fun `delete triggers repository delete and calls callback for valid receiptId`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Destination.ReceiptViewer.ARG_RECEIPT_ID to "42"))
        val viewModel = ReceiptViewerViewModel(repository, uploadWorkScheduler, savedStateHandle)

        var callbackCalled = false
        viewModel.delete { callbackCalled = true }
        advanceUntilIdle()

        verify(repository).delete(42L)
        assertTrue(callbackCalled)
    }

    @Test
    fun `delete does nothing for invalid receiptId`() = runTest {
        val savedStateHandle = SavedStateHandle(mapOf(Destination.ReceiptViewer.ARG_RECEIPT_ID to "invalid"))
        val viewModel = ReceiptViewerViewModel(repository, uploadWorkScheduler, savedStateHandle)

        var callbackCalled = false
        viewModel.delete { callbackCalled = true }
        advanceUntilIdle()

        verify(repository).observeQueue()
        org.mockito.kotlin.verifyNoMoreInteractions(repository)
        assertFalse(callbackCalled)
    }

    private fun createReceipt(id: Long, status: UploadStatus): ScannedReceipt {
        return ScannedReceipt(
            id = id,
            localPath = "local/path/$id",
            processedPath = "processed/path/$id",
            fileName = "receipt_$id.jpg",
            vendor = "Vendor $id",
            amount = "10.00",
            receiptDate = "2026-06-19",
            createdAt = System.currentTimeMillis(),
            status = status
        )
    }
}
