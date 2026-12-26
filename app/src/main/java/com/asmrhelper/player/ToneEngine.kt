package com.asmrhelper.player

import java.nio.ByteBuffer
import kotlin.math.*

internal val eqCentersHz = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

internal data class ToneConfig(
    val gains: List<Float> = List(eqCentersHz.size) { 0f },
    val room: V3ReverbPreset = V3ReverbPreset.NONE,
    val scene: SceneEffect = SceneEffect.NONE,
    val preampDb: Float = 0f
) {
    val effectiveRoom: V3ReverbPreset get() = if (room != V3ReverbPreset.NONE) room else scene.room()
}

internal fun SceneEffect.room() = when (this) {
    SceneEffect.BLANKET, SceneEffect.BATHROOM -> V3ReverbPreset.STUDIO
    SceneEffect.CONCERT -> V3ReverbPreset.CATHEDRAL
    SceneEffect.THEATER -> V3ReverbPreset.HALL
    else -> V3ReverbPreset.NONE
}

/** Interleaved signed PCM16. All filter/delay state belongs to the playback thread. */
internal class ToneEngine(private val rate: Int, private val channels: Int, initial: ToneConfig) {
    private val ramp = (rate / 50).coerceAtLeast(1)
    private var config = initial
    private var eq = Equalization(rate, channels, initial.gains, initial.preampDb)
    private var room = roomFor(initial.effectiveRoom)
    private var oldEq: Equalization? = null
    private var oldRoom: Ambience? = null
    private var eqLeft = 0
    private var roomLeft = 0

    private fun roomFor(preset: V3ReverbPreset) =
        if (preset == V3ReverbPreset.NONE) null else Ambience(rate, channels, preset)

    // Coalesce rapid slider changes while a transition is in flight. A new EQ must
    // never erase a running reverb tail, and changing rooms must not reset the EQ.
    private fun update(next: ToneConfig) {
        if (eqLeft == 0 && (config.gains != next.gains || config.preampDb != next.preampDb)) {
            oldEq = eq
            eq = Equalization(rate, channels, next.gains, next.preampDb)
            eqLeft = ramp
            config = config.copy(gains = next.gains, preampDb = next.preampDb)
        }
        if (roomLeft == 0 && config.effectiveRoom != next.effectiveRoom) {
            oldRoom = room
            room = roomFor(next.effectiveRoom)
            roomLeft = ramp
            config = config.copy(room = next.room, scene = next.scene)
        }
    }

    fun process(input: ByteBuffer, output: ByteBuffer, next: ToneConfig) {
        update(next)
        if (eq.flat && room == null && eqLeft == 0 && roomLeft == 0) {
            output.put(input)
            return
        }
        while (input.remaining() >= channels * 2) {
            for (channel in 0 until channels) {
                val dry = input.short / 32768f
                var sample = eq.sample(dry, channel)
                if (eqLeft > 0) {
                    val previous = oldEq!!.sample(dry, channel)
                    sample += (previous - sample) * (eqLeft.toFloat() / ramp)
                }
                var result = room?.sample(sample, channel) ?: sample
                if (roomLeft > 0) {
                    val previous = oldRoom?.sample(sample, channel) ?: sample
                    result += (previous - result) * (roomLeft.toFloat() / ramp)
                }
                // Soft knee on boosted peaks only. Unity bypass remains bit-exact.
                val excess = abs(result) - .9f
                if (excess > 0f) result = sign(result) * (.9f + excess / (1 + 10 * excess))
                output.putShort((result * 32768f).roundToInt().coerceIn(-32768, 32767).toShort())
            }
            if (eqLeft > 0 && --eqLeft == 0) oldEq = null
            if (roomLeft > 0 && --roomLeft == 0) oldRoom = null
        }
    }
}

private class Equalization(rate: Int, channels: Int, gains: List<Float>, preampDb: Float) {
    private val scale = 10.0.pow(preampDb / 20.0)
    private val filters = eqCentersHz.mapIndexedNotNull { i, hz ->
        val gain = gains.getOrNull(i) ?: 0f
        if (gain == 0f || hz * 2 >= rate) null else Peak(hz, gain, rate, channels)
    }.toTypedArray()
    val flat = filters.isEmpty() && scale == 1.0

    fun sample(input: Float, channel: Int): Float {
        var value = input * scale
        for (filter in filters) value = filter.process(value, channel)
        return value.toFloat()
    }
}

// Constant-Q peaking biquad. Double precision keeps 31 Hz numerically stable at 96 kHz.
private class Peak(hz: Int, gain: Float, rate: Int, channels: Int) {
    private val w = 2 * PI * hz / rate
    private val a = 10.0.pow(gain / 40.0)
    private val alpha = sin(w) / (2 * 1.41)
    private val norm = 1.0 / (1 + alpha / a)
    private val b0 = (1 + alpha * a) * norm
    private val b1 = -2 * cos(w) * norm
    private val b2 = (1 - alpha * a) * norm
    private val a2 = (1 - alpha / a) * norm
    private val z1 = DoubleArray(channels)
    private val z2 = DoubleArray(channels)

    fun process(x: Double, c: Int): Double {
        val y = b0 * x + z1[c]
        z1[c] = b1 * (x - y) + z2[c]
        z2[c] = b2 * x - a2 * y
        return y
    }
}

private data class Room(val size: Float, val decaySec: Float, val damping: Float, val wet: Float)

private class Ambience(private val rate: Int, channels: Int, preset: V3ReverbPreset) {
    private val shape = when (preset) {
        V3ReverbPreset.STUDIO -> Room(.54f, .37f, .51f, .18f)
        V3ReverbPreset.CHAMBER -> Room(.77f, .87f, .40f, .23f)
        V3ReverbPreset.HALL -> Room(1.08f, 1.85f, .36f, .26f)
        V3ReverbPreset.CATHEDRAL -> Room(1.43f, 3.45f, .32f, .3f)
        V3ReverbPreset.PLATE -> Room(.62f, 1.48f, .14f, .25f)
        V3ReverbPreset.NONE -> error("Bypass has no delay lines")
    }
    private fun length(ms: Float, c: Int) = ((ms * shape.size + c * .53f) * rate / 1000).roundToInt().coerceAtLeast(1)
    private val paths = Array(channels) { c ->
        val times = floatArrayOf(23.3f, 29.7f, 34.1f, 39.1f, 41.7f, 43.7f)
        Array(times.size) { Delay(length(times[it], c), shape, rate) }
    }
    private val first = Array(channels) { Diffuser(length(5.1f, it)) }
    private val second = Array(channels) { Diffuser(length(1.7f, it)) }

    fun sample(input: Float, c: Int): Float {
        var echoes = 0f
        for (path in paths[c]) echoes += path.next(input)
        val diffuse = second[c].next(first[c].next(echoes * .35f))
        return input * (1f - shape.wet * .5f) + diffuse * shape.wet
    }
}

private class Delay(length: Int, shape: Room, rate: Int) {
    private val data = FloatArray(length)
    private val feedback = .001.pow(length / (rate * shape.decaySec).toDouble()).toFloat()
    private val damping = shape.damping
    private var index = 0
    private var low = 0f

    fun next(input: Float): Float {
        val delayed = data[index]
        low += (delayed - low) * (1f - damping)
        data[index] = input + low * feedback
        if (++index == data.size) index = 0
        return delayed
    }
}

private class Diffuser(length: Int) {
    private val data = FloatArray(length)
    private var index = 0
    fun next(input: Float): Float {
        val y = data[index] - .6f * input
        data[index] = input + .6f * y
        if (++index == data.size) index = 0
        return y
    }
}
