package com.jarvis.assistant.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.jarvis.assistant.voice.persian.PersianAsrModel
import com.jarvis.assistant.voice.persian.PersianAsrPostProcessor
import java.io.File
import java.io.IOException
import java.util.ArrayDeque
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Utterance-level Persian Zipformer recognizer. Audio capture and native decoding both run off
 * the main thread. The microphone is opened only for the current command; Jarvis's wake-word
 * listener is stopped by the caller before listen() starts.
 */
class PersianOfflineAsr(private val context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { task ->
        Thread(task, "jarvis-persian-asr").apply { isDaemon = true }
    }
    private val loadLock = Any()
    private val loadCallbacks = mutableListOf<(String?) -> Unit>()
    private val listening = AtomicBoolean(false)

    @Volatile private var recognizer: OfflineRecognizer? = null
    @Volatile private var activeRecord: AudioRecord? = null
    @Volatile private var loading = false
    @Volatile private var released = false

    val canTranscribe: Boolean get() = recognizer != null && !released

    fun load(onReady: (error: String?) -> Unit = {}) {
        synchronized(loadLock) {
            if (released) {
                main.post { onReady("Persian speech recognition has been shut down.") }
                return
            }
            if (recognizer != null) {
                main.post { onReady(null) }
                return
            }
            loadCallbacks += onReady
            if (loading) return
            loading = true
        }

        worker.execute {
            val result = runCatching {
                if (!PersianAsrModel.isInstalled(app)) {
                    throw IOException("The verified Persian speech model is not installed.")
                }
                val dir = PersianAsrModel.directory(app)
                OfflineRecognizer(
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
            }

            val callbacks: List<(String?) -> Unit>
            val error = result.exceptionOrNull()?.let { e ->
                Log.e(TAG, "Persian offline recognizer failed to load", e)
                "Persian offline speech recognition couldn't start: ${e.message ?: e.javaClass.simpleName}"
            }
            val loaded = result.getOrNull()
            synchronized(loadLock) {
                if (!released) recognizer = loaded
                loading = false
                callbacks = loadCallbacks.toList()
                loadCallbacks.clear()
            }
            if (released) runCatching { loaded?.release() }
            main.post { callbacks.forEach { it(if (released) "Persian speech recognition has been shut down." else error) } }
        }
    }

    /** Decodes an utterance already captured by VoiceInput's always-open 16 kHz microphone path. */
    fun transcribe(samples: FloatArray, onResult: (String?) -> Unit) {
        val asr = recognizer
        if (released || asr == null || samples.isEmpty()) {
            main.post { onResult(null) }
            return
        }
        worker.execute {
            val text = runCatching {
                val stream = asr.createStream()
                try {
                    stream.acceptWaveform(samples, PersianAsrModel.SAMPLE_RATE)
                    asr.decode(stream)
                    PersianAsrPostProcessor.process(asr.getResult(stream).text)
                } finally {
                    stream.release()
                }
            }.onFailure { Log.e(TAG, "Persian offline transcription failed", it) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
            main.post { onResult(text) }
        }
    }

    /**
     * Records one utterance at 16 kHz mono. A short pre-roll protects the first syllable; decoding
     * begins after 1.6 seconds of trailing silence or a 30-second hard limit.
     */
    fun listen(onResult: (String?) -> Unit) {
        val asr = recognizer
        if (released || asr == null || !listening.compareAndSet(false, true)) {
            main.post { onResult(null) }
            return
        }
        worker.execute {
            val result = runCatching { captureAndDecode(asr) }
                .onFailure { Log.e(TAG, "Persian offline transcription failed", it) }
                .getOrNull()
            listening.set(false)
            activeRecord = null
            main.post { onResult(result) }
        }
    }

    fun cancel() {
        listening.set(false)
        activeRecord?.let { record -> runCatching { record.stop() } }
    }

    fun unload() {
        if (released) return
        cancel()
        worker.execute {
            recognizer?.release()
            recognizer = null
        }
    }

    fun release() {
        if (released) return
        released = true
        cancel()
        worker.execute {
            recognizer?.release()
            recognizer = null
        }
        worker.shutdown()
    }

    private fun captureAndDecode(asr: OfflineRecognizer): String? {
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Microphone permission is missing.")
        }

        val sampleRate = PersianAsrModel.SAMPLE_RATE
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) throw IOException("Android could not initialize the microphone buffer.")

        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer, sampleRate / 5 * 2),
        )
        activeRecord = record
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) throw IOException("Android could not open the microphone.")
            record.startRecording()

            val pcm = ShortArray(sampleRate / 10) // 100 ms
            val preRoll = ArrayDeque<FloatArray>()
            val utterance = ArrayList<FloatArray>()
            var speechStarted = false
            var trailingSilence = 0
            val startedAt = SystemClock.elapsedRealtime()

            while (listening.get() && SystemClock.elapsedRealtime() - startedAt < MAX_UTTERANCE_MS) {
                val count = record.read(pcm, 0, pcm.size)
                if (count < 0) throw IOException("Microphone read failed: $count")
                if (count == 0) continue

                val samples = FloatArray(count) { pcm[it] / 32768f }
                var energy = 0.0
                for (sample in samples) energy += sample * sample
                val rms = sqrt(energy / samples.size).toFloat()

                if (!speechStarted) {
                    preRoll.addLast(samples)
                    while (preRoll.size > PRE_ROLL_CHUNKS) preRoll.removeFirst()
                    if (rms >= SPEECH_RMS_THRESHOLD) {
                        speechStarted = true
                        utterance.addAll(preRoll)
                        preRoll.clear()
                    }
                } else {
                    utterance += samples
                    if (rms < SILENCE_RMS_THRESHOLD) trailingSilence += count else trailingSilence = 0
                    if (trailingSilence >= sampleRate * TRAILING_SILENCE_SECONDS) break
                }
            }

            if (!speechStarted || utterance.isEmpty()) return null
            val totalSamples = utterance.sumOf { it.size }
            val audio = FloatArray(totalSamples)
            var offset = 0
            for (chunk in utterance) {
                chunk.copyInto(audio, offset)
                offset += chunk.size
            }

            val stream = asr.createStream()
            return try {
                stream.acceptWaveform(audio, sampleRate)
                asr.decode(stream)
                PersianAsrPostProcessor.process(asr.getResult(stream).text).takeIf { it.isNotBlank() }
            } finally {
                stream.release()
            }
        } finally {
            runCatching { if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop() }
            record.release()
            if (activeRecord === record) activeRecord = null
        }
    }

    companion object {
        private const val TAG = "PersianOfflineAsr"
        private const val MAX_UTTERANCE_MS = 30_000L
        private const val TRAILING_SILENCE_SECONDS = 1.6
        private const val PRE_ROLL_CHUNKS = 3
        private const val SPEECH_RMS_THRESHOLD = 0.010f
        private const val SILENCE_RMS_THRESHOLD = 0.0065f
    }
}
