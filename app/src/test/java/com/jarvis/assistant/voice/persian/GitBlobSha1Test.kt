package com.jarvis.assistant.voice.persian

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class GitBlobSha1Test {
    @Test
    fun matchesKnownGitBlobForHello() {
        val file = File.createTempFile("git-blob", ".txt")
        try {
            file.writeText("hello")
            assertEquals("b6fc4c620b67d95f953a5c1c1230aaab5db5a1b0", GitBlobSha1.hash(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun matchesKnownGitBlobForEmptyFile() {
        val file = File.createTempFile("git-blob-empty", ".txt")
        try {
            file.writeBytes(byteArrayOf())
            assertEquals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391", GitBlobSha1.hash(file))
        } finally {
            file.delete()
        }
    }
}
