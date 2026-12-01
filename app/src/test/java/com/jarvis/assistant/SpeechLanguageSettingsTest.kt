package com.jarvis.assistant

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jarvis.assistant.ai.AiMode
import com.jarvis.assistant.voice.SpeechRecognitionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Persian-support build should use Persian ASR/TTS unless the user chooses another language. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SpeechLanguageSettingsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        context.getSharedPreferences("jarvis", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun defaultsToPersian() {
        assertEquals("fa", Settings(context).speechLanguage)
    }

    @Test
    fun offlineModeNeverRoutesSpeechToThePlatformRecognizer() {
        assertFalse(SpeechRecognitionPolicy.allowsPlatformRecognizer(AiMode.OFFLINE, locked = false))
        assertTrue(SpeechRecognitionPolicy.allowsPlatformRecognizer(AiMode.AUTO, locked = false))
        assertTrue(SpeechRecognitionPolicy.allowsPlatformRecognizer(AiMode.ONLINE, locked = false))
        assertFalse(SpeechRecognitionPolicy.allowsPlatformRecognizer(AiMode.AUTO, locked = true))
    }

    @Test
    fun userCanStillChooseEnglishOrHindi() {
        val settings = Settings(context)
        settings.speechLanguage = "en"
        assertEquals("en", settings.speechLanguage)
        settings.speechLanguage = "hi"
        assertEquals("hi", settings.speechLanguage)
    }
}
