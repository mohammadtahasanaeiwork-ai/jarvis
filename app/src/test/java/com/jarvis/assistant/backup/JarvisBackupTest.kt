package com.jarvis.assistant.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jarvis.assistant.CloudVoiceConfig
import com.jarvis.assistant.ModelProfile
import com.jarvis.assistant.Settings
import com.jarvis.assistant.memory.MemoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JarvisBackupTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        context.getSharedPreferences("jarvis", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("personal_routines", Context.MODE_PRIVATE).edit().clear().commit()
        MemoryStore.get(context).close()
    }

    @Test
    fun backupExcludesCredentialsAndRestoresSafeSettings() {
        val settings = Settings(context)
        settings.switchedOn = false
        settings.chatEnabled = true
        settings.voiceEnabled = false
        settings.saveProfile(
            ModelProfile(
                id = "backup-test-profile",
                name = "Test provider",
                providerId = "custom",
                baseUrl = "https://example.com/v1",
                apiKey = "MODEL_SECRET_SHOULD_NOT_EXPORT",
                model = "test-model",
            )
        )
        settings.saveCloudVoice(
            CloudVoiceConfig(
                id = "openai",
                apiKey = "TTS_SECRET_SHOULD_NOT_EXPORT",
                model = "gpt-4o-mini-tts",
                voice = "onyx",
                baseUrl = "https://api.openai.com/v1",
            )
        )

        val output = ByteArrayOutputStream()
        JarvisBackup(context).export(output, includeModels = false)
        val entries = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }
        val exportedSettings = entries["settings.json"] ?: error("settings.json missing")
        assertFalse(exportedSettings.contains("MODEL_SECRET_SHOULD_NOT_EXPORT"))
        assertFalse(exportedSettings.contains("TTS_SECRET_SHOULD_NOT_EXPORT"))

        settings.chatEnabled = false
        settings.voiceEnabled = true
        JarvisBackup(context).restore(ByteArrayInputStream(output.toByteArray()))

        assertTrue(settings.chatEnabled)
        assertFalse(settings.voiceEnabled)
        assertFalse(settings.switchedOn)
        assertEquals("MODEL_SECRET_SHOULD_NOT_EXPORT", settings.profiles().first { it.id == "backup-test-profile" }.apiKey)
        assertEquals("TTS_SECRET_SHOULD_NOT_EXPORT", settings.cloudVoice("openai").apiKey)
    }
}
