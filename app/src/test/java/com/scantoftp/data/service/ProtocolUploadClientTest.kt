package com.scantoftp.data.service

import com.scantoftp.domain.model.FtpSettings
import com.scantoftp.domain.model.RemoteDirectoryListing
import com.scantoftp.domain.model.ScannedReceipt
import com.scantoftp.domain.model.UploadProtocol
import com.scantoftp.domain.model.UploadStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ProtocolUploadClientTest {

    private val ftpUploadClient: FtpUploadClient = mock()
    private val smbUploadClient: SmbUploadClient = mock()
    private lateinit var protocolUploadClient: ProtocolUploadClient

    @Before
    fun setUp() {
        protocolUploadClient = ProtocolUploadClient(ftpUploadClient, smbUploadClient)
    }

    // --- testConnection Tests ---

    @Test
    fun `testConnection routes to FtpUploadClient when protocol is Ftp`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftp)
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.testConnection(settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.testConnection(settings)

        verify(ftpUploadClient).testConnection(settings)
        assertEquals(expectedResult, result)
    }

    @Test
    fun `testConnection routes to FtpUploadClient when protocol is Ftps`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftps)
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.testConnection(settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.testConnection(settings)

        verify(ftpUploadClient).testConnection(settings)
        assertEquals(expectedResult, result)
    }

    @Test
    fun `testConnection routes to SmbUploadClient when protocol is Smb`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Smb)
        val expectedResult = Result.success(Unit)
        whenever(smbUploadClient.testConnection(settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.testConnection(settings)

        verify(smbUploadClient).testConnection(settings)
        assertEquals(expectedResult, result)
    }

    // --- upload Tests ---

    @Test
    fun `upload routes to FtpUploadClient when protocol is Ftp`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftp)
        val receipt = dummyReceipt()
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.upload(receipt, settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.upload(receipt, settings)

        verify(ftpUploadClient).upload(receipt, settings)
        assertEquals(expectedResult, result)
    }

    @Test
    fun `upload routes to FtpUploadClient when protocol is Ftps`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftps)
        val receipt = dummyReceipt()
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.upload(receipt, settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.upload(receipt, settings)

        verify(ftpUploadClient).upload(receipt, settings)
        assertEquals(expectedResult, result)
    }

    @Test
    fun `upload routes to SmbUploadClient when protocol is Smb`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Smb)
        val receipt = dummyReceipt()
        val expectedResult = Result.failure<Unit>(Exception("SMB Upload Error"))
        whenever(smbUploadClient.upload(receipt, settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.upload(receipt, settings)

        verify(smbUploadClient).upload(receipt, settings)
        assertEquals(expectedResult, result)
    }

    // --- browseDirectories Tests ---

    @Test
    fun `browseDirectories routes to FtpUploadClient when protocol is Ftp`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftp)
        val path = "/some/path"
        val expectedResult = Result.success(RemoteDirectoryListing(path, emptyList()))
        whenever(ftpUploadClient.browseDirectories(settings, path)).thenReturn(expectedResult)

        val result = protocolUploadClient.browseDirectories(settings, path)

        verify(ftpUploadClient).browseDirectories(settings, path)
        assertEquals(expectedResult, result)
    }

    @Test
    fun `browseDirectories routes to FtpUploadClient when protocol is Ftps`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftps)
        val path = "/ftps/path"
        val expectedResult = Result.success(RemoteDirectoryListing(path, emptyList()))
        whenever(ftpUploadClient.browseDirectories(settings, path)).thenReturn(expectedResult)

        val result = protocolUploadClient.browseDirectories(settings, path)

        verify(ftpUploadClient).browseDirectories(settings, path)
        assertEquals(expectedResult, result)
    }

    @Test
    fun `browseDirectories routes to SmbUploadClient when protocol is Smb`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Smb)
        val path = "\\smb\\path"
        val expectedResult = Result.failure<RemoteDirectoryListing>(Exception("SMB Browse Error"))
        whenever(smbUploadClient.browseDirectories(settings, path)).thenReturn(expectedResult)

        val result = protocolUploadClient.browseDirectories(settings, path)

        verify(smbUploadClient).browseDirectories(settings, path)
        assertEquals(expectedResult, result)
    }

    private fun dummyReceipt() = ScannedReceipt(
        id = 1L,
        localPath = "local/path.jpg",
        processedPath = "processed/path.jpg",
        fileName = "receipt.jpg",
        vendor = "Test Vendor",
        amount = "10.00",
        receiptDate = "2023-10-27",
        createdAt = 123456789L,
        status = UploadStatus.Pending
    )
}
