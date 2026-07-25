package com.scantoftp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ServerProfileTest {
    @Test
    fun `default blank FTP profile has validation issues`() {
        val profile = ServerProfile.blank(UploadProtocol.Ftp)
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Name is required."))
        assertTrue(issues.contains("Host is required."))
        assertTrue(issues.contains("Username is required."))
        assertTrue(issues.contains("Password is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `default blank SMB profile has validation issues`() {
        val profile = ServerProfile.blank(UploadProtocol.Smb)
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Name is required."))
        assertTrue(issues.contains("Host is required."))
        assertTrue(issues.contains("Username is required."))
        assertTrue(issues.contains("Password is required."))
        assertTrue(issues.contains("Destination folder is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `fully configured profile has no validation issues`() {
        val profile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test FTP",
            host = "ftp.example.com",
            port = 21,
            username = "user",
            password = "pwd",
            remoteDirectory = "/receipts",
            protocol = UploadProtocol.Ftp
        )
        val issues = profile.validationIssues()

        assertTrue(issues.isEmpty())
        assertTrue(profile.isValid())
    }

    @Test
    fun `invalid port numbers produce validation issues`() {
        val baseProfile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test FTP",
            host = "ftp.example.com",
            username = "user",
            password = "pwd",
            remoteDirectory = "/receipts",
            protocol = UploadProtocol.Ftp,
            port = 21
        )

        val profileWithZeroPort = baseProfile.copy(port = 0)
        assertTrue(profileWithZeroPort.validationIssues().contains("Port must be between 1 and 65535."))
        assertFalse(profileWithZeroPort.isValid())

        val profileWithNegativePort = baseProfile.copy(port = -5)
        assertTrue(profileWithNegativePort.validationIssues().contains("Port must be between 1 and 65535."))

        val profileWithTooHighPort = baseProfile.copy(port = 65536)
        assertTrue(profileWithTooHighPort.validationIssues().contains("Port must be between 1 and 65535."))
    }

    @Test
    fun `SMB protocol validates remote folder uniquely`() {
        val baseSmbProfile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test SMB",
            host = "192.168.1.100",
            username = "user",
            password = "pwd",
            port = 445,
            protocol = UploadProtocol.Smb,
            remoteDirectory = ""
        )

        // Trim/trim('/') is blank, i.e., empty folder or just slashes
        val invalidSmbProfile = baseSmbProfile.copy(remoteDirectory = "  ///  ")
        val issues = invalidSmbProfile.validationIssues()
        assertTrue(issues.contains("Destination folder is required."))
        assertFalse(invalidSmbProfile.isValid())

        // Valid SMB remote folder
        val validSmbProfile = baseSmbProfile.copy(remoteDirectory = "/shared/receipts")
        assertTrue(validSmbProfile.validationIssues().isEmpty())
        assertTrue(validSmbProfile.isValid())
    }

    @Test
    fun `FTP protocol requires remote directory to not be blank`() {
        val baseFtpProfile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test FTP",
            host = "ftp.example.com",
            username = "user",
            password = "pwd",
            port = 21,
            protocol = UploadProtocol.Ftp,
            remoteDirectory = ""
        )

        val invalidFtpProfile = baseFtpProfile.copy(remoteDirectory = "")
        val issues = invalidFtpProfile.validationIssues()
        assertTrue(issues.contains("Remote folder is required."))
        assertFalse(invalidFtpProfile.isValid())
    }
}
