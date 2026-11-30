package com.jarvis.assistant.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.UUID
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Android's built-in text-to-speech. Completion callbacks run on the main thread. */
class SystemVoice(context: Context) : VoiceEngine {
    private val main = Handler(Looper.getMainLooper())
    private val pending = ConcurrentHashMap<String, () -> Unit>()
    private var initDone = false
    private var ready = false
    private val queued = mutableListOf<Triple<String, String?, () -> Unit>>()
    @Volatile var lastLanguageError: String? = null
        private set

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        main.post {
            initDone = true
            ready = status == TextToSpeech.SUCCESS
            queued.forEach { (t, language, cb) -> if (ready) speakReady(t, language, cb) else cb() }
            queued.clear()
        }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finish(utteranceId)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finish(utteranceId)
            override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId)
        })
    }

    private fun finish(id: String?) {
        val cb = id?.let { pending.remove(it) } ?: return
        main.post(cb)
    }

    override fun speak(text: String, onDone: () -> Unit) = speak(text, null, onDone)

    /** Uses the requested BCP-47 voice when installed; otherwise reports the missing voice and falls back safely. */
    fun speak(text: String, languageTag: String?, onDone: () -> Unit) {
        main.post {
            if (!initDone) { queued += Triple(text, languageTag, onDone); return@post }
            speakReady(text, languageTag, onDone)
        }
    }

    private fun speakReady(text: String, languageTag: String?, onDone: () -> Unit) {
        if (!ready) {
            lastLanguageError = "Android text-to-speech is unavailable or failed to initialize."
            onDone()
            return
        }
        if (languageTag != null) {
            val result = tts.setLanguage(Locale.forLanguageTag(languageTag))
            if (result < TextToSpeech.LANG_AVAILABLE) {
                // Never silently speak a Persian reply with an unrelated default (usually English) voice.
                lastLanguageError = "The phone does not have a $languageTag text-to-speech voice installed. Install a matching voice or choose a compatible cloud voice."
                onDone()
                return
            }
            lastLanguageError = null
        }
        val id = UUID.randomUUID().toString()
        pending[id] = onDone
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (result != TextToSpeech.SUCCESS) {
            pending.remove(id)
            lastLanguageError = "Android text-to-speech could not start the requested voice."
            onDone()
        }
    }

    /** Stops speaking. Callbacks for the interrupted speech are dropped. */
    fun stop() {
        pending.clear()
        queued.clear()
        tts.stop()
    }

    override fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
