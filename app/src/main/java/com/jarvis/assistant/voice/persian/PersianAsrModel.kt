package com.jarvis.assistant.voice.persian

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

object PersianAsrModel {
    const val SOURCE_REPOSITORY = "ramin-mahmoodi/persian-zipformer-asr"
    const val SOURCE_REVISION = "e3f55d6364899ec4d3d627d7416b8e0168b9cb5b"
    const val SAMPLE_RATE = 16_000
    const val FEATURE_DIM = 80
    const val NUM_THREADS = 3
    const val DECODING_METHOD = "modified_beam_search"
    const val MAX_ACTIVE_PATHS = 4

    data class Asset(
        val fileName: String,
        val sizeBytes: Long,
        val sha256: String? = null,
        val gitBlobSha1: String? = null,
    ) {
        init {
            require((sha256 != null) xor (gitBlobSha1 != null)) {
                "Each Persian ASR asset must declare exactly one integrity hash"
            }
        }
        val downloadUrl: String
            get() = "https://huggingface.co/$SOURCE_REPOSITORY/resolve/$SOURCE_REVISION/$fileName"
    }

    val assets = listOf(
        Asset("encoder.int8.onnx", 113_609_320L, sha256 = "08735923618e196bd093b369f6843c8a390a6113a391e7b7095115582fd2cd27"),
        Asset("decoder.int8.onnx", 1_736_806L, sha256 = "9d4ad2da0335d86d8638ff026e6b37247d97df940af6ad40bba671af5fd4aa9d"),
        Asset("joiner.int8.onnx", 398_795L, sha256 = "a2a4a30585dc53e46afafd03690181107a610f67ff0e29cab460ec16df5cc00b"),
        Asset("tokens.txt", 12_959L, sha256 = "435f9e09a290c764670044e54c2450670fc2eab50176cd912734fa6f92ab166f"),
    )

    val totalBytes: Long get() = assets.sumOf { it.sizeBytes }
    fun directory(context: Context): File = File(context.filesDir, "persian-asr-zipformer")
    fun file(context: Context, asset: Asset): File = File(directory(context), asset.fileName)

    /** Full integrity check. Call from a worker thread: the encoder alone is over 100 MB. */
    fun verifyAsset(asset: Asset, file: File): Boolean {
        if (!file.isFile || file.length() != asset.sizeBytes) return false
        val actual = if (asset.sha256 != null) {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).buffered().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            GitBlobSha1.toHex(digest.digest())
        } else GitBlobSha1.hash(file)
        return actual.equals(asset.sha256 ?: asset.gitBlobSha1, ignoreCase = true)
    }

    /** Fast marker/size check for UI. Not a substitute for verifyInstalled before loading. */
    fun isInstalled(context: Context): Boolean {
        val dir = directory(context)
        val marker = File(dir, ".verified")
        if (!marker.isFile || runCatching { marker.readText().trim() != SOURCE_REVISION }.getOrDefault(true)) return false
        return assets.all { asset -> file(context, asset).let { it.isFile && it.length() == asset.sizeBytes } }
    }

    /** Re-hashes every file before native inference so post-download corruption is not trusted. */
    fun verifyInstalled(context: Context): Boolean {
        val dir = directory(context)
        val marker = File(dir, ".verified")
        if (!marker.isFile || runCatching { marker.readText().trim() != SOURCE_REVISION }.getOrDefault(true)) return false
        return assets.all { asset -> verifyAsset(asset, file(context, asset)) }
    }
}
