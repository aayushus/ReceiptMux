package com.scantoftp.worker

import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.scantoftp.domain.model.FtpSettings
import com.scantoftp.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class UploadWorkSchedulerTest {

    @Test
    fun `enqueueUploadQueue uses UNMETERED when wifiOnly is true`() = runTest {
        val workManager = mock<WorkManager>()
        val settingsRepository = mock<SettingsRepository>()
        val settingsFlow = MutableStateFlow(FtpSettings(uploadOnWifiOnly = true))
        whenever(settingsRepository.settingsFlow()).thenReturn(settingsFlow)

        val scheduler = UploadWorkScheduler(workManager, settingsRepository)

        Thread.sleep(100)

        scheduler.enqueueUploadQueue()

        val captor = argumentCaptor<OneTimeWorkRequest>()
        verify(workManager).enqueueUniqueWork(
            eq(UploadWorkScheduler.UNIQUE_WORK_NAME),
            eq(ExistingWorkPolicy.KEEP),
            captor.capture()
        )

        val request = captor.firstValue
        assertEquals(NetworkType.UNMETERED, request.workSpec.constraints.requiredNetworkType)
    }

    @Test
    fun `enqueueUploadQueue uses CONNECTED when wifiOnly is false`() = runTest {
        val workManager = mock<WorkManager>()
        val settingsRepository = mock<SettingsRepository>()
        val settingsFlow = MutableStateFlow(FtpSettings(uploadOnWifiOnly = false))
        whenever(settingsRepository.settingsFlow()).thenReturn(settingsFlow)

        val scheduler = UploadWorkScheduler(workManager, settingsRepository)

        Thread.sleep(100)

        scheduler.enqueueUploadQueue()

        val captor = argumentCaptor<OneTimeWorkRequest>()
        verify(workManager).enqueueUniqueWork(
            eq(UploadWorkScheduler.UNIQUE_WORK_NAME),
            eq(ExistingWorkPolicy.KEEP),
            captor.capture()
        )

        val request = captor.firstValue
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
    }
}
