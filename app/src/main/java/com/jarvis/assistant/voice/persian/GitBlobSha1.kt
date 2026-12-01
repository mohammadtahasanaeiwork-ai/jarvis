package com.jarvis.assistant.voice.persian

import java.io.File
import java.security.MessageDigest

/** Computes Git's content-addressed blob SHA-1, including the "blob <size>\\0" header. */
internal object GitBlobSha1 {
    fun newDigest(sizeBytes: Long): MessageDigest {
        val digest = MessageDigest.getInstance("SHA-1")
        digest.update("blob $sizeBytes\u0000".toByteArray(Charsets.UTF_8))
        return digest
    }

    fun hash(file: File): String {
        val digest = newDigest(file.length())
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return toHex(digest.digest())
    }

    fun toHex(bytes: ByteArray): String {
        val alphabet = "0123456789abcdef"
        return buildString(bytes.size * 2) {
            for (byte in bytes) {
                val value = byte.toInt() and 0xFF
                append(alphabet[value ushr 4])
                append(alphabet[value and 0x0F])
            }
        }
    }
}
