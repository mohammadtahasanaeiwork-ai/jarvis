package com.jarvis.assistant.voice

import com.jarvis.assistant.voice.persian.GitBlobSha1
import com.jarvis.assistant.voice.persian.TinyAvaModel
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

class TinyAvaDownloaderTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun assetFor(payload: ByteArray): TinyAvaModel.Asset {
        val hashFile = tmp.newFile("tiny-ava-hash-fixture")
        hashFile.writeBytes(payload)
        return TinyAvaModel.Asset(
            fileName = "fixture.bin",
            sourcePath = "fixture.bin",
            sizeBytes = payload.size.toLong(),
            gitBlobSha1 = GitBlobSha1.hash(hashFile),
        )
    }

    @Test
    fun resumesAnInterruptedAssetWithHttpRange() {
        val payload = "verified Tiny-Ava model fixture".toByteArray()
        val split = 11
        val asset = assetFor(payload)
        val directory = tmp.newFolder("tiny-ava-resume")
        val destination = File(directory, asset.fileName)
        val part = File(directory, asset.fileName + ".part").apply {
            writeBytes(payload.copyOfRange(0, split))
        }
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Range", "bytes $split-${payload.lastIndex}/${payload.size}")
                .setBody(Buffer().write(payload.copyOfRange(split, payload.size))),
        )
        server.start()
        try {
            ModelDownloader.downloadVerifiedTinyAvaAsset(
                asset = asset,
                destination = destination,
                client = OkHttpClient(),
                url = server.url("/model").toString(),
            )
            assertEquals("bytes=$split-", server.takeRequest().getHeader("Range"))
            assertArrayEquals(payload, destination.readBytes())
            assertFalse(part.exists())
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun restartsFromZeroWhenServerIgnoresRange() {
        val payload = "complete Tiny-Ava fixture".toByteArray()
        val asset = assetFor(payload)
        val directory = tmp.newFolder("tiny-ava-restart")
        val destination = File(directory, asset.fileName)
        val partial = File(directory, asset.fileName + ".part")
        partial.writeText("old partial")
        val initialPartialLength = partial.length()
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(payload)))
        server.start()
        try {
            ModelDownloader.downloadVerifiedTinyAvaAsset(
                asset = asset,
                destination = destination,
                client = OkHttpClient(),
                url = server.url("/model").toString(),
            )
            assertEquals("bytes=$initialPartialLength-", server.takeRequest().getHeader("Range"))
            assertArrayEquals(payload, destination.readBytes())
            assertFalse(partial.exists())
        } finally {
            server.shutdown()
        }
    }
}
