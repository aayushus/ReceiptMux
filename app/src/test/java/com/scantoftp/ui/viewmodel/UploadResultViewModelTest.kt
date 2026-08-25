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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class UploadResultViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val repository: ReceiptRepository = mock()
    private val uploadWorkScheduler: UploadWorkScheduler = mock()
    private val queueFlow = MutableStateFlow<List<ScannedReceipt>>(emptyList())
    private val savedStateHandle: SavedStateHandle = mock()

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
    fun `initial states load correctly when a valid receipt ID is provided`() = runTest {
        whenever(savedStateHandle.get<String>(Destination.UploadResult.ARG_RECEIPT_ID)).thenReturn("1")

        val testReceipt = createReceipt(id = 1, status = UploadStatus.Uploading)
        queueFlow.value = listOf(testReceipt)

        val viewModel = UploadResultViewModel(repository, uploadWorkScheduler, savedStateHandle)
        val collectState = launch { viewModel.uiState.collect {} }

        advanceUntilIdle()

        assertEquals(testReceipt, viewModel.uiState.value.receipt)
        assertEquals(UploadStatus.Uploading, viewModel.uiState.value.status)

        collectState.cancel()
    }

    @Test
    fun `initial states load correctly with a default Pending state when no valid receipt ID is present`() = runTest {
        whenever(savedStateHandle.get<String>(Destination.UploadResult.ARG_RECEIPT_ID)).thenReturn(null)

        val viewModel = UploadResultViewModel(repository, uploadWorkScheduler, savedStateHandle)
        val collectState = launch { viewModel.uiState.collect {} }

        advanceUntilIdle()

        assertNull(viewModel.uiState.value.receipt)
        assertEquals(UploadStatus.Pending, viewModel.uiState.value.status)

        collectState.cancel()
    }

    @Test
    fun `state values update dynamically when repository queue changes`() = runTest {
        whenever(savedStateHandle.get<String>(Destination.UploadResult.ARG_RECEIPT_ID)).thenReturn("2")
        val viewModel = UploadResultViewModel(repository, uploadWorkScheduler, savedStateHandle)

        val collectState = launch { viewModel.uiState.collect {} }

        // Initial state
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.receipt)
        assertEquals(UploadStatus.Pending, viewModel.uiState.value.status)

        // Queue updates with our receipt
        val testReceipt = createReceipt(id = 2, status = UploadStatus.Failed)
        queueFlow.value = listOf(testReceipt)
        advanceUntilIdle()

        assertEquals(testReceipt, viewModel.uiState.value.receipt)
        assertEquals(UploadStatus.Failed, viewModel.uiState.value.status)

        // Queue updates receipt to completed
        val completedReceipt = createReceipt(id = 2, status = UploadStatus.Completed)
        queueFlow.value = listOf(completedReceipt)
        advanceUntilIdle()

        assertEquals(completedReceipt, viewModel.uiState.value.receipt)
        assertEquals(UploadStatus.Completed, viewModel.uiState.value.status)

        collectState.cancel()
    }

    @Test
    fun `retry method triggers repository retry and schedules upload work if a valid receipt ID exists`() = runTest {
        whenever(savedStateHandle.get<String>(Destination.UploadResult.ARG_RECEIPT_ID)).thenReturn("42")
        val viewModel = UploadResultViewModel(repository, uploadWorkScheduler, savedStateHandle)

        viewModel.retry()
        advanceUntilIdle()

        verify(repository).retry(42L)
        verify(uploadWorkScheduler).enqueueUploadQueue()
    }

    @Test
    fun `retry method does nothing if the receipt ID is invalid`() = runTest {
        whenever(savedStateHandle.get<String>(Destination.UploadResult.ARG_RECEIPT_ID)).thenReturn(null)
        val viewModel = UploadResultViewModel(repository, uploadWorkScheduler, savedStateHandle)

        viewModel.retry()
        advanceUntilIdle()

        verify(repository, never()).retry(any())
        verifyNoInteractions(uploadWorkScheduler)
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
