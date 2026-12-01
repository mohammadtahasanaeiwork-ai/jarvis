package com.jarvis.assistant.voice.persian

import android.content.Context
import java.io.File

object TinyAvaModel {
    const val SOURCE_REPOSITORY = "mallahyari/tiny-ava"
    const val SOURCE_REVISION = "e980a0c3e777c5a05566f32d86349985beef2255"
    const val SAMPLE_RATE = 24_000
    const val MAX_TTS_TOKENS = 512
    const val MAX_G2P_STEPS = 256
    const val FRONTEND_FINGERPRINT = "33d3291d78b2f29ff5fdde148df7a0732ca8642c1b9da7bc3954e3b62021863d"
    const val VOICE_PARISA = 0
    const val VOICE_MANA = 2

    data class Asset(
        val fileName: String,
        val sourcePath: String,
        val sizeBytes: Long,
        val gitBlobSha1: String,
    ) {
        val downloadUrl: String
            get() = "https://raw.githubusercontent.com/$SOURCE_REPOSITORY/$SOURCE_REVISION/$sourcePath"
    }

    val assets: List<Asset> = listOf(
        Asset("g2p_encoder.onnx", "android-app/app/src/main/assets/models/g2p_encoder.onnx", 3_459_754L, "4552ee4941dd67ff3e4adb26e5c47787cd947b21"),
        Asset("g2p_decoder.onnx", "android-app/app/src/main/assets/models/g2p_decoder.onnx", 5_305_604L, "29d7ef2f6c8ca944d9ad655625e1d194a3b757a2"),
        Asset("tiny-ava-v2.onnx", "android-app/app/src/main/assets/models/tiny-ava-v2.onnx", 36_034_045L, "ae801508cd75ae8dae44c186a0c5c0af0f394e77"),
    )

    fun directory(context: Context): File = File(context.filesDir, "tiny-ava-v2")
    fun file(context: Context, asset: Asset): File = File(directory(context), asset.fileName)

    /** Full content check. Call from a worker thread, never from UI/model-status rendering. */
    fun verifyAsset(asset: Asset, file: File): Boolean =
        file.isFile && file.length() == asset.sizeBytes &&
            GitBlobSha1.hash(file).equals(asset.gitBlobSha1, ignoreCase = true)

    /** Fast marker/size check for UI. Not a substitute for verifyInstalled before inference. */
    fun isInstalled(context: Context): Boolean {
        val dir = directory(context)
        val marker = File(dir, ".verified")
        if (!marker.isFile || runCatching { marker.readText().trim() != SOURCE_REVISION }.getOrDefault(true)) return false
        return assets.all { asset -> file(context, asset).let { it.isFile && it.length() == asset.sizeBytes } }
    }

    /** Re-hashes all three model files before opening ONNX sessions. */
    fun verifyInstalled(context: Context): Boolean {
        val dir = directory(context)
        val marker = File(dir, ".verified")
        if (!marker.isFile || runCatching { marker.readText().trim() != SOURCE_REVISION }.getOrDefault(true)) return false
        return assets.all { asset -> verifyAsset(asset, file(context, asset)) }
    }
}
