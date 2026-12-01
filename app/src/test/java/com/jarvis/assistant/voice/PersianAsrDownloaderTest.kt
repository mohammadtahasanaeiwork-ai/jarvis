package com.jarvis.assistant.voice

import com.jarvis.assistant.voice.persian.PersianAsrModel
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

class PersianAsrDownloaderTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun resumesAnInterruptedAssetWithHttpRange() {
        val payload = "verified Persian ASR fixture".toByteArray()
        val split = 9
        val asset = PersianAsrModel.Asset("fixture.bin", payload.size.toLong(), sha256 = sha256(payload))
        val directory = tmp.newFolder("asr")
        val destination = File(directory, asset.fileName)
        val part = File(directory, asset.fileName + ".part").apply {
            writeBytes(payload.copyOfRange(0, split))
        }
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Range", "bytes " + split + "-" + payload.lastIndex + "/" + payload.size)
                .setBody(Buffer().write(payload.copyOfRange(split, payload.size))),
        )
        server.start()
        try {
            ModelDownloader.downloadVerifiedPersianAsrAsset(
                asset = asset,
                destination = destination,
                client = OkHttpClient(),
                url = server.url("/model").toString(),
            )
            assertEquals("bytes=" + split + "-", server.takeRequest().getHeader("Range"))
            assertArrayEquals(payload, destination.readBytes())
            assertFalse(part.exists())
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun restartsFromZeroWhenServerIgnoresRange() {
        val payload = "complete model fixture".toByteArray()
        val asset = PersianAsrModel.Asset("fixture.bin", payload.size.toLong(), sha256 = sha256(payload))
        val directory = tmp.newFolder("restart")
        val destination = File(directory, asset.fileName)
        val partial = File(directory, asset.fileName + ".part")
        partial.writeText("old partial")
        val initialPartialLength = partial.length()
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(payload)))
        server.start()
        try {
            ModelDownloader.downloadVerifiedPersianAsrAsset(
                asset = asset,
                destination = destination,
                client = OkHttpClient(),
                url = server.url("/model").toString(),
            )
            assertEquals("bytes=" + initialPartialLength + "-", server.takeRequest().getHeader("Range"))
            assertArrayEquals(payload, destination.readBytes())
        } finally {
            server.shutdown()
        }
    }
}
