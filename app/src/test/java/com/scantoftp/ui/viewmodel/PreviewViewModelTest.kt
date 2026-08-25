package com.scantoftp.ui.viewmodel

import com.scantoftp.domain.model.CaptureSession
import com.scantoftp.domain.model.FlashMode
import com.scantoftp.domain.model.FtpSettings
import com.scantoftp.domain.model.ReceiptDraft
import com.scantoftp.domain.model.ScannedReceipt
import com.scantoftp.domain.model.ServerProfile
import com.scantoftp.domain.repository.CaptureSessionRepository
import com.scantoftp.domain.repository.ReceiptRepository
import com.scantoftp.domain.repository.SettingsRepository
import com.scantoftp.worker.UploadWorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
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

@OptIn(ExperimentalCoroutinesApi::class)
class PreviewViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var fakeCaptureSessionRepository: FakeCaptureSessionRepository
    private lateinit var fakeReceiptRepository: FakeReceiptRepository
    private lateinit var fakeSettingsRepository: FakeSettingsRepository
    private lateinit var mockUploadWorkScheduler: UploadWorkScheduler

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeCaptureSessionRepository = FakeCaptureSessionRepository()
        fakeReceiptRepository = FakeReceiptRepository()
        fakeSettingsRepository = FakeSettingsRepository()
        mockUploadWorkScheduler = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial uiState is default when no capture`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )
        val collectJob = launch { viewModel.uiState.collect {} }

        // No capture set initially
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.hasCapture)
        assertFalse(state.isUploading)
        assertNull(state.errorMessage)
        assertTrue(state.setupIssues.isNotEmpty()) // FtpSettings defaults might have setup issues

        collectJob.cancel()
    }

    @Test
    fun `uiState populates correctly when capture is present`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )
        val collectJob = launch { viewModel.uiState.collect {} }

        val capture = CaptureSession(
            originalPath = "original.jpg",
            processedPath = "processed.jpg",
            suggestedFileName = "suggested.jpg",
            vendor = "Vendor",
            amount = "10.00",
            receiptDate = "Mar_29",
            captureTimestamp = 12345L,
            cropConfidence = 0.9f
        )
        fakeCaptureSessionRepository.currentCaptureFlow.value = capture

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.hasCapture)
        assertEquals("original.jpg", state.beforePath)
        assertEquals("processed.jpg", state.afterPath)
        assertEquals("suggested.jpg", state.fileName)
        assertEquals("Vendor", state.vendor)
        assertEquals("10.00", state.amount)
        assertEquals("Mar_29", state.receiptDate)
        assertEquals(0.9f, state.cropConfidence)

        collectJob.cancel()
    }

    @Test
    fun `updateFileName calls captureSessionRepository updateFilename`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )

        viewModel.updateFileName("new_filename.jpg")
        advanceUntilIdle()

        assertEquals("new_filename.jpg", fakeCaptureSessionRepository.updatedFilename)
    }

    @Test
    fun `confirmUpload with setup issues prevents upload and sets error`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )
        val collectJob = launch { viewModel.uiState.collect {} }

        // Set a capture session
        val capture = CaptureSession(
            originalPath = "original.jpg",
            processedPath = "processed.jpg",
            suggestedFileName = "suggested.jpg",
            vendor = "Vendor",
            amount = "10.00",
            receiptDate = "Mar_29",
            captureTimestamp = 12345L,
            cropConfidence = 0.9f
        )
        fakeCaptureSessionRepository.currentCaptureFlow.value = capture

        // Use default FtpSettings which has setup issues (host is blank, etc.)
        fakeSettingsRepository.settingsFlow.value = FtpSettings()

        var completedId: Long? = null
        viewModel.confirmUpload { id -> completedId = id }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.errorMessage?.startsWith("Finish setup before uploading:") == true)
        assertFalse(state.isUploading)
        assertNull(completedId) // Should not be called

        collectJob.cancel()
    }

    @Test
    fun `confirmUpload successfully enqueues receipt, schedules work, clears capture, and calls onComplete`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )
        val collectJob = launch { viewModel.uiState.collect {} }

        // Set a capture session
        val capture = CaptureSession(
            originalPath = "original.jpg",
            processedPath = "processed.jpg",
            suggestedFileName = "suggested.jpg",
            vendor = "Vendor",
            amount = "10.00",
            receiptDate = "Mar_29",
            captureTimestamp = 12345L,
            cropConfidence = 0.9f
        )
        fakeCaptureSessionRepository.currentCaptureFlow.value = capture

        // Use valid FtpSettings (no setup issues)
        fakeSettingsRepository.settingsFlow.value = FtpSettings(
            host = "192.168.1.50",
            username = "admin",
            password = "password",
            remoteDirectory = "/scans"
        )

        var completedId: Long? = null
        viewModel.confirmUpload { id -> completedId = id }

        // Advance time to run the coroutine
        advanceUntilIdle()

        // verify enqueued
        assertEquals(1, fakeReceiptRepository.enqueuedReceipts.size)
        val draft = fakeReceiptRepository.enqueuedReceipts.first()
        assertEquals("original.jpg", draft.originalPath)
        assertEquals("processed.jpg", draft.processedPath)

        // verify upload scheduled
        verify(mockUploadWorkScheduler).enqueueUploadQueue()

        // verify cleared capture
        assertTrue(fakeCaptureSessionRepository.cleared)

        // verify onComplete called
        assertEquals(42L, completedId)

        val state = viewModel.uiState.value
        assertFalse(state.isUploading)
        assertNull(state.errorMessage)

        collectJob.cancel()
    }

    @Test
    fun `confirmUpload failure gracefully sets error state`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )
        val collectJob = launch { viewModel.uiState.collect {} }

        // Set a capture session
        val capture = CaptureSession(
            originalPath = "original.jpg",
            processedPath = "processed.jpg",
            suggestedFileName = "suggested.jpg",
            vendor = "Vendor",
            amount = "10.00",
            receiptDate = "Mar_29",
            captureTimestamp = 12345L,
            cropConfidence = 0.9f
        )
        fakeCaptureSessionRepository.currentCaptureFlow.value = capture

        // Use valid FtpSettings (no setup issues)
        fakeSettingsRepository.settingsFlow.value = FtpSettings(
            host = "192.168.1.50",
            username = "admin",
            password = "password",
            remoteDirectory = "/scans"
        )

        // Set failure in repository
        fakeReceiptRepository.shouldFailEnqueue = true

        var completedId: Long? = null
        viewModel.confirmUpload { id -> completedId = id }

        // Advance time to run the coroutine
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isUploading)
        assertEquals("Test error", state.errorMessage)
        assertNull(completedId) // Should not be called

        collectJob.cancel()
    }

    @Test
    fun `discardCapture calls repository and completes`() = runTest {
        val viewModel = PreviewViewModel(
            fakeCaptureSessionRepository,
            fakeReceiptRepository,
            fakeSettingsRepository,
            mockUploadWorkScheduler
        )

        var completed = false
        viewModel.discardCapture { completed = true }
        advanceUntilIdle()

        assertTrue(fakeCaptureSessionRepository.discarded)
        assertTrue(completed)
    }

    // Fakes
    private class FakeCaptureSessionRepository : CaptureSessionRepository {
        val currentCaptureFlow = MutableStateFlow<CaptureSession?>(null)
        override val currentCapture: StateFlow<CaptureSession?> = currentCaptureFlow

        var updatedFilename: String? = null
        var discarded = false
        var cleared = false

        override suspend fun setCurrentCapture(capture: CaptureSession) {
            currentCaptureFlow.value = capture
        }

        override suspend fun updateFilename(fileName: String) {
            updatedFilename = fileName
        }

        override suspend fun updateProcessedCrop(processedPath: String, cropConfidence: Float) {
        }

        override suspend fun discardCurrentCapture() {
            discarded = true
        }

        override suspend fun clear() {
            cleared = true
            currentCaptureFlow.value = null
        }
    }

    private class FakeReceiptRepository : ReceiptRepository {
        val enqueuedReceipts = mutableListOf<ReceiptDraft>()
        var shouldFailEnqueue = false

        override fun observeQueue(): Flow<List<ScannedReceipt>> = flowOf(emptyList())

        override suspend fun enqueueReceipt(draft: ReceiptDraft): Long {
            if (shouldFailEnqueue) {
                throw Exception("Test error")
            }
            enqueuedReceipts.add(draft)
            return 42L // Return a dummy ID
        }

        override suspend fun updateFilename(receiptId: Long, newFilename: String) {}
        override suspend fun markUploading(receiptId: Long) {}
        override suspend fun markCompleted(receiptId: Long) {}
        override suspend fun markFailed(receiptId: Long, message: String) {}
        override suspend fun retryFailed() {}
        override suspend fun retry(receiptId: Long) {}
        override suspend fun clearCompleted() {}
        override suspend fun delete(receiptId: Long) {}
        override suspend fun getPendingCount(): Int = 0
    }

    private class FakeSettingsRepository : SettingsRepository {
        val settingsFlow = MutableStateFlow(FtpSettings())
        override fun settingsFlow(): Flow<FtpSettings> = settingsFlow
        override fun profilesFlow(): Flow<List<ServerProfile>> = flowOf(emptyList())
        override fun activeProfileIdFlow(): Flow<String?> = flowOf(null)
        override suspend fun upsertProfile(profile: ServerProfile) {}
        override suspend fun deleteProfile(id: String) {}
        override suspend fun setActiveProfile(id: String) {}
        override suspend fun setImageQuality(quality: Int) {}
        override suspend fun setAutoCapture(enabled: Boolean) {}
        override suspend fun setFlashMode(mode: FlashMode) {}
        override suspend fun setOcrRenaming(enabled: Boolean) {}
        override suspend fun setTripSubfolder(path: String) {}
        override suspend fun setUploadOnWifiOnly(enabled: Boolean) {}
    }
}
