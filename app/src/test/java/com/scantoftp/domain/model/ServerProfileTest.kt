package com.scantoftp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ServerProfileTest {

    @Test
    fun `toUploadConfig maps basic FTP profile correctly`() {
        val profile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test FTP",
            protocol = UploadProtocol.Ftp,
            host = "ftp.example.com",
            port = 21,
            username = "user",
            password = "password",
            remoteDirectory = "/ftp/receipts",
            smbDomain = ""
        )

        val config = profile.toUploadConfig()

        assertEquals(profile.host, config.host)
        assertEquals(profile.port, config.port)
        assertEquals(profile.username, config.username)
        assertEquals(profile.password, config.password)
        assertEquals(UploadProtocol.Ftp, config.uploadProtocol)
        assertEquals(profile.remoteDirectory, config.remoteDirectory)
        assertFalse(config.useFtps)
        assertEquals("", config.smbShareName)
        assertEquals(profile.smbDomain, config.smbDomain)
    }

    @Test
    fun `toUploadConfig maps FTPS profile correctly`() {
        val profile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test FTPS",
            protocol = UploadProtocol.Ftps,
            host = "ftps.example.com",
            port = 990,
            username = "secureuser",
            password = "securepassword",
            remoteDirectory = "/ftps/receipts",
            smbDomain = ""
        )

        val config = profile.toUploadConfig()

        assertEquals(profile.host, config.host)
        assertEquals(profile.port, config.port)
        assertEquals(profile.username, config.username)
        assertEquals(profile.password, config.password)
        assertEquals(UploadProtocol.Ftps, config.uploadProtocol)
        assertEquals(profile.remoteDirectory, config.remoteDirectory)
        assertTrue(config.useFtps)
        assertEquals("", config.smbShareName)
        assertEquals(profile.smbDomain, config.smbDomain)
    }

    @Test
    fun `toUploadConfig maps SMB profile correctly`() {
        val profile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test SMB",
            protocol = UploadProtocol.Smb,
            host = "smb.example.com",
            port = 445,
            username = "smbuser",
            password = "smbpassword",
            remoteDirectory = "share/receipts",
            smbDomain = "workgroup"
        )

        val config = profile.toUploadConfig()

        assertEquals(profile.host, config.host)
        assertEquals(profile.port, config.port)
        assertEquals(profile.username, config.username)
        assertEquals(profile.password, config.password)
        assertEquals(UploadProtocol.Smb, config.uploadProtocol)
        assertEquals(profile.remoteDirectory, config.remoteDirectory)
        assertFalse(config.useFtps)
        assertEquals("", config.smbShareName)
        assertEquals("workgroup", config.smbDomain)
    }

    @Test
    fun `toUploadConfig preserves unmapped fields from base config`() {
        val profile = ServerProfile(
            id = UUID.randomUUID().toString(),
            name = "Test FTP",
            protocol = UploadProtocol.Ftp,
            host = "ftp.example.com",
            port = 21,
            username = "user",
            password = "password",
            remoteDirectory = "/ftp/receipts",
            smbDomain = ""
        )

        val baseConfig = FtpSettings(
            tripSubfolder = "trip_123",
            imageQuality = 85,
            autoCaptureEnabled = false,
            flashMode = FlashMode.AlwaysOn,
            ocrRenamingEnabled = false,
            uploadOnWifiOnly = true
        )

        val config = profile.toUploadConfig(baseConfig)

        // Ensure profile fields are mapped
        assertEquals(profile.host, config.host)
        assertEquals(profile.port, config.port)

        // Ensure base fields are preserved
        assertEquals("trip_123", config.tripSubfolder)
        assertEquals(85, config.imageQuality)
        assertFalse(config.autoCaptureEnabled)
        assertEquals(FlashMode.AlwaysOn, config.flashMode)
        assertFalse(config.ocrRenamingEnabled)
        assertTrue(config.uploadOnWifiOnly)
    }
}
