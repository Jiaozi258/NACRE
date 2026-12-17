package com.asmrhelper.player

import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.channels.Channel
import kotlin.math.*

/** Reads the main AudioSink by absolute index. Never changes the outgoing buffer or records the mic. */
@Singleton
class AudioVisualizerController @Inject constructor() {
    private val fft = MutableStateFlow<FloatArray?>(null)
    val fftMagnitudes = fft.asStateFlow()
    private val wave = MutableStateFlow<ByteArray?>(null)
    val waveformBytes = wave.asStateFlow()
    private val worker = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val visual = MutableStateFlow<SpectralFrame?>(null)
    internal val framesForDisplay = visual.asStateFlow()
    @Volatile private var enabled = false
    @Volatile private var generation = 0
    private var epoch = -1
    private var frames = 0
    private val ring = FloatArray(1024)
    private var cursor = 0

    private class Block(val token: Int, val samples: FloatArray, val rate: Int)

    // Drop old visualization frames when busy without ever waiting on the audio thread.
    private val pending = Channel<Block>(Channel.CONFLATED)

    init {
        worker.launch {
            for (block in pending) {
                if (block.token != generation || !enabled) continue
                val bins = PcmSpectrum.analyze(block.samples)
                val frame = SpectralFrame(bins, block.rate)
                val trace = ByteArray(block.samples.size) {
                    (128 + block.samples[it] * 128).roundToInt().coerceIn(0,255).toByte()
                }
                synchronized(this@AudioVisualizerController) {
                    if (block.token == generation && enabled) {
                        visual.value = frame
                        fft.value = bins
                        wave.value = trace
                    }
                }
            }
        }
    }

    @Synchronized fun start() { enabled = true }
    @Synchronized fun release() { enabled = false; flush() }
    @Synchronized fun flush() {
        generation++
        visual.value = null
        fft.value = null
        wave.value = null
    }

    fun offer(buffer: ByteBuffer, channels: Int, rate: Int) {
        val token = generation
        if (!enabled || channels !in 1..32 || rate <= 0) return
        if (epoch != token) {
            epoch = token
            cursor = 0
            frames = 0
            ring.fill(0f)
        }
        val stride = channels * 2
        var index = buffer.position()
        while (index + stride <= buffer.limit()) {
            val left = buffer.getShort(index).toInt()
            val right = if (channels > 1) buffer.getShort(index + 2).toInt() else left
            ring[cursor] = (left + right) / 65536f
            cursor = (cursor + 1) and 1023
            index += stride
            if (++frames >= rate / 30) {
                frames = 0
                val samples = FloatArray(1024) { ring[(cursor + it) and 1023] }
                pending.trySend(Block(token, samples, rate))
            }
        }
    }
}

internal object PcmSpectrum {
    private const val n = 1024
    private val window = FloatArray(n) { (.5 - .5 * cos(2 * PI * it / n)).toFloat() }
    private val cosine = FloatArray(n / 2) { cos(2 * PI * it / n).toFloat() }
    private val sine = FloatArray(n / 2) { -sin(2 * PI * it / n).toFloat() }

    fun analyze(samples: FloatArray): FloatArray {
        require(samples.size == n)
        val re = FloatArray(n)
        val im = FloatArray(n)
        for (i in samples.indices) re[Integer.reverse(i) ushr 22] = samples[i] * window[i]
        var half = 1
        while (half < n) {
            val step = half * 2
            for (base in 0 until n step step) for (k in 0 until half) {
                val i = base + k
                val j = i + half
                val phase = k * n / step
                val x = cosine[phase] * re[j] - sine[phase] * im[j]
                val y = sine[phase] * re[j] + cosine[phase] * im[j]
                re[j] = re[i] - x
                im[j] = im[i] - y
                re[i] += x
                im[i] += y
            }
            half = step
        }
        return FloatArray(n / 2) { if (it == 0) 0f else hypot(re[it], im[it]) * (4f / n) }
    }
}
