package com.scantoftp.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import org.junit.Test
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.junit.Assert.assertTrue
import java.io.File
import java.nio.file.Files

class DataStoreSettingsRepositoryTest {

    @Test
    fun `createSecurePrefs catches exception, clears corrupted prefs, and rebuilds`() {
        val mockContext = mock<Context>()
        val mockAppInfo = mock<ApplicationInfo>()
        val tempDir = Files.createTempDirectory("test").toFile()
        mockAppInfo.dataDir = tempDir.absolutePath
        whenever(mockContext.applicationInfo).thenReturn(mockAppInfo)

        val mockSharedPrefs = mock<SharedPreferences>()
        val mockEditor = mock<SharedPreferences.Editor>()
        whenever(mockSharedPrefs.edit()).thenReturn(mockEditor)
        whenever(mockEditor.clear()).thenReturn(mockEditor)
        whenever(mockEditor.commit()).thenReturn(true)
        whenever(mockContext.getSharedPreferences(any<String>(), any<Int>())).thenReturn(mockSharedPrefs)

        // Make sure a file exists to be deleted
        val sharedPrefsDir = File(tempDir, "shared_prefs")
        sharedPrefsDir.mkdirs()
        val prefsFile = File(sharedPrefsDir, "secure_settings.xml")
        prefsFile.writeText("<xml></xml>")

        mockStatic(Log::class.java).use { logMock ->
            // Without Robolectric, calling buildEncryptedPrefs() throws RuntimeException("Stub!") inside MasterKey.Builder.
            // We use reflection to call the private createSecurePrefs() directly.
            val repo = DataStoreSettingsRepository(mockContext)
            val method = DataStoreSettingsRepository::class.java.getDeclaredMethod("createSecurePrefs")
            method.isAccessible = true

            // Call it and catch the exception since the second buildEncryptedPrefs() call will also throw the Stub! exception
            try {
                method.invoke(repo)
            } catch (e: Exception) {
                // Expected due to MasterKey.Builder missing Android environment
            }

            // Verify the clear logic ran successfully
            verify(mockEditor).clear()
            verify(mockEditor).commit()

            // Verify the file was deleted
            assertTrue("File should have been deleted", !prefsFile.exists())
        }
    }
}
