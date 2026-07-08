package com.scantoftp.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.junit.Test
import org.mockito.Mockito
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.File
import org.junit.Assert.assertEquals
import org.mockito.MockedConstruction
import android.util.Log
import org.mockito.kotlin.verify
import org.mockito.Answers

class DataStoreSettingsRepositoryTest {

    @Test
    fun testCreateSecurePrefsErrorPath() {
        val context = mock<Context>()
        val appInfo = ApplicationInfo().apply { dataDir = "/tmp/data" }
        whenever(context.applicationInfo).thenReturn(appInfo)

        val mockPrefs = mock<SharedPreferences>()
        val mockEditor = mock<SharedPreferences.Editor>()
        whenever(mockPrefs.edit()).thenReturn(mockEditor)
        whenever(mockEditor.clear()).thenReturn(mockEditor)
        whenever(mockEditor.commit()).thenReturn(true)
        whenever(context.getSharedPreferences(any(), any())).thenReturn(mockPrefs)

        var callCount = 0

        Mockito.mockStatic(EncryptedSharedPreferences::class.java).use { espMock ->
            Mockito.mockStatic(Log::class.java).use { logMock ->
                espMock.`when`<SharedPreferences> {
                    EncryptedSharedPreferences.create(
                        eq(context),
                        any(),
                        any(),
                        any(),
                        any()
                    )
                }.thenAnswer {
                    if (callCount == 0) {
                        callCount++
                        throw RuntimeException("Simulated keyset corruption")
                    }
                    mockPrefs
                }

                logMock.`when`<Int> {
                    Log.w(any(), any<String>(), any())
                }.thenReturn(0)

                val mockMasterKey = mock<MasterKey>()
                Mockito.mockConstruction(MasterKey.Builder::class.java, Mockito.withSettings().defaultAnswer { invocation ->
                    if (invocation.method.name == "build") {
                        mockMasterKey
                    } else if (invocation.method.returnType == MasterKey.Builder::class.java) {
                        invocation.mock
                    } else {
                        Mockito.RETURNS_DEFAULTS.answer(invocation)
                    }
                }).use { mkMock ->
                    val repo = DataStoreSettingsRepository(context)

                    val createSecurePrefsMethod = DataStoreSettingsRepository::class.java.getDeclaredMethod("createSecurePrefs")
                    createSecurePrefsMethod.isAccessible = true
                    createSecurePrefsMethod.invoke(repo)

                    assertEquals(1, callCount)
                    verify(context).getSharedPreferences("secure_settings", Context.MODE_PRIVATE)
                    verify(mockPrefs).edit()
                    verify(mockEditor).clear()
                    verify(mockEditor).commit()
                }
            }
        }
    }
}
