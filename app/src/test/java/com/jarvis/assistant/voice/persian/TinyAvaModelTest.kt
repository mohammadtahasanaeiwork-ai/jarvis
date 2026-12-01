package com.jarvis.assistant.voice.persian

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAvaModelTest {
    @Test
    fun assetUrlsUseTheImmutableRepositoryRevision() {
        val prefix = "https://raw.githubusercontent.com/${TinyAvaModel.SOURCE_REPOSITORY}/${TinyAvaModel.SOURCE_REVISION}/"
        assertEquals(3, TinyAvaModel.assets.size)
        assertTrue(TinyAvaModel.assets.all { it.downloadUrl.startsWith(prefix) })
        assertTrue(TinyAvaModel.assets.all { it.gitBlobSha1.length == 40 })
    }

    @Test
    fun modelContractMatchesThePersianFrontend() {
        assertEquals(24_000, TinyAvaModel.SAMPLE_RATE)
        assertEquals(512, TinyAvaModel.MAX_TTS_TOKENS)
        assertEquals(256, TinyAvaModel.MAX_G2P_STEPS)
        assertEquals(64, TinyAvaModel.FRONTEND_FINGERPRINT.length)
        assertEquals(2, TinyAvaModel.VOICE_MANA)
    }
}
