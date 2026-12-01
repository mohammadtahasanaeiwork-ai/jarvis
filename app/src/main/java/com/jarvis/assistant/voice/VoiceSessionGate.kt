package com.jarvis.assistant.voice

/**
 * Identifies the currently accepted microphone turn.
 *
 * Native ASR can finish after a user cancels or starts another turn. Comparing its token at
 * callback delivery prevents an old transcript from being mistaken for the current request.
 */
internal class VoiceSessionGate {
    private var generation = 0L

    @Synchronized
    fun begin(): Long = ++generation

    @Synchronized
    fun cancel(): Long = ++generation

    @Synchronized
    fun isCurrent(token: Long): Boolean = token == generation
}
