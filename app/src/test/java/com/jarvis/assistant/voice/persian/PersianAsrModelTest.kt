package com.jarvis.assistant.voice.persian

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianAsrModelTest {
    @Test
    fun pinsEveryRequiredAssetToOneImmutableRevision() {
        assertEquals(4, PersianAsrModel.assets.size)
        assertTrue(PersianAsrModel.assets.all { it.downloadUrl.contains(PersianAsrModel.SOURCE_REVISION) })
        assertEquals(115_757_880L, PersianAsrModel.totalBytes)
        assertTrue(PersianAsrModel.assets.all { it.sizeBytes > 0L })
        assertTrue(PersianAsrModel.assets.filter { it.sha256 != null }.all { it.sha256!!.length == 64 })
        assertTrue(PersianAsrModel.assets.filter { it.gitBlobSha1 != null }.all { it.gitBlobSha1!!.length == 40 })
    }

    @Test
    fun verifiesSha256AssetContentsAndRejectsCorruption() {
        val payload = "persian zipformer fixture".toByteArray()
        val file = java.io.File.createTempFile("asr-", ".fixture")
        try {
            file.writeBytes(payload)
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(payload)
                .joinToString("") { "%02x".format(it) }
            val asset = PersianAsrModel.Asset("fixture", payload.size.toLong(), sha256 = digest)
            org.junit.Assert.assertTrue(PersianAsrModel.verifyAsset(asset, file))
            file.writeBytes("persian zipformer fixturE".toByteArray())
            org.junit.Assert.assertFalse(PersianAsrModel.verifyAsset(asset, file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun verifiesGitBlobTokenContents() {
        val payload = "token fixture".toByteArray()
        val file = java.io.File.createTempFile("tokens-", ".fixture")
        try {
            file.writeBytes(payload)
            val asset = PersianAsrModel.Asset(
                "tokens",
                payload.size.toLong(),
                gitBlobSha1 = GitBlobSha1.hash(file),
            )
            org.junit.Assert.assertTrue(PersianAsrModel.verifyAsset(asset, file))
            file.writeText("token fixturE")
            org.junit.Assert.assertFalse(PersianAsrModel.verifyAsset(asset, file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun matchesThePublishedZipformerInferenceContract() {
        assertEquals(16_000, PersianAsrModel.SAMPLE_RATE)
        assertEquals(80, PersianAsrModel.FEATURE_DIM)
        assertEquals("modified_beam_search", PersianAsrModel.DECODING_METHOD)
        assertEquals(4, PersianAsrModel.MAX_ACTIVE_PATHS)
    }
}

class PersianAsrPostProcessorTest {
    @Test
    fun restoresPersianHalfSpacesAndArabicCharacterVariants() {
        assertEquals("می‌خواهم کتاب‌ها را ببینم", PersianAsrPostProcessor.process("مي خواهم كتاب ها را ببينم"))
        assertEquals("گران‌قیمت و فوق‌العاده", PersianAsrPostProcessor.process("گران قیمت و فوق العاده"))
        assertEquals("پیش‌بینی و گفت‌وگو", PersianAsrPostProcessor.process("پیش بینی و گفت و گو"))
    }

    @Test
    fun collapsesDuplicateHalfSpacesAndWhitespace() {
        assertEquals("می‌روم امروز", PersianAsrPostProcessor.process("می  \u200C \u200C روم   امروز"))
    }

    @Test
    fun stripsTheWakePhraseWithoutDroppingTheCommand() {
        assertEquals("به مامان زنگ بزن", PersianAsrPostProcessor.stripWakePrefix("جارویس، به مامان زنگ بزن"))
        assertEquals("باز کن", PersianAsrPostProcessor.stripWakePrefix("Hey Jarvis, باز کن"))
        assertEquals("باز کن", PersianAsrPostProcessor.stripWakePrefix("Jarvis باز کن", "Jarvis"))
    }
}
