package com.jarvis.assistant.voice.persian

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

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
        val sha256: String,
    ) {
        val downloadUrl: String
            get() = "https://raw.githubusercontent.com/$SOURCE_REPOSITORY/$SOURCE_REVISION/$sourcePath"
    }

    val assets: List<Asset> = listOf(
        Asset("g2p_encoder.onnx", "android-app/app/src/main/assets/models/g2p_encoder.onnx", 3_459_754L, "aa22db88525e657f1c1d44ba55ebb1e7e08d8693dcc6a5a22a5c053b518a600f"),
        Asset("g2p_decoder.onnx", "android-app/app/src/main/assets/models/g2p_decoder.onnx", 5_305_604L, "8d6635098a78d9c3c6af4fb0d01f7b6a5f3d4396fc10b0e61959b384c237a4bc"),
        Asset("tiny-ava-v2.onnx", "android-app/app/src/main/assets/models/tiny-ava-v2.onnx", 36_034_045L, "ee49d4f51882cd7acbcd28ce7ace570e47897018d03db410b6b883bcc818bed2"),
    )

    fun directory(context: Context): File = File(context.filesDir, "tiny-ava-v2")
    fun file(context: Context, asset: Asset): File = File(directory(context), asset.fileName)

    /** Full SHA-256 content check. Call from a worker thread, never from UI/model-status rendering. */
    fun verifyAsset(asset: Asset, file: File): Boolean {
        if (!file.isFile || file.length() != asset.sizeBytes) return false
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return GitBlobSha1.toHex(digest.digest()).equals(asset.sha256, ignoreCase = true)
    }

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
