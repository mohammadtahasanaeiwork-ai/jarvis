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
import java.util.concurrent.RejectedExecutionException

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
    @Volatile private var unloading = false
    @Volatile private var loadGeneration = 0
    @Volatile private var released = false

    val canTranscribe: Boolean get() = recognizer != null && !released && !unloading

    fun load(onReady: (error: String?) -> Unit = {}) {
        synchronized(loadLock) {
            if (released) {
                main.post { onReady("Persian speech recognition has been shut down.") }
                return
            }
            if (recognizer != null && !unloading) {
                main.post { onReady(null) }
                return
            }
            loadCallbacks += onReady
            if (loading) return
            loading = true
            unloading = false
            val generation = ++loadGeneration

            try {
                // Enqueue while holding loadLock so release()/unload() cannot shut down the
                // executor between the state check and submission.
                worker.execute {
                    val result = runCatching {
                        if (!PersianAsrModel.verifyInstalled(app)) {
                            throw IOException("The Persian speech model is missing or failed SHA-256/Git integrity verification.")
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

                    val loaded = result.getOrNull()
                    val error = result.exceptionOrNull()?.let { e ->
                        Log.e(TAG, "Persian offline recognizer failed to load", e)
                        "Persian offline speech recognition couldn't start: ${e.message ?: e.javaClass.simpleName}"
                    }
                    val callbacks: List<(String?) -> Unit>
                    val accepted: Boolean
                    synchronized(loadLock) {
                        accepted = !released && generation == loadGeneration
                        if (accepted) recognizer = loaded
                        if (generation == loadGeneration) loading = false
                        callbacks = if (accepted) loadCallbacks.toList() else emptyList()
                        if (accepted) loadCallbacks.clear()
                    }
                    if (!accepted) runCatching { loaded?.release() }
                    main.post { callbacks.forEach { it(error) } }
                }
            } catch (_: RejectedExecutionException) {
                loading = false
                val callbacks = loadCallbacks.toList()
                loadCallbacks.clear()
                main.post {
                    callbacks.forEach { it("Persian speech recognition has already shut down.") }
                }
            }
        }
    }

    /** Decodes a completed utterance; native inference never runs on the microphone or UI thread. */
    fun transcribe(samples: FloatArray, onResult: (String?) -> Unit) {
        synchronized(loadLock) {
            if (released || samples.isEmpty()) {
                main.post { onResult(null) }
                return
            }
            try {
                // Resolve the native handle on the serialized worker, never on the microphone
                // thread. The lock also makes enqueueing atomic with release()/unload().
                worker.execute {
                    val asr = synchronized(loadLock) {
                        recognizer.takeIf { !released && !unloading }
                    }
                    val text = asr?.let { model ->
                        runCatching {
                            val stream = model.createStream()
                            try {
                                stream.acceptWaveform(samples, PersianAsrModel.SAMPLE_RATE)
                                model.decode(stream)
                                PersianAsrPostProcessor.process(model.getResult(stream).text)
                            } finally {
                                stream.release()
                            }
                        }.onFailure { Log.e(TAG, "Persian offline transcription failed", it) }
                            .getOrNull()
                            ?.takeIf { it.isNotBlank() }
                    }
                    main.post { onResult(text) }
                }
            } catch (_: RejectedExecutionException) {
                main.post { onResult(null) }
            }
        }
    }

    /** Release the native model under memory pressure; it is loaded again on the next Persian turn. */
    fun unload() {
        val callbacks: List<(String?) -> Unit>
        synchronized(loadLock) {
            if (released || unloading) return
            unloading = true
            loadGeneration++
            loading = false
            val previous = recognizer
            recognizer = null
            callbacks = loadCallbacks.toList()
            loadCallbacks.clear()
            // Queue release before a concurrent load can be submitted.
            worker.execute { runCatching { previous?.release() } }
        }
        if (callbacks.isNotEmpty()) {
            main.post { callbacks.forEach { it("Persian speech recognition was unloaded.") } }
        }
    }

    fun release() {
        val callbacks: List<(String?) -> Unit>
        synchronized(loadLock) {
            if (released) return
            released = true
            unloading = true
            loadGeneration++
            loading = false
            val previous = recognizer
            recognizer = null
            callbacks = loadCallbacks.toList()
            loadCallbacks.clear()
            // Queue the final native release before shutting down the executor.
            worker.execute { runCatching { previous?.release() } }
            worker.shutdown()
        }
        if (callbacks.isNotEmpty()) {
            main.post {
                callbacks.forEach { it("Persian speech recognition has been shut down.") }
            }
        }
    }

    companion object {
        private const val TAG = "PersianOfflineAsr"
    }
}
