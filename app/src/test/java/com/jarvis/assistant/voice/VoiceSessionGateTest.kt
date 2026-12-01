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
