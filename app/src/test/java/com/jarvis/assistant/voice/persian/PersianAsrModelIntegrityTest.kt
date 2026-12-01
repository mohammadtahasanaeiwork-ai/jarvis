package com.jarvis.assistant.voice.persian

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PersianAsrModelIntegrityTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun sha256VerificationRejectsSameLengthCorruption() {
        val file = temporaryFolder.newFile("encoder.fixture")
        file.writeBytes("persian model fixture".toByteArray())

        val asset = PersianAsrModel.Asset(
            fileName = "encoder.fixture",
            sizeBytes = 21L,
            sha256 = "269f6a5c036a8c3a73c4bce74bf30281646960a25905cfe25155e3ec803ea8fd",
        )

        assertTrue(PersianAsrModel.verifyAsset(asset, file))

        // Keep the byte count unchanged: a size-only installed check would miss this corruption.
        file.writeBytes("persian model corrupt".toByteArray())
        assertFalse(PersianAsrModel.verifyAsset(asset, file))
    }
}
