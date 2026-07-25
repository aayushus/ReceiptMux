package com.scantoftp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerProfileTest {

    @Test
    fun `toUploadConfig maps basic properties for Ftp`() {
        val profile = ServerProfile(
            id = "test-id",
            name = "Test Profile",
            protocol = UploadProtocol.Ftp,
            host = "ftp.example.com",
            port = 2121,
            username = "testuser",
            password = "testpassword",
            remoteDirectory = "/custom/dir",
        )

        val config = profile.toUploadConfig()

        assertEquals("ftp.example.com", config.host)
        assertEquals(2121, config.port)
        assertEquals("testuser", config.username)
        assertEquals("testpassword", config.password)
        assertEquals(UploadProtocol.Ftp, config.uploadProtocol)
        assertEquals("/custom/dir", config.remoteDirectory)
        assertFalse(config.useFtps)
        assertEquals("", config.smbDomain)
        assertEquals("", config.smbShareName)
    }

    @Test
    fun `toUploadConfig sets useFtps true for Ftps protocol`() {
        val profile = ServerProfile(
            id = "test-id",
            name = "FTPS Profile",
            protocol = UploadProtocol.Ftps,
            host = "ftps.example.com",
            port = 990,
            username = "user",
            password = "pwd",
            remoteDirectory = "/ftps",
        )

        val config = profile.toUploadConfig()

        assertEquals(UploadProtocol.Ftps, config.uploadProtocol)
        assertTrue(config.useFtps)
    }

    @Test
    fun `toUploadConfig maps smb properties for Smb protocol`() {
        val profile = ServerProfile(
            id = "test-id",
            name = "SMB Profile",
            protocol = UploadProtocol.Smb,
            host = "192.168.1.10",
            port = 445,
            username = "smbuser",
            password = "smbpassword",
            remoteDirectory = "SharedFolder/Receipts",
            smbDomain = "WORKGROUP"
        )

        val config = profile.toUploadConfig()

        assertEquals(UploadProtocol.Smb, config.uploadProtocol)
        assertEquals("WORKGROUP", config.smbDomain)
        assertEquals("", config.smbShareName) // Always overridden to "" in current implementation
    }

    @Test
    fun `toUploadConfig preserves base FtpSettings`() {
        val profile = ServerProfile.blank(UploadProtocol.Ftp)

        val baseConfig = FtpSettings(
            tripSubfolder = "August_Trip",
            imageQuality = 85,
            autoCaptureEnabled = false,
            flashMode = FlashMode.AlwaysOn,
            ocrRenamingEnabled = false,
            uploadOnWifiOnly = true
        )

        val mergedConfig = profile.toUploadConfig(baseConfig)

        // Preserved properties
        assertEquals("August_Trip", mergedConfig.tripSubfolder)
        assertEquals(85, mergedConfig.imageQuality)
        assertFalse(mergedConfig.autoCaptureEnabled)
        assertEquals(FlashMode.AlwaysOn, mergedConfig.flashMode)
        assertFalse(mergedConfig.ocrRenamingEnabled)
        assertTrue(mergedConfig.uploadOnWifiOnly)
    }
}
