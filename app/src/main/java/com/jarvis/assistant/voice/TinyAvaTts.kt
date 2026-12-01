package com.jarvis.assistant.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.jarvis.assistant.voice.persian.LanguageSpanSplitter
import com.jarvis.assistant.voice.persian.PersianKeyboardPhonemes
import com.jarvis.assistant.voice.persian.PersianPhonemeMapper
import com.jarvis.assistant.voice.persian.PersianTextNormalizer
import com.jarvis.assistant.voice.persian.SonicTimeStretch
import com.jarvis.assistant.voice.persian.TinyAvaModel
import java.io.File
import java.io.IOException
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

/**
 * Local Persian neural TTS using Tiny-Ava v2 and its ByT5 Persian G2P frontend.
 * Output is 24 kHz mono float audio, written through Jarvis's shared AudioOut pipeline.
 */
object TinyAvaTts {
    private data class Sessions(
        val environment: OrtEnvironment,
        val encoder: OrtSession,
        val decoder: OrtSession,
        val tts: OrtSession,
    )

    private class Speech {
        val audio = LinkedBlockingQueue<FloatArray>()
        @Volatile var cancelled = false
    }

    private val end = FloatArray(0)
    private val modelLock = Any()
    private val unloadLock = Any()
    private val currentSpeech = AtomicReference<Speech?>()
    private val worker = Executors.newSingleThreadExecutor { task -> Thread(task, "tiny-ava-worker") }
    private val player = Executors.newSingleThreadExecutor { task -> Thread(task, "tiny-ava-player") }
    private val scheduler = Executors.newSingleThreadScheduledExecutor { task -> Thread(task, "tiny-ava-unloader") }
    private val main = Handler(Looper.getMainLooper())

    @Volatile private var sessions: Sessions? = null
    private var unloadFuture: ScheduledFuture<*>? = null

    @Volatile var lastError: String? = null
        private set
    @Volatile var failed: Boolean = false
        private set
    @Volatile var realTimeFactor: Float? = null
        private set

    fun isInstalled(context: Context): Boolean = TinyAvaModel.isInstalled(context)

    fun warmUp(context: Context) {
        cancelScheduledUnload()
        worker.execute {
            try {
                ensureLoaded(context.applicationContext)
                lastError = null
                failed = false
                scheduleUnload()
            } catch (error: Throwable) {
                lastError = "Tiny-Ava could not load: ${error.message ?: error.javaClass.simpleName}"
                failed = true
            }
        }
    }

    /** Speaks a Persian-only span. Mixed-language routing is handled by Speaker. */
    fun speak(context: Context, text: String, voiceId: Int, speed: Float, onDone: () -> Unit) {
        val app = context.applicationContext
        val ticket = AudioOut.interrupt()
        val speech = Speech()
        currentSpeech.getAndSet(speech)?.let(::cancelSpeech)
        cancelScheduledUnload()
        lastError = null
        failed = false

        worker.execute {
            val startedAt = SystemClock.elapsedRealtime()
            var sampleCount = 0L
            try {
                if (!TinyAvaModel.isInstalled(app)) throw IOException("Persian voice model is not installed")
                val model = ensureLoaded(app)
                val safeVoice = if (voiceId == TinyAvaModel.VOICE_PARISA) TinyAvaModel.VOICE_PARISA else TinyAvaModel.VOICE_MANA
                for (sentence in PersianTextNormalizer.splitSentences(text)) {
                    if (speech.cancelled || !AudioOut.isCurrent(ticket)) break
                    val samples = synthesizeSentence(model, sentence, safeVoice, speed)
                    if (samples.isNotEmpty()) {
                        sampleCount += samples.size
                        speech.audio.offer(samples)
                    }
                }
                val elapsed = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)
                if (sampleCount > 0L) {
                    val audioMs = sampleCount * 1000f / TinyAvaModel.SAMPLE_RATE
                    realTimeFactor = elapsed.toFloat() / audioMs
                }
            } catch (error: Throwable) {
                lastError = "Tiny-Ava TTS failed: ${error.message ?: error.javaClass.simpleName}"
                failed = true
            } finally {
                if (speech.cancelled || !AudioOut.isCurrent(ticket)) speech.audio.clear()
                speech.audio.offer(end)
            }
        }

        player.execute {
            try {
                var playback: AudioOut.Playback? = null
                while (true) {
                    val chunk = speech.audio.poll(100, TimeUnit.MILLISECONDS)
                    if (chunk == null) {
                        if (!AudioOut.isCurrent(ticket)) break
                        continue
                    }
                    if (chunk === end) {
                        playback?.finish()
                        break
                    }
                    if (!AudioOut.isCurrent(ticket)) break
                    if (playback == null) playback = AudioOut.Playback(ticket)
                    if (!playback.write(chunk)) break
                }
            } catch (error: Throwable) {
                lastError = "Tiny-Ava playback failed: ${error.message ?: error.javaClass.simpleName}"
                failed = true
            } finally {
                currentSpeech.compareAndSet(speech, null)
                if (AudioOut.isCurrent(ticket)) main.post(onDone)
                scheduleUnload()
            }
        }
    }

    fun stop() {
        currentSpeech.getAndSet(null)?.let(::cancelSpeech)
        AudioOut.stop()
    }

    fun unload() {
        stop()
        cancelScheduledUnload()
        worker.execute { unloadNow() }
    }

    private fun cancelSpeech(speech: Speech) {
        speech.cancelled = true
        speech.audio.clear()
        speech.audio.offer(end)
    }

    private fun scheduleUnload() {
        synchronized(unloadLock) {
            unloadFuture?.cancel(false)
            unloadFuture = scheduler.schedule({
                worker.execute { unloadNow() }
            }, 10, TimeUnit.MINUTES)
        }
    }

    private fun cancelScheduledUnload() {
        synchronized(unloadLock) {
            unloadFuture?.cancel(false)
            unloadFuture = null
        }
    }

    private fun unloadNow() {
        synchronized(modelLock) {
            val loaded = sessions ?: return
            sessions = null
            runCatching { loaded.tts.close() }
            runCatching { loaded.decoder.close() }
            runCatching { loaded.encoder.close() }
        }
        realTimeFactor = null
    }

    private fun ensureLoaded(context: Context): Sessions {
        synchronized(modelLock) {
            sessions?.let { return it }
            if (!TinyAvaModel.verifyInstalled(context)) {
                throw IOException("Persian voice model is missing or failed Git blob integrity verification")
            }

            val environment = OrtEnvironment.getEnvironment()
            val options = OrtSession.SessionOptions()
            var encoder: OrtSession? = null
            var decoder: OrtSession? = null
            var tts: OrtSession? = null
            try {
                options.setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
                options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                val directory = TinyAvaModel.directory(context)
                encoder = environment.createSession(File(directory, "g2p_encoder.onnx").absolutePath, options)
                decoder = environment.createSession(File(directory, "g2p_decoder.onnx").absolutePath, options)
                tts = environment.createSession(File(directory, "tiny-ava-v2.onnx").absolutePath, options)
                return Sessions(environment, encoder, decoder, tts).also { sessions = it }
            } catch (error: Throwable) {
                runCatching { tts?.close() }
                runCatching { decoder?.close() }
                runCatching { encoder?.close() }
                throw error
            } finally {
                runCatching { options.close() }
            }
        }
    }

    private fun synthesizeSentence(model: Sessions, rawText: String, voiceId: Int, speed: Float): FloatArray {
        val cleaned = LanguageSpanSplitter.stripEmojisAndNoise(rawText)
        if (cleaned.isBlank()) return FloatArray(0)

        val assembled = mutableListOf<Pair<Boolean, Any>>()
        val keyboardRepr = PersianKeyboardPhonemes.lookupSingleCharRepr1(cleaned)
        if (keyboardRepr != null) {
            assembled.add(false to PersianPhonemeMapper.repr1ToWords(keyboardRepr))
        } else {
            val normalized = PersianTextNormalizer.normalize(cleaned)
            val chunks = PersianPhonemeMapper.splitPunctChunks(PersianTextNormalizer.ensureTerminalMark(normalized))
            for ((isPunctuation, value) in chunks) {
                if (isPunctuation) assembled.add(true to value)
                else assembled.add(false to PersianPhonemeMapper.repr1ToWords(runG2pClause(model, value)))
            }
        }

        val tokenized = PersianPhonemeMapper.buildTokenSequence(assembled) ?: return FloatArray(0)
        if (tokenized.tokenIds.size > TinyAvaModel.MAX_TTS_TOKENS) {
            throw IOException("Persian sentence exceeds Tiny-Ava's ${TinyAvaModel.MAX_TTS_TOKENS}-token limit")
        }

        val targetSpeed = speed.coerceIn(0.65f, 1.5f)
        val neuralSpeed = targetSpeed.coerceIn(0.75f, 1.30f)
        val audio = runTtsOnnx(model, tokenized.tokenIds, tokenized.stressIds, voiceId, neuralSpeed)
        val peak = audio.maxOfOrNull { abs(it) } ?: 0f
        if (peak > 0.98f) {
            val gain = 0.98f / peak
            for (i in audio.indices) audio[i] *= gain
        }
        return SonicTimeStretch.changeSpeed(audio, TinyAvaModel.SAMPLE_RATE, targetSpeed / neuralSpeed)
    }

    private fun runG2pClause(model: Sessions, text: String): String {
        val inputIds = PersianPhonemeMapper.byt5Encode(text)
        val attentionMask = LongArray(inputIds.size) { 1L }
        val encoderInput = OnnxTensor.createTensor(
            model.environment,
            LongBuffer.wrap(inputIds),
            longArrayOf(1L, inputIds.size.toLong()),
        )
        val attentionTensor = OnnxTensor.createTensor(
            model.environment,
            LongBuffer.wrap(attentionMask),
            longArrayOf(1L, attentionMask.size.toLong()),
        )
        return try {
            model.encoder.run(mapOf("input_ids" to encoderInput, "attention_mask" to attentionTensor)).use { encoded ->
                val hidden = encoded.get("encoder_hidden_states").get() as OnnxTensor
                val decoderIds = mutableListOf(0L)
                for (step in 0 until TinyAvaModel.MAX_G2P_STEPS) {
                    if (decoderIds.lastOrNull() == 1L) break
                    val decoderInput = OnnxTensor.createTensor(
                        model.environment,
                        LongBuffer.wrap(decoderIds.toLongArray()),
                        longArrayOf(1L, decoderIds.size.toLong()),
                    )
                    val nextId = try {
                        model.decoder.run(
                            mapOf(
                                "decoder_input_ids" to decoderInput,
                                "encoder_hidden_states" to hidden,
                                "encoder_attention_mask" to attentionTensor,
                            )
                        ).use { decoded ->
                            val logits = decoded.get("logits").get() as OnnxTensor
                            val shape = (logits.info as TensorInfo).shape
                            val vocabulary = shape[2].toInt()
                            val offset = (decoderIds.size - 1) * vocabulary
                            val values = logits.floatBuffer
                            var bestId = 0
                            var bestScore = Float.NEGATIVE_INFINITY
                            for (i in 0 until vocabulary) {
                                val score = values.get(offset + i)
                                if (score > bestScore) {
                                    bestScore = score
                                    bestId = i
                                }
                            }
                            bestId
                        }
                    } finally {
                        decoderInput.close()
                    }
                    if (nextId == 1) break
                    decoderIds.add(nextId.toLong())
                }
                PersianPhonemeMapper.byt5Decode(decoderIds.drop(1).map { it.toInt() })
            }
        } finally {
            encoderInput.close()
            attentionTensor.close()
        }
    }

    private fun runTtsOnnx(
        model: Sessions,
        tokenIds: LongArray,
        stressIds: LongArray,
        voiceId: Int,
        speed: Float,
    ): FloatArray {
        val shape = longArrayOf(1L, tokenIds.size.toLong())
        val tokens = OnnxTensor.createTensor(model.environment, LongBuffer.wrap(tokenIds), shape)
        val stress = OnnxTensor.createTensor(model.environment, LongBuffer.wrap(stressIds), shape)
        val voice = OnnxTensor.createTensor(model.environment, LongBuffer.wrap(longArrayOf(voiceId.toLong())), longArrayOf(1L))
        val speedTensor = OnnxTensor.createTensor(model.environment, FloatBuffer.wrap(floatArrayOf(speed)), longArrayOf(1L))
        val pitchShift = OnnxTensor.createTensor(model.environment, FloatBuffer.wrap(floatArrayOf(0f)), longArrayOf(1L))
        val pitchRange = OnnxTensor.createTensor(model.environment, FloatBuffer.wrap(floatArrayOf(1f)), longArrayOf(1L))
        return try {
            model.tts.run(
                mapOf(
                    "tokens" to tokens,
                    "stress" to stress,
                    "voice" to voice,
                    "speed" to speedTensor,
                    "pitch_shift" to pitchShift,
                    "pitch_range" to pitchRange,
                )
            ).use { result ->
                val audio = result.get("audio").get() as OnnxTensor
                val buffer = audio.floatBuffer
                FloatArray(buffer.remaining()).also(buffer::get)
            }
        } finally {
            tokens.close()
            stress.close()
            voice.close()
            speedTensor.close()
            pitchShift.close()
            pitchRange.close()
        }
    }
}
