package com.scantoftp.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.scantoftp.domain.model.FlashMode
import com.scantoftp.domain.model.ServerProfile
import com.scantoftp.domain.model.UploadProtocol
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import androidx.datastore.preferences.core.edit

@RunWith(RobolectricTestRunner::class)
class DataStoreSettingsRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: DataStoreSettingsRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        repository = DataStoreSettingsRepository(context)
    }

    @Test
    fun testSettingsAndProfiles() = runBlocking {
        // Initial state
        var settings = repository.settingsFlow().first()
        assertTrue(settings.host.isEmpty())

        var profiles = repository.profilesFlow().first()
        assertTrue(profiles.isEmpty())

        var activeId = repository.activeProfileIdFlow().first()
        assertNull(activeId)

        // Add a profile
        val profile1 = ServerProfile(
            id = "profile1",
            name = "Test Server",
            protocol = UploadProtocol.Ftp,
            host = "ftp.test.com",
            port = 21,
            username = "user",
            password = "password",
            remoteDirectory = "/docs",
            smbDomain = ""
        )
        repository.upsertProfile(profile1)

        // Verify profile added and set as active (since it was the first)
        profiles = repository.profilesFlow().first()
        assertEquals(1, profiles.size)
        assertEquals("profile1", profiles[0].id)

        activeId = repository.activeProfileIdFlow().first()
        assertEquals("profile1", activeId)

        settings = repository.settingsFlow().first()
        assertEquals("ftp.test.com", settings.host)
        assertEquals("/docs", settings.remoteDirectory)

        // Add second profile
        val profile2 = ServerProfile(
            id = "profile2",
            name = "Test Server 2",
            protocol = UploadProtocol.Smb,
            host = "smb.test.com",
            port = 445,
            username = "user2",
            password = "password123",
            remoteDirectory = "/smb_docs",
            smbDomain = "testdomain"
        )
        repository.upsertProfile(profile2)

        profiles = repository.profilesFlow().first()
        assertEquals(2, profiles.size)

        // Active should still be profile1
        activeId = repository.activeProfileIdFlow().first()
        assertEquals("profile1", activeId)

        // Change active profile
        repository.setActiveProfile("profile2")
        activeId = repository.activeProfileIdFlow().first()
        assertEquals("profile2", activeId)

        settings = repository.settingsFlow().first()
        assertEquals("smb.test.com", settings.host)
        assertEquals("/smb_docs", settings.remoteDirectory)

        // Update other settings
        repository.setImageQuality(80)
        repository.setAutoCapture(false)
        repository.setFlashMode(FlashMode.AlwaysOn)
        repository.setOcrRenaming(false)
        repository.setTripSubfolder("trip1")
        repository.setUploadOnWifiOnly(true)

        settings = repository.settingsFlow().first()
        assertEquals(80, settings.imageQuality)
        assertFalse(settings.autoCaptureEnabled)
        assertEquals(FlashMode.AlwaysOn, settings.flashMode)
        assertFalse(settings.ocrRenamingEnabled)
        assertEquals("trip1", settings.tripSubfolder)
        assertTrue(settings.uploadOnWifiOnly)

        // Delete profile
        repository.deleteProfile("profile2")
        profiles = repository.profilesFlow().first()
        assertEquals(1, profiles.size)

        // Since profile2 was deleted, it might fallback to profile1
        activeId = repository.activeProfileIdFlow().first()
        assertEquals("profile1", activeId)
        settings = repository.settingsFlow().first()
        assertEquals("ftp.test.com", settings.host)
    }
}
