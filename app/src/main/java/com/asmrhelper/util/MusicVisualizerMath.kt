package com.asmrhelper.util

import kotlin.math.*

/** 音频可视化柱状图归一化：把原始波形/FFT 数据降采样为 0..1 的柱高。 */
object MusicVisualizerMath {
    fun barsFromWaveform(bytes: ByteArray?, barCount: Int): FloatArray {
        val bars = FloatArray(barCount.coerceAtLeast(0))
        if (bytes == null || bytes.isEmpty() || barCount <= 0) return bars
        val perBar = bytes.size / barCount
        for (i in 0 until barCount) {
            val start = i * perBar
            val end = if (i == barCount - 1) bytes.size else start + perBar
            var sum = 0f
            for (j in start until end) {
                sum += abs((bytes[j].toInt() and 0xFF) - 128) / 128f
            }
            bars[i] = if (end > start) sum / (end - start) else 0f
        }
        return bars
    }

    fun barsFromFft(magnitudes: FloatArray?, barCount: Int): FloatArray {
        val bars = FloatArray(barCount.coerceAtLeast(0))
        if (magnitudes == null || magnitudes.isEmpty() || barCount <= 0) return bars
        val perBar = magnitudes.size / barCount
        for (i in 0 until barCount) {
            val start = i * perBar
            val end = if (i == barCount - 1) magnitudes.size else start + perBar
            var sum = 0f
            for (j in start until end) sum += magnitudes[j].coerceIn(0f, 1f)
            bars[i] = if (end > start) sum / (end - start) else 0f
        }
        return bars
    }

    // Android packs DC and Nyquist into the first pair. All other pairs are signed.
    fun decodeFft(bytes: ByteArray): FloatArray = FloatArray(bytes.size / 2) { i ->
        if (i == 0) 0f else (hypot(bytes[i * 2].toFloat(), bytes[i * 2 + 1].toFloat()) / 128f).coerceAtMost(1f)
    }

    fun energy(bytes: ByteArray): Int {
        if (bytes.isEmpty()) return 0
        var sum = 0.0
        for (b in bytes) {
            val sample = (b.toInt() and 255) - 128
            sum += sample * sample
        }
        return sqrt(sum / bytes.size).toInt().coerceIn(0, 100)
    }

    fun spectrum(fft: FloatArray?, wave: ByteArray?, count: Int = 48): FloatArray {
        if (count <= 0) return FloatArray(0)
        if (fft == null || fft.size < 2 || fft.none { it > 0f }) return barsFromWaveform(wave, count)
        // Logarithmic bin spacing, compress peaks to keep quieter harmonics visible.
        val step = ln(fft.size.toFloat()) / count
        return FloatArray(count) { i ->
            val start = exp(step * i).toInt().coerceIn(1, fft.lastIndex)
            val end = exp(step * (i + 1)).roundToInt().coerceIn(start + 1, fft.size)
            var peak = 0f
            for (j in start until end) peak = max(peak, fft[j])
            ln(1f + 50f * peak.coerceIn(0f, 1f)) / ln(51f)
        }
    }

    fun smooth(level: Float, target: Float, seconds: Float): Float {
        val response = if (target > level) .045f else .22f
        return target + (level - target) * exp(-seconds.coerceAtLeast(0f) / response)
    }
}
