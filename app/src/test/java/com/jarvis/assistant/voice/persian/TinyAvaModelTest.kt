package com.jarvis.assistant.voice.persian

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.security.MessageDigest
import org.junit.Test

class TinyAvaModelTest {
    @Test
    fun assetUrlsUseTheImmutableRepositoryRevision() {
        val prefix = "https://raw.githubusercontent.com/${TinyAvaModel.SOURCE_REPOSITORY}/${TinyAvaModel.SOURCE_REVISION}/"
        assertEquals(3, TinyAvaModel.assets.size)
        assertTrue(TinyAvaModel.assets.all { it.downloadUrl.startsWith(prefix) })
        assertTrue(TinyAvaModel.assets.all { it.sha256.matches(Regex("^[a-f0-9]{64}$")) })
        assertEquals("aa22db88525e657f1c1d44ba55ebb1e7e08d8693dcc6a5a22a5c053b518a600f", TinyAvaModel.assets[0].sha256)
        assertEquals("8d6635098a78d9c3c6af4fb0d01f7b6a5f3d4396fc10b0e61959b384c237a4bc", TinyAvaModel.assets[1].sha256)
        assertEquals("ee49d4f51882cd7acbcd28ce7ace570e47897018d03db410b6b883bcc818bed2", TinyAvaModel.assets[2].sha256)
    }

    @Test
    fun verifiesSha256ContentsAndRejectsSameLengthTampering() {
        val payload = "tiny ava fixture".toByteArray()
        val file = java.io.File.createTempFile("tiny-ava-", ".fixture")
        try {
            file.writeBytes(payload)
            val asset = TinyAvaModel.Asset(
                fileName = file.name,
                sourcePath = "fixture",
                sizeBytes = payload.size.toLong(),
                sha256 = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) },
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
