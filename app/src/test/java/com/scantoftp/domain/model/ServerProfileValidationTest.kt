package com.scantoftp.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ServerProfileValidationTest {

    private fun createValidProfile(protocol: UploadProtocol = UploadProtocol.Ftp): ServerProfile {
        return ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "My Server",
            protocol = protocol,
            host = "ftp.example.com",
            port = if (protocol == UploadProtocol.Smb) 445 else 21,
            username = "user",
            password = "password",
            remoteDirectory = if (protocol == UploadProtocol.Smb) "/shared" else "/receipts",
            smbDomain = ""
        )
    }

    @Test
    fun `valid profile has no validation issues`() {
        val profile = createValidProfile()
        val issues = profile.validationIssues()

        assertTrue("Expected no issues but got $issues", issues.isEmpty())
        assertTrue(profile.isValid())
    }

    @Test
    fun `missing name produces validation issue`() {
        val profile = createValidProfile().copy(name = "   ")
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Name is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `missing host produces validation issue`() {
        val profile = createValidProfile().copy(host = "")
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Host is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `invalid port produces validation issue`() {
        val baseProfile = createValidProfile()

        val zeroPort = baseProfile.copy(port = 0)
        assertTrue(zeroPort.validationIssues().contains("Port must be between 1 and 65535."))
        assertFalse(zeroPort.isValid())

        val negativePort = baseProfile.copy(port = -1)
        assertTrue(negativePort.validationIssues().contains("Port must be between 1 and 65535."))

        val tooHighPort = baseProfile.copy(port = 65536)
        assertTrue(tooHighPort.validationIssues().contains("Port must be between 1 and 65535."))
    }

    @Test
    fun `missing username produces validation issue`() {
        val profile = createValidProfile().copy(username = " \t ")
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Username is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `missing password produces validation issue`() {
        val profile = createValidProfile().copy(password = "")
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Password is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `missing remote directory produces validation issue for FTP`() {
        val profile = createValidProfile(UploadProtocol.Ftp).copy(remoteDirectory = " / ")
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Remote folder is required."))
        assertFalse(profile.isValid())
    }

    @Test
    fun `missing remote directory produces validation issue for SMB`() {
        val profile = createValidProfile(UploadProtocol.Smb).copy(remoteDirectory = " /// ")
        val issues = profile.validationIssues()

        assertTrue(issues.contains("Destination folder is required."))
        assertFalse(profile.isValid())
    }
}
