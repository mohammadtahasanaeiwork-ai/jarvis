package com.jarvis.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisModesTest {
    @Test fun masterOffDisablesEveryChannel() {
        val m = JarvisModes(false, true, true, true)
        assertFalse(m.chatAvailable); assertFalse(m.voiceAvailable)
        assertFalse(m.wakeDetectionAvailable); assertFalse(m.serviceNeeded)
    }
    @Test fun chatOnlyDoesNotRequireMicrophone() {
        val m = JarvisModes(true, true, false, false)
        assertTrue(m.chatAvailable); assertFalse(m.voiceAvailable)
        assertFalse(m.needsMicrophone); assertTrue(m.serviceNeeded)
    }
    @Test fun voiceOnlyDisablesTextChannel() {
        val m = JarvisModes(true, false, true, false)
        assertFalse(m.chatAvailable); assertTrue(m.voiceAvailable)
        assertTrue(m.needsMicrophone); assertTrue(m.serviceNeeded)
    }
    @Test fun wakeStandbyWorksWithVoiceAndChatOff() {
        val m = JarvisModes(true, false, false, true)
        assertFalse(m.chatAvailable); assertFalse(m.voiceAvailable)
        assertTrue(m.wakeDetectionAvailable); assertTrue(m.needsMicrophone)
        assertTrue(m.serviceNeeded)
    }
    @Test fun bothChannelsOffStopsServiceUnlessWakeStandbyIsOn() {
        assertFalse(JarvisModes(true, false, false, false).serviceNeeded)
        assertTrue(JarvisModes(true, false, false, true).serviceNeeded)
    }
    @Test fun chatAndVoiceCanRunTogether() {
        val m = JarvisModes(true, true, true, false)
        assertTrue(m.chatAvailable); assertTrue(m.voiceAvailable)
        assertTrue(m.spokenOutputAvailable)
    }
}
