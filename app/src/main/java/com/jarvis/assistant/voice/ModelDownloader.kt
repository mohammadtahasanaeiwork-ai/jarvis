package com.jarvis.assistant.voice

import android.content.Context
import android.os.StatFs
import com.jarvis.assistant.voice.persian.GitBlobSha1
import com.jarvis.assistant.voice.persian.PersianAsrModel
import com.jarvis.assistant.voice.persian.TinyAvaModel
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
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
        if (TinyAvaModel.verifyInstalled(context)) {
            progress(100)
            return
        }

        val totalBytes = TinyAvaModel.assets.sumOf { it.sizeBytes }
        requireAvailableStorage(context, totalBytes)

        val target = TinyAvaModel.directory(context)
        val staging = File(target.parentFile, target.name + ".new")
        val backup = File(target.parentFile, target.name + ".old")
        if (!staging.exists() && !staging.mkdirs()) {
            throw IOException("Could not create Tiny-Ava staging directory")
        }
        var completedBytes = 0L
        var backupCreated = false
        var newModelInstalled = false
        var installationComplete = false
        try {
            for (asset in TinyAvaModel.assets) {
                val destination = File(staging, asset.fileName)
                if (TinyAvaModel.verifyAsset(asset, destination)) {
                    completedBytes += asset.sizeBytes
                    progress((completedBytes * 95L / totalBytes).toInt().coerceIn(0, 95))
                    continue
                }
                destination.delete()
                downloadVerifiedTinyAvaAsset(asset, destination) { currentBytes ->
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
            if (!TinyAvaModel.verifyInstalled(context)) {
                throw IOException("Installed Tiny-Ava files failed final content-integrity verification")
            }

            if (backupCreated) backup.deleteRecursively()
            installationComplete = true
            progress(100)
        } catch (error: Throwable) {
            if (newModelInstalled) target.deleteRecursively()
            if (backupCreated && backup.exists()) backup.renameTo(target)
            throw error
        } finally {
            // Keep staged files and .part downloads after network failures so the next attempt resumes.
            if (installationComplete) staging.deleteRecursively()
            if (installationComplete && backup.exists()) backup.deleteRecursively()
        }
    }

    /** Testable HTTP Range downloader. Partial bytes are retained only until content verification succeeds. */
    internal fun downloadVerifiedTinyAvaAsset(
        asset: TinyAvaModel.Asset,
        destination: File,
        client: OkHttpClient = tinyAvaHttp,
        url: String = asset.downloadUrl,
        progress: (Long) -> Unit = {},
    ) {
        destination.parentFile?.mkdirs()
        val part = File(destination.parentFile, destination.name + ".part")
        var offset = part.length()
        if (offset > asset.sizeBytes) {
            part.delete()
            offset = 0L
        }
        if (offset == asset.sizeBytes) {
            if (TinyAvaModel.verifyAsset(asset, part)) {
                destination.delete()
                if (!part.renameTo(destination)) throw IOException("Could not finalize Tiny-Ava asset ${asset.fileName}")
                progress(asset.sizeBytes)
                return
            }
            part.delete()
            offset = 0L
        }

        var digest = GitBlobSha1.newDigest(asset.sizeBytes)
        if (offset > 0L) {
            FileInputStream(part).buffered().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
        }

        val request = Request.Builder().url(url).apply {
            if (offset > 0L) header("Range", "bytes=$offset-")
        }.build()

        client.newCall(request).execute().use { response ->
            val append = offset > 0L && response.code == 206
            if (append) {
                val contentRange = response.header("Content-Range").orEmpty()
                if (!contentRange.startsWith("bytes $offset-")) {
                    throw IOException("Tiny-Ava server returned an invalid Content-Range")
                }
            } else if (response.code == 200) {
                // A server that ignores Range requires a clean restart, never an append.
                offset = 0L
                digest = GitBlobSha1.newDigest(asset.sizeBytes)
            } else {
                throw IOException("Tiny-Ava download failed: HTTP ${response.code}")
            }

            val body = response.body ?: throw IOException("Tiny-Ava download returned an empty body")
            val expectedResponseBytes = asset.sizeBytes - offset
            val contentLength = body.contentLength()
            if (contentLength >= 0L && contentLength != expectedResponseBytes) {
                throw IOException("Unexpected response length for ${asset.fileName}")
            }

            var downloaded = offset
            FileOutputStream(part, append).use { output ->
                val input = body.byteStream()
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    downloaded += count
                    if (downloaded > asset.sizeBytes) {
                        throw IOException("Tiny-Ava asset is larger than expected: ${asset.fileName}")
                    }
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                    progress(downloaded)
                }
                output.flush()
                output.fd.sync()
            }

            if (downloaded != asset.sizeBytes) {
                throw IOException("Incomplete Tiny-Ava asset ${asset.fileName}; partial data retained for resume")
            }
            val actualHash = GitBlobSha1.toHex(digest.digest())
            if (!actualHash.equals(asset.gitBlobSha1, ignoreCase = true)) {
                part.delete()
                throw IOException("Integrity check failed for Tiny-Ava asset ${asset.fileName}")
            }
            destination.delete()
            if (!part.renameTo(destination)) throw IOException("Could not finalize Tiny-Ava asset ${asset.fileName}")
        }
    }

    private const val DOWNLOAD_SPACE_RESERVE_BYTES = 32L * 1024L * 1024L

    private fun requireAvailableStorage(context: Context, modelBytes: Long) {
        val availableBytes = StatFs(context.filesDir.absolutePath).availableBytes
        requireSufficientSpace(availableBytes, modelBytes)
    }

    internal fun requireSufficientSpace(
        availableBytes: Long,
        modelBytes: Long,
        reserveBytes: Long = DOWNLOAD_SPACE_RESERVE_BYTES,
    ) {
        val requiredBytes = modelBytes + reserveBytes
        if (availableBytes < requiredBytes) {
            val requiredMb = (requiredBytes + 1_048_575L) / 1_048_576L
            val availableMb = availableBytes.coerceAtLeast(0L) / 1_048_576L
            throw IOException("Not enough free storage for the Persian model. Need at least $requiredMb MB including a safety reserve; $availableMb MB is available.")
        }
    }

    private val tinyAvaHttp = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    /**
     * Downloads the pinned Persian Zipformer bundle. Partial .part files are retained after
     * network errors and resumed with HTTP Range on the next attempt. The previous installed
     * model is not replaced until every asset has passed its size and cryptographic hash check.
     */
    fun downloadPersianAsr(context: Context, progress: (Int) -> Unit) {
        // Size/marker checks are only for UI. Re-hash every asset here so same-size corruption
        // is repaired instead of leaving the model permanently marked unavailable.
        if (PersianAsrModel.verifyInstalled(context)) {
            progress(100)
            return
        }

        val totalBytes = PersianAsrModel.totalBytes
        requireAvailableStorage(context, totalBytes)

        val target = PersianAsrModel.directory(context)
        val staging = File(target.parentFile, target.name + ".new")
        val backup = File(target.parentFile, target.name + ".old")
        if (!staging.exists() && !staging.mkdirs()) {
            throw IOException("Could not create Persian ASR staging directory")
        }

        var completedBytes = 0L
        for (asset in PersianAsrModel.assets) {
            val destination = File(staging, asset.fileName)
            if (verifyPersianAsrAsset(asset, destination)) {
                completedBytes += asset.sizeBytes
                progress((completedBytes * 95L / totalBytes).toInt().coerceIn(0, 95))
                continue
            }
            destination.delete()
            downloadVerifiedPersianAsrAsset(asset, destination, tinyAvaHttp) { currentBytes ->
                val percent = ((completedBytes + currentBytes) * 95L / totalBytes).toInt()
                progress(percent.coerceIn(0, 95))
            }
            completedBytes += asset.sizeBytes
        }

        File(staging, ".verified").writeText(PersianAsrModel.SOURCE_REVISION)
        var backupCreated = false
        var newModelInstalled = false
        try {
            backup.deleteRecursively()
            if (target.exists()) {
                if (!target.renameTo(backup)) throw IOException("Could not preserve the previous Persian ASR model")
                backupCreated = true
            }
            if (!staging.renameTo(target)) throw IOException("Could not atomically install the Persian ASR model")
            newModelInstalled = true
            if (!PersianAsrModel.verifyInstalled(context)) {
                throw IOException("Installed Persian ASR model failed final content-integrity verification")
            }
            if (backupCreated) backup.deleteRecursively()
            progress(100)
        } catch (error: Throwable) {
            if (newModelInstalled) target.deleteRecursively()
            if (backupCreated && backup.exists()) backup.renameTo(target)
            throw error
        } finally {
            // Keep staging and .part files on download failures so the next attempt can resume.
            if (backup.exists() && target.exists()) backup.deleteRecursively()
        }
    }

    /** Testable HTTP Range downloader; the supplied URL override is used only by local tests. */
    internal fun downloadVerifiedPersianAsrAsset(
        asset: PersianAsrModel.Asset,
        destination: File,
        client: OkHttpClient = tinyAvaHttp,
        url: String = asset.downloadUrl,
        progress: (Long) -> Unit = {},
    ) {
        destination.parentFile?.mkdirs()
        val part = File(destination.parentFile, destination.name + ".part")
        var offset = part.length()
        if (offset > asset.sizeBytes) {
            part.delete()
            offset = 0L
        }
        if (offset == asset.sizeBytes) {
            if (verifyPersianAsrAsset(asset, part)) {
                destination.delete()
                if (!part.renameTo(destination)) throw IOException("Could not finalize Persian ASR asset ${asset.fileName}")
                progress(asset.sizeBytes)
                return
            }
            part.delete()
            offset = 0L
        }

        var digest = newPersianAsrDigest(asset)
        if (offset > 0L) {
            FileInputStream(part).buffered().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
        }

        val request = Request.Builder().url(url).apply {
            if (offset > 0L) header("Range", "bytes=$offset-")
        }.build()

        client.newCall(request).execute().use { response ->
            val append = offset > 0L && response.code == 206
            if (append) {
                val contentRange = response.header("Content-Range").orEmpty()
                if (!contentRange.startsWith("bytes $offset-")) {
                    throw IOException("Persian ASR server returned an invalid Content-Range")
                }
            } else if (response.code == 200) {
                // Server ignored Range (or this is the first request): restart cleanly.
                offset = 0L
                digest = newPersianAsrDigest(asset)
            } else {
                throw IOException("Persian ASR download failed: HTTP ${response.code}")
            }

            val body = response.body ?: throw IOException("Persian ASR download returned an empty body")
            val expectedResponseBytes = asset.sizeBytes - offset
            val contentLength = body.contentLength()
            if (contentLength >= 0L && contentLength != expectedResponseBytes) {
                throw IOException("Unexpected response length for ${asset.fileName}")
            }

            var downloaded = offset
            FileOutputStream(part, append).use { output ->
                val input = body.byteStream()
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    downloaded += count
                    if (downloaded > asset.sizeBytes) {
                        throw IOException("Persian ASR asset is larger than expected: ${asset.fileName}")
                    }
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                    progress(downloaded)
                }
                output.flush()
                output.fd.sync()
            }

            if (downloaded != asset.sizeBytes) {
                throw IOException("Incomplete Persian ASR asset ${asset.fileName}; partial data retained for resume")
            }
            val actualHash = GitBlobSha1.toHex(digest.digest())
            val expectedHash = asset.sha256 ?: asset.gitBlobSha1.orEmpty()
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                part.delete()
                throw IOException("Integrity check failed for Persian ASR asset ${asset.fileName}")
            }
            destination.delete()
            if (!part.renameTo(destination)) throw IOException("Could not finalize Persian ASR asset ${asset.fileName}")
        }
    }

    internal fun verifyPersianAsrAsset(asset: PersianAsrModel.Asset, file: File): Boolean {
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
        } else {
            GitBlobSha1.hash(file)
        }
        return actual.equals(asset.sha256 ?: asset.gitBlobSha1, ignoreCase = true)
    }

    private fun newPersianAsrDigest(asset: PersianAsrModel.Asset): MessageDigest =
        if (asset.sha256 != null) MessageDigest.getInstance("SHA-256")
        else GitBlobSha1.newDigest(asset.sizeBytes)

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
