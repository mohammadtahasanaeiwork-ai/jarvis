package com.jarvis.assistant.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.jarvis.assistant.voice.persian.PersianAsrModel
import com.jarvis.assistant.voice.persian.PersianAsrPostProcessor
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/**
 * Utterance-level Persian Zipformer recognizer. VoiceInput owns the single continuous microphone
 * stream; this class only loads the model and decodes completed 16 kHz mono utterances.
 */
class PersianOfflineAsr(private val context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { task ->
        Thread(task, "jarvis-persian-asr").apply { isDaemon = true }
    }
    private val loadLock = Any()
    private val loadCallbacks = mutableListOf<(String?) -> Unit>()

    @Volatile private var recognizer: OfflineRecognizer? = null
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
            val loaded = result.getOrNull()
            val error = result.exceptionOrNull()?.let { e ->
                Log.e(TAG, "Persian offline recognizer failed to load", e)
                "Persian offline speech recognition couldn't start: ${e.message ?: e.javaClass.simpleName}"
            }
            synchronized(loadLock) {
                if (!released) recognizer = loaded
                loading = false
                callbacks = loadCallbacks.toList()
                loadCallbacks.clear()
            }
            if (released) runCatching { loaded?.release() }
            main.post {
                callbacks.forEach {
                    it(if (released) "Persian speech recognition has been shut down." else error)
                }
            }
        }
    }

    /** Decodes a completed utterance; native inference never runs on the microphone or UI thread. */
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

    /** Release the native model under memory pressure; it is loaded again on the next Persian turn. */
    fun unload() {
        if (released) return
        worker.execute {
            recognizer?.release()
            recognizer = null
        }
    }

    fun release() {
        if (released) return
        released = true
        worker.execute {
            recognizer?.release()
            recognizer = null
        }
        worker.shutdown()
    }

    companion object {
        private const val TAG = "PersianOfflineAsr"
    }
}
