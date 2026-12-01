package com.jarvis.assistant.voice

import android.content.Context
import com.jarvis.assistant.CLOUD_VOICES
import com.jarvis.assistant.R
import com.jarvis.assistant.Settings
import com.jarvis.assistant.ai.AiMode
import com.jarvis.assistant.ai.Endpoints
import com.jarvis.assistant.voice.persian.LanguageSpanSplitter

interface VoiceEngine {
    /** Speak [text], replacing anything currently being said. [onDone] runs on the main thread. */
    fun speak(text: String, onDone: () -> Unit)
    fun shutdown()
}

/** Cloud or local neural voice, with an explicit Android TTS fallback when a model is unavailable. */
class Speaker(context: Context) {
    private val app = context.applicationContext
    private val settings = Settings(app)
    private val system by lazy { SystemVoice(app) }
    private val cloud by lazy { CloudVoice() }

    private var usedSystem = false
    private var usedCloud = false
    private var usedKokoro = false
    private var usedTinyAva = false
    private var configurationError: String? = null

    private fun recordConfigurationError(message: String) {
        configurationError = (listOfNotNull(configurationError, message).filter { it.isNotBlank() })
            .distinct()
            .joinToString(" ")
    }

    /** Whether the current speech can report its loudness (everything except Android's voice). */
    @Volatile private var measurable = false

    val usingKokoro get() = settings.voiceEngine == "kokoro" && kokoroReady
    val usingTinyAva get() = settings.voiceEngine != "system" &&
        settings.speechLanguage == "fa" && TinyAvaTts.isInstalled(app) && !TinyAvaTts.failed

    private val kokoroReady get() = Kokoro.isInstalled(app) && !Kokoro.failed

    private fun selectedCloudPreset() = CLOUD_VOICES.firstOrNull { it.id == settings.voiceEngine }

    /** The cloud voice's settings, or null if a cloud voice isn't selected or has no key yet. */
    private fun cloudConfig() = selectedCloudPreset()?.let { preset ->
        settings.cloudVoice(preset.id).takeIf { !preset.needsKey || it.apiKey.isNotBlank() }
    }

    /** The last problem with the chosen voice, for Settings. */
    val lastError: String?
        get() {
            val engineErrors = buildList {
                if (usedCloud || settings.voiceEngine in CLOUD_VOICES.map { it.id }) {
                    cloud.lastError?.takeIf { it.isNotBlank() }?.let(::add)
                }
                if (usedTinyAva) TinyAvaTts.lastError?.takeIf { it.isNotBlank() }?.let(::add)
                if (usedKokoro) Kokoro.lastError?.takeIf { it.isNotBlank() }?.let(::add)
                if (usedSystem) system.lastLanguageError?.takeIf { it.isNotBlank() }?.let(::add)
            }
            return (listOfNotNull(configurationError) + engineErrors)
                .distinct()
                .joinToString(" ")
                .ifBlank { null }
        }

    fun speak(text: String, onDone: () -> Unit = {}) {
        val preset = selectedCloudPreset()
        val savedConfig = preset?.let { settings.cloudVoice(it.id) }
        val config = savedConfig?.takeIf { preset != null && (!preset.needsKey || it.apiKey.isNotBlank()) }
        configurationError = null
        usedSystem = false
        usedCloud = false
        usedKokoro = false
        usedTinyAva = false
        measurable = false

        // Validate the selected profile before routing by AI mode. An insecure legacy URL
        // remains a visible configuration error even while Offline mode correctly avoids
        // contacting the cloud provider.
        if (savedConfig != null && !Endpoints.secure(savedConfig.baseUrl)) {
            configurationError = "Update the voice server address to use HTTPS."
        }

        if (settings.aiMode == AiMode.OFFLINE) {
            speakLocally(text, onDone)
        } else if (config != null && Endpoints.secure(config.baseUrl)) {
            usedCloud = true
            measurable = true
            cloud.speak(config, text, settings.voiceSpeed, onDone) { speakLocally(text, onDone) }
        } else {
            if (configurationError == null && preset?.needsKey == true && savedConfig?.apiKey.isNullOrBlank()) {
                configurationError = "Add an API key to use this cloud voice."
            }
            speakLocally(text, onDone)
        }
    }

    private fun speakLocally(text: String, onDone: () -> Unit) {
        when (settings.speechLanguage) {
            "fa" -> {
                if (settings.voiceEngine == "system") {
                    usedSystem = true
                    system.speak(text, "fa-IR", onDone)
                } else {
                    // In Persian mode, a wholly Latin sentence still belongs to the selected
                    // Persian voice. Only mixed Persian+Latin sentences are split by script.
                    val spans = if (containsPersianScript(text)) {
                        LanguageSpanSplitter.split(
                            text,
                            defaultLang = LanguageSpanSplitter.Lang.FA,
                        ).filter { it.text.isNotBlank() }
                    } else {
                        listOf(LanguageSpanSplitter.Span(LanguageSpanSplitter.Lang.FA, text))
                    }
                    speakPersianSpans(spans, 0, onDone)
                }
            }
            "hi" -> {
                usedSystem = true
                system.speak(text, "hi-IN", onDone)
            }
            else -> {
                if (kokoroReady && settings.voiceEngine != "system") {
                    usedKokoro = true
                    measurable = true
                    Kokoro.speak(app, text, settings.kokoroSpeaker, settings.voiceSpeed, onDone)
                } else {
                    usedSystem = true
                    system.speak(text, "en-US", onDone)
                }
            }
        }
    }

    private fun containsPersianScript(text: String): Boolean = text.any { ch ->
        ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' ||
            ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF'
    }

    private fun speakPersianSpans(
        spans: List<LanguageSpanSplitter.Span>,
        index: Int,
        onDone: () -> Unit,
    ) {
        if (index >= spans.size) {
            onDone()
            return
        }
        val span = spans[index]
        val next: () -> Unit = { speakPersianSpans(spans, index + 1, onDone) }
        when (span.lang) {
            LanguageSpanSplitter.Lang.FA -> {
                if (TinyAvaTts.isInstalled(app)) {
                    usedTinyAva = true
                    measurable = true
                    TinyAvaTts.speak(app, span.text, settings.persianSpeaker, settings.voiceSpeed) {
                        val error = TinyAvaTts.lastError
                        if (!error.isNullOrBlank()) {
                            recordConfigurationError(error)
                            usedSystem = true
                            measurable = false
                            system.speak(span.text, "fa-IR", next)
                        } else {
                            next()
                        }
                    }
                } else {
                    recordConfigurationError(app.getString(R.string.persian_voice_not_downloaded))
                    usedSystem = true
                    measurable = false
                    system.speak(span.text, "fa-IR", next)
                }
            }
            LanguageSpanSplitter.Lang.EN -> {
                if (kokoroReady) {
                    usedKokoro = true
                    measurable = true
                    Kokoro.speak(app, span.text, settings.kokoroSpeaker, settings.voiceSpeed, next)
                } else {
                    usedSystem = true
                    measurable = false
                    system.speak(span.text, "en-US", next)
                }
            }
        }
    }

    /** Prepare only the engines needed by the upcoming text. */
    fun prepare(text: String) {
        if (cloudConfig() != null || settings.voiceEngine == "system" || settings.speechLanguage == "hi") return
        if (settings.speechLanguage == "fa" && TinyAvaTts.isInstalled(app)) TinyAvaTts.warmUp(app)
        val kokoroText = if (settings.speechLanguage == "fa") {
            LanguageSpanSplitter.split(text)
                .filter { it.lang == LanguageSpanSplitter.Lang.EN }
                .joinToString(" ") { it.text }
        } else text
        if (kokoroReady && kokoroText.isNotBlank()) {
            Kokoro.prepare(app, kokoroText, settings.kokoroSpeaker, settings.voiceSpeed)
        }
    }

    /** Load local neural engines now so the next reply starts without delay. */
    fun warmUp() {
        if (settings.voiceEngine == "system") return
        if (settings.speechLanguage == "fa" && TinyAvaTts.isInstalled(app)) TinyAvaTts.warmUp(app)
        if (settings.speechLanguage != "hi" && kokoroReady) Kokoro.warmUp(app)
    }

    fun stop() {
        TinyAvaTts.stop()
        Kokoro.stop() // shared AudioOut; interrupts whichever voice is speaking
        if (usedCloud) cloud.stop()
        if (usedSystem) system.stop()
    }

    /** Loudness of the speech playing now (0..1), or null if this voice can't tell. */
    fun level(): Float? = if (measurable) AudioOut.level() else null

    fun shutdown() {
        stop()
        TinyAvaTts.unload()
        if (usedSystem) system.shutdown()
    }
}
