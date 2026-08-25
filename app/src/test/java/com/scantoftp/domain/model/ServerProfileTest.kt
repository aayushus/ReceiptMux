package com.scantoftp.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerProfileTest {

    private fun createValidProfile(protocol: UploadProtocol = UploadProtocol.Ftp): ServerProfile {
        return ServerProfile(
            id = "test-id",
            name = "Test Profile",
            protocol = protocol,
            host = "ftp.example.com",
            port = if (protocol == UploadProtocol.Smb) 445 else 21,
            username = "user",
            password = "password",
            remoteDirectory = "/receipts"
        )
    }

    @Test
    fun `valid profile is valid`() {
        val profile = createValidProfile()
        assertTrue(profile.isValid())
        assertTrue(profile.validationIssues().isEmpty())
    }

    @Test
    fun `missing name is invalid`() {
        val profile = createValidProfile().copy(name = "  ")
        assertFalse(profile.isValid())
        assertTrue(profile.validationIssues().contains("Name is required."))
    }

    @Test
    fun `missing host is invalid`() {
        val profile = createValidProfile().copy(host = "")
        assertFalse(profile.isValid())
        assertTrue(profile.validationIssues().contains("Host is required."))
    }

    @Test
    fun `invalid port is invalid`() {
        val profile0 = createValidProfile().copy(port = 0)
        assertFalse(profile0.isValid())
        assertTrue(profile0.validationIssues().contains("Port must be between 1 and 65535."))

        val profileTooHigh = createValidProfile().copy(port = 65536)
        assertFalse(profileTooHigh.isValid())
        assertTrue(profileTooHigh.validationIssues().contains("Port must be between 1 and 65535."))
    }

    @Test
    fun `missing username is invalid`() {
        val profile = createValidProfile().copy(username = "")
        assertFalse(profile.isValid())
        assertTrue(profile.validationIssues().contains("Username is required."))
    }

    @Test
    fun `missing password is invalid`() {
        val profile = createValidProfile().copy(password = " ")
        assertFalse(profile.isValid())
        assertTrue(profile.validationIssues().contains("Password is required."))
    }

    @Test
    fun `FTP missing remote directory is invalid`() {
        val profile = createValidProfile(UploadProtocol.Ftp).copy(remoteDirectory = " / ")
        assertFalse(profile.isValid())
        assertTrue(profile.validationIssues().contains("Remote folder is required."))
    }

    @Test
    fun `SMB missing remote directory is invalid`() {
        val profile = createValidProfile(UploadProtocol.Smb).copy(remoteDirectory = " / ")
        assertFalse(profile.isValid())
        assertTrue(profile.validationIssues().contains("Destination folder is required."))
    }

    @Test
    fun `blank companion object produces invalid profile`() {
        val profile = ServerProfile.blank(UploadProtocol.Ftp)
        assertFalse(profile.isValid())
        val issues = profile.validationIssues()
        assertTrue(issues.contains("Name is required."))
        assertTrue(issues.contains("Host is required."))
        assertTrue(issues.contains("Username is required."))
        assertTrue(issues.contains("Password is required."))
    }
}
