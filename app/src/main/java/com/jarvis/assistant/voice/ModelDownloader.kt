package com.jarvis.assistant.voice

import android.content.Context
import com.jarvis.assistant.voice.persian.GitBlobSha1
import com.jarvis.assistant.voice.persian.TinyAvaModel
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

/** Downloads and unpacks the on-device voice models. */
object ModelDownloader {

    /** The "Hey Jarvis" keyword model: a 17 MB download, of which only ~5 MB of int8 files are kept. */
    fun downloadWakeWord(context: Context, progress: (Int) -> Unit) {
        download(context, WakeModel.URL, WakeModel.dir(context), progress, ::openTarBz2)
        prune(WakeModel.dir(context), WakeModel.KEEP_FILES)
    }

    /** Offline speech recognition for commands (57 MB download). */
    fun downloadSpeech(context: Context, progress: (Int) -> Unit) {
        download(context, SpeechModel.URL, SpeechModel.dir(context), progress, ::openTarBz2)
        prune(SpeechModel.dir(context), SpeechModel.KEEP_FILES)
    }

    /** Deletes everything in [dir] except [keep] (sample audio, unused model variants). */
    internal fun prune(dir: File, keep: Set<String>) =
        dir.walkBottomUp().filter { it != dir && it.name !in keep }.forEach { it.delete() }

    /** The ~100 MB Kokoro voice. */
    fun downloadKokoro(context: Context, progress: (Int) -> Unit) =
        download(context, Kokoro.MODEL_URL, Kokoro.modelDir(context), progress, ::openTarBz2)

    /**
     * Downloads the three pinned Tiny-Ava v2 ONNX files, verifies each Git blob SHA-1 and
     * byte length, then atomically installs the complete model directory.
     */
    fun downloadTinyAva(context: Context, progress: (Int) -> Unit) {
        val target = TinyAvaModel.directory(context)
        val staging = File(target.parentFile, target.name + ".new")
        val backup = File(target.parentFile, target.name + ".old")
        staging.deleteRecursively()
        if (!staging.mkdirs()) throw IOException("Could not create Tiny-Ava staging directory")

        val totalBytes = TinyAvaModel.assets.sumOf { it.sizeBytes }
        var completedBytes = 0L
        var backupCreated = false
        var newModelInstalled = false
        try {
            for (asset in TinyAvaModel.assets) {
                val destination = File(staging, asset.fileName)
                downloadVerifiedAsset(asset, destination) { currentBytes ->
                    val percent = ((completedBytes + currentBytes) * 95L / totalBytes).toInt()
                    progress(percent.coerceIn(0, 95))
                }
                completedBytes += asset.sizeBytes
            }

            File(staging, ".verified").writeText(TinyAvaModel.SOURCE_REVISION)
            backup.deleteRecursively()
            if (target.exists()) {
                if (!target.renameTo(backup)) throw IOException("Could not move the previous Tiny-Ava model aside")
                backupCreated = true
            }
            if (!staging.renameTo(target)) throw IOException("Could not atomically install Tiny-Ava")
            newModelInstalled = true
            if (!TinyAvaModel.isInstalled(context)) throw IOException("Installed Tiny-Ava files failed final verification")

            if (backupCreated) backup.deleteRecursively()
            progress(100)
        } catch (error: Throwable) {
            if (newModelInstalled) target.deleteRecursively()
            if (backupCreated && backup.exists()) backup.renameTo(target)
            throw error
        } finally {
            staging.deleteRecursively()
            if (backup.exists() && target.exists()) backup.deleteRecursively()
        }
    }

    private val tinyAvaHttp = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private fun downloadVerifiedAsset(
        asset: TinyAvaModel.Asset,
        destination: File,
        progress: (Long) -> Unit,
    ) {
        destination.parentFile?.mkdirs()
        val part = File(destination.parentFile, destination.name + ".part")
        part.delete()
        val digest = GitBlobSha1.newDigest(asset.sizeBytes)
        var downloaded = 0L
        try {
            tinyAvaHttp.newCall(Request.Builder().url(asset.downloadUrl).build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Tiny-Ava download failed: HTTP ${response.code}")
                val body = response.body ?: throw IOException("Tiny-Ava download returned an empty body")
                val contentLength = body.contentLength()
                if (contentLength >= 0L && contentLength != asset.sizeBytes) {
                    throw IOException("Unexpected size for ${asset.fileName}: expected ${asset.sizeBytes}, got $contentLength")
                }
                body.byteStream().use { input ->
                    part.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            downloaded += count
                            if (downloaded > asset.sizeBytes) throw IOException("Tiny-Ava asset is larger than expected: ${asset.fileName}")
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            progress(downloaded)
                        }
                    }
                }
            }
            if (downloaded != asset.sizeBytes) {
                throw IOException("Incomplete Tiny-Ava asset ${asset.fileName}: expected ${asset.sizeBytes}, got $downloaded")
            }
            val actualHash = GitBlobSha1.toHex(digest.digest())
            if (actualHash != asset.gitBlobSha1) {
                throw IOException("Integrity check failed for ${asset.fileName}: Git blob SHA-1 mismatch")
            }
            if (!part.renameTo(destination)) throw IOException("Could not finalize ${asset.fileName}")
        } catch (error: Throwable) {
            part.delete()
            throw error
        }
    }

    private fun download(
        context: Context,
        url: String,
        target: File,
        progress: (Int) -> Unit,
        open: (InputStream) -> ArchiveInputStream<*>,
    ) {
        val tmp = File(context.cacheDir, target.name + ".download")
        OkHttpClient().newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Download failed: HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("Empty download")
            val total = body.contentLength()
            body.byteStream().use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var last = -1
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        // The last 10% of the bar covers unpacking.
                        val pct = if (total > 0) (done * 90 / total).toInt() else 0
                        if (pct != last) { last = pct; progress(pct) }
                    }
                }
            }
        }
        try {
            unpack(tmp, target, open)
        } finally {
            tmp.delete()
        }
        progress(100)
    }

    /** Unpacks [file] into [target], dropping the archive's top-level folder. */
    internal fun unpack(file: File, target: File, open: (InputStream) -> ArchiveInputStream<*>) {
        // Unpack next to the target, then swap in, so a failed unpack never leaves a half-installed model.
        val staging = File(target.parentFile, target.name + ".new").apply { deleteRecursively(); mkdirs() }
        val root = staging.canonicalPath + File.separator
        try {
            open(file.inputStream()).use { archive ->
                while (true) {
                    val entry = archive.nextEntry ?: break
                    // Strip the archive's top-level folder.
                    val relative = entry.name.substringAfter('/', "")
                    if (relative.isEmpty()) continue
                    val file = File(staging, relative)
                    if (!file.canonicalPath.startsWith(root)) throw IOException("Bad archive entry ${entry.name}")
                    if (entry.isDirectory) file.mkdirs()
                    else {
                        file.parentFile?.mkdirs()
                        file.outputStream().use { archive.copyTo(it) }
                    }
                }
            }
            target.deleteRecursively()
            if (!staging.renameTo(target)) throw IOException("Could not install model")
        } finally {
            staging.deleteRecursively()
        }
    }

    internal fun openTarBz2(input: InputStream): ArchiveInputStream<*> =
        TarArchiveInputStream(BZip2CompressorInputStream(input.buffered()))
}
