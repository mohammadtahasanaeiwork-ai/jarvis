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


/**
 * Conservative speech-onset detector used only while echo cancellation is active.
 * Requires several consecutive speech-level frames so a single echo/noise burst cannot interrupt speech.
 */
internal class BargeInVad(
    private val minimumLevel: Float = 0.02f,
    private val noiseMultiplier: Float = 4f,
    private val requiredFrames: Int = 3,
) {
    private var consecutiveSpeechFrames = 0

    init {
        require(minimumLevel >= 0f)
        require(noiseMultiplier > 0f)
        require(requiredFrames > 0)
    }

    fun observe(level: Float, noiseFloor: Float, gain: Float): Boolean {
        val threshold = maxOf(minimumLevel, noiseFloor.coerceAtLeast(0f) * gain.coerceAtLeast(1f) * noiseMultiplier)
        if (!level.isFinite() || level < threshold) {
            consecutiveSpeechFrames = 0
            return false
        }
        consecutiveSpeechFrames++
        if (consecutiveSpeechFrames < requiredFrames) return false
        consecutiveSpeechFrames = 0
        return true
    }

    fun reset() {
        consecutiveSpeechFrames = 0
    }
}
