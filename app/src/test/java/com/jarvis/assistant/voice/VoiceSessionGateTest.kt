package com.jarvis.assistant.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSessionGateTest {
    @Test
    fun currentTurnRemainsValidUntilCancelled() {
        val gate = VoiceSessionGate()
        val token = gate.begin()

        assertTrue(gate.isCurrent(token))
        gate.cancel()
        assertFalse(gate.isCurrent(token))
    }

    @Test
    fun startingANewTurnInvalidatesThePreviousTurn() {
        val gate = VoiceSessionGate()
        val previous = gate.begin()
        val current = gate.begin()

        assertFalse(gate.isCurrent(previous))
        assertTrue(gate.isCurrent(current))
    }

    @Test
    fun cancellationAlsoInvalidatesACompletedButNotYetDeliveredResult() {
        val gate = VoiceSessionGate()
        val token = gate.begin()

        // Models the race where native decoding finished but its main-thread callback is queued.
        gate.cancel()

        assertFalse(gate.isCurrent(token))
    }

    @Test
    fun aLaterTurnCanStartAfterCancellation() {
        val gate = VoiceSessionGate()
        val cancelled = gate.begin()
        gate.cancel()
        val next = gate.begin()

        assertFalse(gate.isCurrent(cancelled))
        assertTrue(gate.isCurrent(next))
    }
}


class BargeInVadTest {
    @Test
    fun requiresSeveralConsecutiveSpeechFrames() {
        val vad = BargeInVad(requiredFrames = 3)

        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        assertTrue(vad.observe(0.05f, 0.001f, 1f))
    }

    @Test
    fun aQuietFrameResetsTheSpeechCandidate() {
        val vad = BargeInVad(requiredFrames = 3)

        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        assertFalse(vad.observe(0.00f, 0.001f, 1f))
        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        assertTrue(vad.observe(0.05f, 0.001f, 1f))
    }

    @Test
    fun thresholdTracksRoomNoiseAndMicrophoneGain() {
        val vad = BargeInVad(requiredFrames = 2)

        assertFalse(vad.observe(0.05f, 0.01f, 2f))
        assertFalse(vad.observe(0.05f, 0.01f, 2f))
        assertFalse(vad.observe(0.09f, 0.01f, 2f))
        assertTrue(vad.observe(0.09f, 0.01f, 2f))
    }

    @Test
    fun resetDropsAnIncompleteCandidate() {
        val vad = BargeInVad(requiredFrames = 2)

        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        vad.reset()
        assertFalse(vad.observe(0.05f, 0.001f, 1f))
        assertTrue(vad.observe(0.05f, 0.001f, 1f))
    }
}
