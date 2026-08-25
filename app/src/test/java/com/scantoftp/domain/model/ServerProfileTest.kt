package com.scantoftp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ServerProfileTest {

    private fun createValidProfile(
        protocol: UploadProtocol = UploadProtocol.Ftp
    ): ServerProfile {
        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test Server",
            protocol = protocol,
            host = "ftp.example.com",
            port = 21,
            username = "user1",
            password = "password123",
            remoteDirectory = "/receipts"
        )
    }

    @Test
    fun `test valid profile returns empty validation issues list`() {
        val profile = createValidProfile()
        val issues = profile.validationIssues()
        assertTrue("Expected empty validation issues for valid profile, but got $issues", issues.isEmpty())
        assertTrue("Expected isValid() to be true", profile.isValid())
    }

    @Test
    fun `test missing name returns error`() {
        val profile = createValidProfile().copy(name = "")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Name is required.", issues[0])
    }

    @Test
    fun `test blank name returns error`() {
        val profile = createValidProfile().copy(name = "   ")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Name is required.", issues[0])
    }

    @Test
    fun `test missing host returns error`() {
        val profile = createValidProfile().copy(host = "")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Host is required.", issues[0])
    }

    @Test
    fun `test port less than 1 returns error`() {
        val profile = createValidProfile().copy(port = 0)
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Port must be between 1 and 65535.", issues[0])
    }

    @Test
    fun `test port greater than 65535 returns error`() {
        val profile = createValidProfile().copy(port = 65536)
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Port must be between 1 and 65535.", issues[0])
    }

    @Test
    fun `test missing username returns error`() {
        val profile = createValidProfile().copy(username = "")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Username is required.", issues[0])
    }

    @Test
    fun `test missing password returns error`() {
        val profile = createValidProfile().copy(password = "")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Password is required.", issues[0])
    }

    @Test
    fun `test missing remote directory returns error for FTP`() {
        val profile = createValidProfile(protocol = UploadProtocol.Ftp).copy(remoteDirectory = "")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Remote folder is required.", issues[0])
    }

    @Test
    fun `test remote directory with only slashes returns error for FTP`() {
        val profile = createValidProfile(protocol = UploadProtocol.Ftp).copy(remoteDirectory = "///")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Remote folder is required.", issues[0])
    }

    @Test
    fun `test remote directory with only spaces returns error for FTP`() {
        val profile = createValidProfile(protocol = UploadProtocol.Ftp).copy(remoteDirectory = "   ")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Remote folder is required.", issues[0])
    }

    @Test
    fun `test missing remote directory returns error for SMB`() {
        val profile = createValidProfile(protocol = UploadProtocol.Smb).copy(remoteDirectory = "")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Destination folder is required.", issues[0])
    }

    @Test
    fun `test remote directory with slashes and spaces returns error for SMB`() {
        val profile = createValidProfile(protocol = UploadProtocol.Smb).copy(remoteDirectory = " / // ")
        val issues = profile.validationIssues()
        assertEquals(1, issues.size)
        assertEquals("Destination folder is required.", issues[0])
    }

    @Test
    fun `test multiple validation issues are returned together`() {
        val profile = ServerProfile(
            id = "test-id",
            name = "",
            protocol = UploadProtocol.Ftp,
            host = "",
            port = 0,
            username = "",
            password = "",
            remoteDirectory = ""
        )
        val issues = profile.validationIssues()
        assertEquals(6, issues.size)
        assertEquals("Name is required.", issues[0])
        assertEquals("Host is required.", issues[1])
        assertEquals("Port must be between 1 and 65535.", issues[2])
        assertEquals("Username is required.", issues[3])
        assertEquals("Password is required.", issues[4])
        assertEquals("Remote folder is required.", issues[5])
    }
}
