package com.jarvis.assistant.voice.persian

import android.content.Context
import java.io.File

/**
 * Immutable INT8 Persian Zipformer-Transducer model bundle.
 * ONNX weights are verified by LFS SHA-256; tokens.txt is verified by Git blob SHA-1.
 */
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
        Asset("tokens.txt", 12_959L, gitBlobSha1 = "055891257377d4268ef8373291981802ab815998"),
    )

    val totalBytes: Long get() = assets.sumOf { it.sizeBytes }

    fun directory(context: Context): File = File(context.filesDir, "persian-asr-zipformer")
    fun file(context: Context, asset: Asset): File = File(directory(context), asset.fileName)

    fun isInstalled(context: Context): Boolean {
        val dir = directory(context)
        val marker = File(dir, ".verified")
        if (!marker.isFile || runCatching { marker.readText().trim() != SOURCE_REVISION }.getOrDefault(true)) return false
        return assets.all { asset ->
            file(context, asset).let { it.isFile && it.length() == asset.sizeBytes }
        }
    }
}
