package com.jarvis.assistant.voice

import com.k2fsa.sherpa.onnx.GenerationConfig
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Compile/runtime guard for the sherpa-onnx API required by the Persian TTS frontend.
 *
 * The 1.13.8 API did not expose pre-tokenized input. Geode Ava requires the
 * tokens path, so keep this test to prevent accidental downgrade of the AAR.
 */
class SherpaTtsApiCompatibilityTest {
    @Test
    fun supportsPreTokenizedInput() {
        val tokens = arrayOf(arrayOf("k", "h", "a"))
        val config = GenerationConfig(tokens = tokens)

        assertEquals("k", config.tokens?.get(0)?.get(0))
        assertEquals(3, config.tokens?.get(0)?.size)
    }

    @Test
    fun supportsPrePhonemizedUnicodeInput() {
        val codepoints = arrayOf(intArrayOf(0x0061, 0x0062))
        val config = GenerationConfig(phonemeCodepoints = codepoints)

        assertEquals(0x0061, config.phonemeCodepoints?.get(0)?.get(0))
        assertEquals(2, config.phonemeCodepoints?.get(0)?.size)
    }
}
