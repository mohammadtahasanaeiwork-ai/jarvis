package com.jarvis.assistant.voice

import com.jarvis.assistant.ai.AiMode

/**
 * The Android platform speech service may send audio off-device. Never invoke it in explicit Offline mode
 * until Jarvis has a verified local recognizer for the selected language.
 */
object SpeechRecognitionPolicy {
    fun allowsPlatformRecognizer(mode: AiMode, locked: Boolean): Boolean =
        !locked && mode != AiMode.OFFLINE
}
