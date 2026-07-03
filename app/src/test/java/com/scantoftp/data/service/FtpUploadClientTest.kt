package com.scantoftp.data.service

import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPFile
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class FtpUploadClientTest {

    private val uploader = FtpUploadClient()
    private val method = FtpUploadClient::class.java.getDeclaredMethod(
        "resolveRemoteFileName",
        FTPClient::class.java,
        String::class.java
    ).apply { isAccessible = true }

    @Test
    fun `resolveRemoteFileName - returns original when no collision`() {
        val ftpClient = mock<FTPClient>()
        whenever(ftpClient.listFiles("receipt.jpg")).thenReturn(emptyArray())

        val result = method.invoke(uploader, ftpClient, "receipt.jpg") as String
        assertEquals("receipt.jpg", result)
    }

    @Test
    fun `resolveRemoteFileName - appends suffix when collision exists`() {
        val ftpClient = mock<FTPClient>()
        whenever(ftpClient.listFiles("receipt.jpg")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles("receipt_2.jpg")).thenReturn(emptyArray())

        val result = method.invoke(uploader, ftpClient, "receipt.jpg") as String
        assertEquals("receipt_2.jpg", result)
    }

    @Test
    fun `resolveRemoteFileName - increments suffix for multiple collisions`() {
        val ftpClient = mock<FTPClient>()
        whenever(ftpClient.listFiles("receipt.jpg")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles("receipt_2.jpg")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles("receipt_3.jpg")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles("receipt_4.jpg")).thenReturn(emptyArray())

        val result = method.invoke(uploader, ftpClient, "receipt.jpg") as String
        assertEquals("receipt_4.jpg", result)
    }

    @Test
    fun `resolveRemoteFileName - handles files without extensions`() {
        val ftpClient = mock<FTPClient>()
        whenever(ftpClient.listFiles("receipt")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles("receipt_2")).thenReturn(emptyArray())

        val result = method.invoke(uploader, ftpClient, "receipt") as String
        assertEquals("receipt_2", result)
    }

    @Test
    fun `resolveRemoteFileName - handles files with multiple dots`() {
        val ftpClient = mock<FTPClient>()
        whenever(ftpClient.listFiles("receipt.backup.jpg")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles("receipt.backup_2.jpg")).thenReturn(emptyArray())

        val result = method.invoke(uploader, ftpClient, "receipt.backup.jpg") as String
        assertEquals("receipt.backup_2.jpg", result)
    }

    @Test
    fun `resolveRemoteFileName - handles hidden files`() {
        val ftpClient = mock<FTPClient>()
        whenever(ftpClient.listFiles(".hidden")).thenReturn(arrayOf(FTPFile()))
        whenever(ftpClient.listFiles(".hidden_2")).thenReturn(emptyArray())

        val result = method.invoke(uploader, ftpClient, ".hidden") as String
        assertEquals(".hidden_2", result)
    }
}
