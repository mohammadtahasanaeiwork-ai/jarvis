package com.jarvis.assistant

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.jarvis.assistant.voice.ModelDownloader
import com.jarvis.assistant.voice.PersianOfflineAsr
import com.jarvis.assistant.voice.persian.PersianAsrModel
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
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
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Duration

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

    /** Reads RIFF/WAVE PCM16 mono without java.desktop (unavailable on Android's test compile classpath). */
    private fun readPcm16Mono16k(file: File): FloatArray {
        val bytes = file.readBytes()
        assertTrue("sample WAV is too small", bytes.size >= 44)
        fun ascii(offset: Int, length: Int) = String(bytes, offset, length, Charsets.US_ASCII)
        fun u16(offset: Int): Int =
            (bytes[offset].toInt() and 0xff) or ((bytes[offset + 1].toInt() and 0xff) shl 8)
        fun u32(offset: Int): Long =
            (bytes[offset].toLong() and 0xff) or
                ((bytes[offset + 1].toLong() and 0xff) shl 8) or
                ((bytes[offset + 2].toLong() and 0xff) shl 16) or
                ((bytes[offset + 3].toLong() and 0xff) shl 24)

        assertEquals("RIFF header missing", "RIFF", ascii(0, 4))
        assertEquals("WAVE header missing", "WAVE", ascii(8, 4))

        var formatCode = -1
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0
        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkName = ascii(offset, 4)
            val chunkSize = u32(offset + 4)
            val chunkStart = offset + 8
            assertTrue("invalid WAV chunk size for $chunkName", chunkSize <= (bytes.size - chunkStart).toLong())
            when (chunkName) {
                "fmt " -> {
                    assertTrue("WAV fmt chunk is too short", chunkSize >= 16)
                    formatCode = u16(chunkStart)
                    channels = u16(chunkStart + 2)
                    sampleRate = u32(chunkStart + 4).toInt()
                    bitsPerSample = u16(chunkStart + 14)
                }
                "data" -> {
                    dataOffset = chunkStart
                    dataSize = chunkSize.toInt()
                }
            }
            offset = chunkStart + chunkSize.toInt() + (chunkSize.toInt() and 1)
        }

        // The pinned Hugging Face fixture is IEEE-float WAV (format code 3), while
        // ordinary Android recordings commonly use 16-bit integer PCM (format code 1).
        // Decode both explicitly; do not reinterpret float samples as integer PCM.
        assertTrue("WAV encoding must be PCM16 or IEEE float32 (format=$formatCode bits=$bitsPerSample)", 
            (formatCode == 1 && bitsPerSample == 16) || (formatCode == 3 && bitsPerSample == 32))
        assertEquals("WAV must be mono", 1, channels)
        assertTrue("WAV sample rate is invalid: $sampleRate", sampleRate > 0)
        assertTrue("WAV data chunk missing", dataOffset >= 0)
        val bytesPerSample = bitsPerSample / 8
        assertTrue("WAV data chunk is empty or truncated", dataSize >= bytesPerSample && dataSize % bytesPerSample == 0)

        val pcm = FloatArray(dataSize / bytesPerSample) { index ->
            val position = dataOffset + index * bytesPerSample
            when (formatCode) {
                1 -> {
                    val value = (bytes[position].toInt() and 0xff) or ((bytes[position + 1].toInt() and 0xff) shl 8)
                    value.toShort() / 32768f
                }
                3 -> {
                    val bits = (bytes[position].toInt() and 0xff) or
                        ((bytes[position + 1].toInt() and 0xff) shl 8) or
                        ((bytes[position + 2].toInt() and 0xff) shl 16) or
                        ((bytes[position + 3].toInt() and 0xff) shl 24)
                    Float.fromBits(bits).also { value ->
                        assertTrue("WAV contains a non-finite float sample at index $index", value.isFinite())
                    }
                }
                else -> error("Unsupported WAV encoding: $formatCode")
            }
        }
        println("PERSIAN_ASR_WAV_RATE=$sampleRate CHANNELS=$channels BITS=$bitsPerSample FORMAT=$formatCode")
        if (sampleRate == PersianAsrModel.SAMPLE_RATE) return pcm

        val ratio = sampleRate.toDouble() / PersianAsrModel.SAMPLE_RATE
        val outputSize = (pcm.size / ratio).toInt()
        return FloatArray(outputSize) { index ->
            val position = index * ratio
            val left = position.toInt().coerceIn(0, pcm.lastIndex)
            val right = (left + 1).coerceAtMost(pcm.lastIndex)
            val fraction = (position - left).toFloat()
            pcm[left] * (1f - fraction) + pcm[right] * fraction
        }
    }

    private fun transcribeRawWithSherpa(samples: FloatArray): String {
        val dir = File(native, "models/persian")
        val recognizer = OfflineRecognizer(
            config = OfflineRecognizerConfig(
                featConfig = FeatureConfig(
                    sampleRate = PersianAsrModel.SAMPLE_RATE,
                    featureDim = PersianAsrModel.FEATURE_DIM,
                ),
                modelConfig = OfflineModelConfig(
                    transducer = OfflineTransducerModelConfig(
                        encoder = File(dir, "encoder.int8.onnx").absolutePath,
                        decoder = File(dir, "decoder.int8.onnx").absolutePath,
                        joiner = File(dir, "joiner.int8.onnx").absolutePath,
                    ),
                    tokens = File(dir, "tokens.txt").absolutePath,
                    numThreads = PersianAsrModel.NUM_THREADS,
                    modelType = "transducer",
                ),
                decodingMethod = PersianAsrModel.DECODING_METHOD,
                maxActivePaths = PersianAsrModel.MAX_ACTIVE_PATHS,
            ),
        )
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(samples, PersianAsrModel.SAMPLE_RATE)
            recognizer.decode(stream)
            return recognizer.getResult(stream).text
        } finally {
            stream.release()
            recognizer.release()
        }
    }

    @Test
    fun realZipformerLoadsAndTranscribesPinnedPersianSpeech() {
        var lastProgress = -1
        ModelDownloader.downloadPersianAsr(
            context,
            progress = { progress ->
                if (progress != lastProgress) {
                    println("PERSIAN_ASR_DOWNLOAD=$progress")
                    lastProgress = progress
                }
            },
            // Robolectric's StatFs reports zero free bytes; the test filesystem is provisioned by CI.
            availableBytesProvider = { 512L * 1024L * 1024L },
        )
        assertTrue("downloaded Persian ASR assets failed SHA-256 verification", PersianAsrModel.verifyInstalled(context))

        val referenceModelDir = File(native, "models/persian").apply { mkdirs() }
        PersianAsrModel.assets.forEach { asset ->
            PersianAsrModel.file(context, asset).copyTo(File(referenceModelDir, asset.fileName), overwrite = true)
        }

        val samples = readPcm16Mono16k(sample)
        val sampleBytes = ByteBuffer.allocate(samples.size * java.lang.Float.BYTES).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { sampleBytes.putFloat(it) }
        File(referenceModelDir, "kotlin-decoded-samples.f32le").writeBytes(sampleBytes.array())

        // Capture the unprocessed Kotlin/JNI transcript separately from the app wrapper's
        // Persian typography post-processing so it can be compared with the Python reference.
        val rawTranscript = transcribeRawWithSherpa(samples)
        File(referenceModelDir, "kotlin-raw-result.txt").writeText(rawTranscript)
        println("PERSIAN_ASR_KOTLIN_RAW_RESULT=$rawTranscript")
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
