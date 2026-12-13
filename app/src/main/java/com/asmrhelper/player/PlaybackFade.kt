package com.asmrhelper.player

/** Gains are relative to the current output level, including audio-focus ducking. */
internal object PlaybackFade {
    fun ambientMs(ms: Int): Int = ((ms.coerceIn(300, 1000) + 50) / 100) * 100

    fun interpolate(start: Float, end: Float, elapsedMs: Long, durationMs: Long): Float {
        if (durationMs <= 0) return end
        val t = (elapsedMs.toFloat() / durationMs).coerceIn(0f, 1f)
        return start + (end - start) * t
    }

    /** Use media time for both edges so buffering cannot consume the fade-in. */
    fun ambientGain(positionMs: Long, durationMs: Long, sinceStartMs: Long, fadeMs: Int): Float {
        val ramp = ambientMs(fadeMs).toLong()
        val edge = if (durationMs > 0) minOf(ramp, (durationMs / 2).coerceAtLeast(1)) else ramp
        val attack = interpolate(0f, 1f, sinceStartMs, edge)
        if (durationMs <= 0) return attack
        return minOf(attack, interpolate(0f, 1f, durationMs - positionMs, edge))
    }
}
