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
    fun verifiesGitBlobContentsAndRejectsSameLengthTampering() {
        val payload = "tiny ava fixture".toByteArray()
        val file = java.io.File.createTempFile("tiny-ava-", ".fixture")
        try {
            file.writeBytes(payload)
            val asset = TinyAvaModel.Asset(
                fileName = file.name,
                sourcePath = "fixture",
                sizeBytes = payload.size.toLong(),
                gitBlobSha1 = GitBlobSha1.hash(file),
            )
            org.junit.Assert.assertTrue(TinyAvaModel.verifyAsset(asset, file))
            file.writeText("tiny ava fixturE")
            org.junit.Assert.assertEquals(payload.size.toLong(), file.length())
            org.junit.Assert.assertFalse(TinyAvaModel.verifyAsset(asset, file))
        } finally {
            file.delete()
        }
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
