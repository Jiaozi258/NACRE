package com.asmrhelper.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class ToneAudioProcessor @Inject constructor(private val meter: AudioVisualizerController) : BaseAudioProcessor() {
    private val config = MutableStateFlow(ToneConfig())
    private val receiving = MutableStateFlow(false)
    val ready = receiving.asStateFlow()
    private var engine: ToneEngine? = null

    fun setGains(values: List<Float>, preampDb: Float = 0f) {
        require(preampDb.isFinite() && preampDb <= 0f)
        require(values.size == eqCentersHz.size && values.all { it.isFinite() && it in -10f..10f })
        val snapshot = values.toList()
        config.update { it.copy(gains = snapshot, preampDb = preampDb) }
    }

    fun setReverb(room: V3ReverbPreset) = config.update { it.copy(room = room) }
    fun setScene(scene: SceneEffect) = config.update { it.copy(scene = scene) }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT &&
            inputAudioFormat.channelCount in 1..8 && inputAudioFormat.sampleRate in 8000..384000
        if (!supported) receiving.value = false
        return if (supported) inputAudioFormat else AudioFormat.NOT_SET
    }

    override fun onFlush() {
        engine = null
        meter.flush()
        receiving.value = false
    }

    override fun onReset() = onFlush()

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val settings = config.value
        val active = engine ?: ToneEngine(inputAudioFormat.sampleRate, inputAudioFormat.channelCount, settings)
            .also { engine = it }
        val out = replaceOutputBuffer(inputBuffer.remaining())
        active.process(inputBuffer, out, settings)
        out.flip()
        meter.offer(out, inputAudioFormat.channelCount, inputAudioFormat.sampleRate)
        if (!receiving.value) receiving.value = true
    }
}
