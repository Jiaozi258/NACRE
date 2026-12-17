package com.asmrhelper.player

import kotlin.math.*

/** Frequency edges follow the actual PCM rate, with at least one unique FFT bin per column. */
internal class SpectralFrame(bins: FloatArray, rate: Int) {
    val energy = FloatArray(3)
    val columns = FloatArray(48)
    init {
        val hz = rate / (2f * bins.size)
        val limit = min(bins.size, (18000f / hz).toInt().coerceAtLeast(49))
        var edge = 1
        for (i in columns.indices) {
            val t = (i + 1) / 48f
            val end = (1 + 48*t + (limit-49)*t*t*t).roundToInt().coerceIn(edge+1, limit)
            var power = 0f
            for (bin in edge until end) {
                val f = bin * hz
                val band = if (f < 190f) 0 else if (f < 3200f) 1 else 2
                val e = bins[bin]*bins[bin]
                energy[band] += e
                power += e
            }
            columns[i] = (ln(1f + 38f * sqrt(power) * (1f + t * 1.7f)) / 3.7f).coerceAtMost(1f)
            edge = end
        }
        for (k in 0..2) energy[k] = sqrt(energy[k])
    }
}

internal class SpectrumHistory {
    val bands = Array(3) { FloatArray(64) }
    private val initialPeak = floatArrayOf(.12f,.08f,.04f)
    private val peak = initialPeak.copyOf()
    private val average = FloatArray(3)
    private val since = FloatArray(3) { 1f }
    val impulse = FloatArray(3)
    private val pulse = FloatArray(3)
    private var index = 0
    fun update(frame: SpectralFrame?, speed: Int) {
        index = (index+63)%64
        for (k in 0..2) {
            val sample = frame?.energy?.get(k) ?: 0f
            peak[k] = max(max(sample, peak[k]*.992f), if (k == 2) .014f else .034f)
            val level = ((sample-.0005f)/peak[k]).coerceIn(0f,1f)
            since[k] += 1f/30
            if (level>.15f && level>average[k]*1.27f+.055f && since[k] > .19f-.05f*k) {
                pulse[k] = (.4f+.65f*level).coerceAtMost(1f)
                since[k] = 0f
            }
            average[k] += (level-average[k])*.22f
            impulse[k] = pulse[k]
            val last = bands[k][(index+1)%64]
            val coeff = if (level>last) .43f+.2f*speed else .16f+.065f*speed+.024f*k
            bands[k][index] = last + (level-last)*coeff
        }
    }
    fun clear() {
        bands.forEach { it.fill(0f) }
        initialPeak.copyInto(peak)
        since.fill(1f)
        average.fill(0f)
        pulse.fill(0f)
        impulse.fill(0f)
    }
    fun age(k:Int) = since[k]
    fun at(k:Int, delay:Float = 0f):Float {
        val pos=delay.coerceIn(0f,62f)
        val d=pos.toInt()
        val a=bands[k][(index+d)%64]
        return a+(bands[k][(index+d+1)%64]-a)*(pos-d)
    }
    fun envelope(d:Float):Float {
        var sum=0f
        for (i in -3..3) {
            val j=abs(d+i)
            val bass=at(0,j)
            val mid=at(1,j)
            val high=at(2,j)
            sum+=min(1f,sqrt(bass*bass+.62f*mid*mid+.25f*high*high))*(4-abs(i))
        }
        return sum/16
    }
}
