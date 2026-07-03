package com.scantoftp.data.service

import com.scantoftp.domain.model.FtpSettings
import com.scantoftp.domain.model.RemoteDirectoryListing
import com.scantoftp.domain.model.ScannedReceipt
import com.scantoftp.domain.model.UploadProtocol
import com.scantoftp.domain.model.UploadStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.mockito.kotlin.verify

class ProtocolUploadClientTest {

    private lateinit var ftpUploadClient: FtpUploadClient
    private lateinit var smbUploadClient: SmbUploadClient
    private lateinit var protocolUploadClient: ProtocolUploadClient

    @Before
    fun setUp() {
        ftpUploadClient = mock()
        smbUploadClient = mock()
        protocolUploadClient = ProtocolUploadClient(ftpUploadClient, smbUploadClient)
    }

    @Test
    fun `testConnection routes to FtpUploadClient when protocol is Ftp`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftp)
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.testConnection(settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.testConnection(settings)

        assertEquals(expectedResult, result)
        verify(ftpUploadClient).testConnection(settings)
    }

    @Test
    fun `testConnection routes to FtpUploadClient when protocol is Ftps`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftps)
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.testConnection(settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.testConnection(settings)

        assertEquals(expectedResult, result)
        verify(ftpUploadClient).testConnection(settings)
    }

    @Test
    fun `testConnection routes to SmbUploadClient when protocol is Smb`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Smb)
        val expectedResult = Result.success(Unit)
        whenever(smbUploadClient.testConnection(settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.testConnection(settings)

        assertEquals(expectedResult, result)
        verify(smbUploadClient).testConnection(settings)
    }

    @Test
    fun `upload routes to FtpUploadClient when protocol is Ftp`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftp)
        val receipt = ScannedReceipt(
            localPath = "local",
            processedPath = "processed",
            fileName = "file.jpg",
            vendor = "vendor",
            amount = "1.00",
            receiptDate = "date",
            createdAt = 0L,
            status = UploadStatus.Pending
        )
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.upload(receipt, settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.upload(receipt, settings)

        assertEquals(expectedResult, result)
        verify(ftpUploadClient).upload(receipt, settings)
    }

    @Test
    fun `upload routes to FtpUploadClient when protocol is Ftps`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftps)
        val receipt = ScannedReceipt(
            localPath = "local",
            processedPath = "processed",
            fileName = "file.jpg",
            vendor = "vendor",
            amount = "1.00",
            receiptDate = "date",
            createdAt = 0L,
            status = UploadStatus.Pending
        )
        val expectedResult = Result.success(Unit)
        whenever(ftpUploadClient.upload(receipt, settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.upload(receipt, settings)

        assertEquals(expectedResult, result)
        verify(ftpUploadClient).upload(receipt, settings)
    }

    @Test
    fun `upload routes to SmbUploadClient when protocol is Smb`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Smb)
        val receipt = ScannedReceipt(
            localPath = "local",
            processedPath = "processed",
            fileName = "file.jpg",
            vendor = "vendor",
            amount = "1.00",
            receiptDate = "date",
            createdAt = 0L,
            status = UploadStatus.Pending
        )
        val expectedResult = Result.success(Unit)
        whenever(smbUploadClient.upload(receipt, settings)).thenReturn(expectedResult)

        val result = protocolUploadClient.upload(receipt, settings)

        assertEquals(expectedResult, result)
        verify(smbUploadClient).upload(receipt, settings)
    }

    @Test
    fun `browseDirectories routes to FtpUploadClient when protocol is Ftp`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftp)
        val path = "/path"
        val expectedResult = Result.success(RemoteDirectoryListing(path, emptyList()))
        whenever(ftpUploadClient.browseDirectories(settings, path)).thenReturn(expectedResult)

        val result = protocolUploadClient.browseDirectories(settings, path)

        assertEquals(expectedResult, result)
        verify(ftpUploadClient).browseDirectories(settings, path)
    }

    @Test
    fun `browseDirectories routes to FtpUploadClient when protocol is Ftps`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Ftps)
        val path = "/path"
        val expectedResult = Result.success(RemoteDirectoryListing(path, emptyList()))
        whenever(ftpUploadClient.browseDirectories(settings, path)).thenReturn(expectedResult)

        val result = protocolUploadClient.browseDirectories(settings, path)

        assertEquals(expectedResult, result)
        verify(ftpUploadClient).browseDirectories(settings, path)
    }

    @Test
    fun `browseDirectories routes to SmbUploadClient when protocol is Smb`() = runTest {
        val settings = FtpSettings(uploadProtocol = UploadProtocol.Smb)
        val path = "/path"
        val expectedResult = Result.success(RemoteDirectoryListing(path, emptyList()))
        whenever(smbUploadClient.browseDirectories(settings, path)).thenReturn(expectedResult)

        val result = protocolUploadClient.browseDirectories(settings, path)

        assertEquals(expectedResult, result)
        verify(smbUploadClient).browseDirectories(settings, path)
    }
}
