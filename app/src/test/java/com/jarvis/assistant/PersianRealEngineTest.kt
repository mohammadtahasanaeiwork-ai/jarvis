package com.jarvis.assistant

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.jarvis.assistant.voice.ModelDownloader
import com.jarvis.assistant.voice.PersianOfflineAsr
import com.jarvis.assistant.voice.persian.PersianAsrModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem

/**
 * Opt-in integration test using the real Sherpa-ONNX Linux JNI library and pinned Persian model.
 * Run with: ./gradlew testDebugUnitTest -PrealPersian
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PersianRealEngineTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val native = File(System.getProperty("jarvis.nativeDir") ?: "test-native")
    private val nativeLibDir = File(
        System.getProperty("jarvis.nativeLibDir")
            ?: File(native, "sherpa-onnx-v2.0.1-linux-x64-jni/sherpa-onnx/native/linux-x64").absolutePath,
    )
    private val sample = File(native, "models/persian/sample.wav")

    @Before
    fun loadNativeRuntime() {
        assertTrue("missing libonnxruntime.so in $nativeLibDir", File(nativeLibDir, "libonnxruntime.so").isFile)
        assertTrue("missing libsherpa-onnx-jni.so in $nativeLibDir", File(nativeLibDir, "libsherpa-onnx-jni.so").isFile)
        assertTrue("missing pinned Persian sample WAV: $sample", sample.isFile)
        System.load(File(nativeLibDir, "libonnxruntime.so").absolutePath)
        System.load(File(nativeLibDir, "libsherpa-onnx-jni.so").absolutePath)
    }

    private fun waitFor(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
            if (condition()) return true
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        return condition()
    }

    /** Reads PCM16 mono WAV and linearly resamples it to the model's required 16 kHz. */
    private fun readPcm16Mono16k(file: File): FloatArray {
        AudioSystem.getAudioInputStream(file).use { input ->
            val format = input.format
            assertEquals("sample must be signed PCM", AudioFormat.Encoding.PCM_SIGNED, format.encoding)
            assertEquals("sample must be mono", 1, format.channels)
            assertEquals("sample must be 16-bit PCM", 16, format.sampleSizeInBits)
            val bytes = input.readAllBytes()
            assertTrue("sample WAV is empty or truncated", bytes.size >= 2 && bytes.size % 2 == 0)
            val pcm = FloatArray(bytes.size / 2) { index ->
                val first = bytes[index * 2].toInt() and 0xff
                val second = bytes[index * 2 + 1].toInt() and 0xff
                val value = if (format.isBigEndian) (first shl 8) or second else first or (second shl 8)
                value.toShort() / 32768f
            }
            val sourceRate = format.sampleRate.toInt()
            assertTrue("invalid WAV sample rate: $sourceRate", sourceRate > 0)
            if (sourceRate == PersianAsrModel.SAMPLE_RATE) return pcm

            val ratio = sourceRate.toDouble() / PersianAsrModel.SAMPLE_RATE
            val outputSize = (pcm.size / ratio).toInt()
            return FloatArray(outputSize) { index ->
                val position = index * ratio
                val left = position.toInt().coerceIn(0, pcm.lastIndex)
                val right = (left + 1).coerceAtMost(pcm.lastIndex)
                val fraction = (position - left).toFloat()
                pcm[left] * (1f - fraction) + pcm[right] * fraction
            }
        }
    }

    @Test
    fun realZipformerLoadsAndTranscribesPinnedPersianSpeech() {
        var lastProgress = -1
        ModelDownloader.downloadPersianAsr(context) { progress ->
            if (progress != lastProgress) {
                println("PERSIAN_ASR_DOWNLOAD=$progress")
                lastProgress = progress
            }
        }
        assertTrue("downloaded Persian ASR assets failed SHA-256 verification", PersianAsrModel.verifyInstalled(context))

        val samples = readPcm16Mono16k(sample)
        assertTrue("sample WAV appears silent", samples.maxOf { kotlin.math.abs(it) } > 0.01f)

        val recognizer = PersianOfflineAsr(context)
        try {
            var loadFinished = false
            var loadError: String? = null
            recognizer.load {
                loadError = it
                loadFinished = true
            }
            assertTrue("Persian Zipformer did not finish loading", waitFor(120_000) { loadFinished })
            assertNull("Persian Zipformer failed to load", loadError)
            assertTrue("native recognizer is not ready", recognizer.canTranscribe)

            var transcriptionFinished = false
            var transcription: String? = null
            val startedAt = System.currentTimeMillis()
            recognizer.transcribe(samples) {
                transcription = it
                transcriptionFinished = true
            }
            assertTrue("Persian Zipformer did not finish transcription", waitFor(120_000) { transcriptionFinished })

            val elapsedMs = System.currentTimeMillis() - startedAt
            val result = transcription.orEmpty()
            println("PERSIAN_ASR_RESULT=$result")
            println("PERSIAN_ASR_SAMPLE_COUNT=${samples.size} ELAPSED_MS=$elapsedMs")
            assertFalse("transcription must not be blank", result.isBlank())
            for (expected in listOf("شکلات", "بلژیکی", "آبمیوه", "گران")) {
                assertTrue("expected '$expected' in transcription: $result", expected in result)
            }
        } finally {
            recognizer.release()
        }
    }
}
