package com.jarvis.assistant

/** Pure, deterministic policy for the four independent Jarvis interaction controls. */
data class JarvisModes(
    val masterEnabled: Boolean,
    val chatEnabled: Boolean,
    val voiceEnabled: Boolean,
    val wakeStandbyEnabled: Boolean,
) {
    val chatAvailable: Boolean get() = masterEnabled && chatEnabled
    val voiceAvailable: Boolean get() = masterEnabled && voiceEnabled
    val wakeDetectionAvailable: Boolean get() = masterEnabled && (voiceEnabled || wakeStandbyEnabled)
    val needsMicrophone: Boolean get() = wakeDetectionAvailable
    val serviceNeeded: Boolean get() = masterEnabled && (chatEnabled || voiceEnabled || wakeStandbyEnabled)
    val spokenOutputAvailable: Boolean get() = voiceAvailable
}
