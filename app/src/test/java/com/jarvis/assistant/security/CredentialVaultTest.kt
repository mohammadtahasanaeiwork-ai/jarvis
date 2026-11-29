package com.jarvis.assistant.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jarvis.assistant.ModelProfile
import com.jarvis.assistant.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.json.JSONArray

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CredentialVaultTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        context.getSharedPreferences("jarvis", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun providerAndTtsCredentialsAreEncryptedAtRest() {
        val settings = Settings(context)
        val modelSecret = "MODEL_KEY_TEST_VALUE"
        val ttsSecret = "TTS_KEY_TEST_VALUE"
        settings.saveProfile(
            ModelProfile(
                id = "credential-test",
                name = "Test",
                providerId = "custom",
                baseUrl = "https://example.com/v1",
                apiKey = modelSecret,
                model = "test",
            )
        )
        settings.saveCloudVoice(
            com.jarvis.assistant.CloudVoiceConfig(
                id = "openai",
                apiKey = ttsSecret,
                model = "gpt-4o-mini-tts",
                voice = "onyx",
                baseUrl = "https://api.openai.com/v1",
            )
        )

        val prefs = context.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        val rawProfiles = prefs.getString("profiles", "")!!
        val rawTts = prefs.getString("tts_openai_key", "")!!
        assertFalse(rawProfiles.contains(modelSecret))
        assertFalse(rawTts.contains(ttsSecret))
        assertTrue(rawProfiles.contains("enc:v1:"))
        assertTrue(rawTts.startsWith("enc:v1:"))
        assertEquals(modelSecret, settings.profiles().first { it.id == "credential-test" }.apiKey)
        assertEquals(ttsSecret, settings.cloudVoice("openai").apiKey)
    }

    @Test
    fun legacyPlaintextProfileKeyIsMigratedOnRead() {
        val secret = "LEGACY_PLAINTEXT_KEY"
        val profile = ModelProfile(
            id = "legacy-profile",
            name = "Legacy",
            providerId = "custom",
            baseUrl = "https://example.com/v1",
            apiKey = secret,
            model = "test",
        )
        context.getSharedPreferences("jarvis", Context.MODE_PRIVATE).edit()
            .putString("profiles", JSONArray().put(profile.toJson()).toString())
            .commit()

        assertEquals(secret, Settings(context).profiles().first().apiKey)
        assertFalse(context.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
            .getString("profiles", "")!!.contains(secret))
    }
}
