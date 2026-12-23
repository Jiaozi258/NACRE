package com.asmrhelper.ui.play

internal fun stackToolLabel(width: Int, icon: Int, text: Int, gap: Int) =
    icon + text + gap > width

internal enum class BreathPhase(val expanded: Boolean) {
    INHALE(true), FULL(true), EXHALE(false), EMPTY(false);

    companion object {
        const val STEP_MS = 4000L
        fun at(elapsedMs: Long) = entries[((elapsedMs.coerceAtLeast(0) / STEP_MS) % entries.size).toInt()]
    }
}

internal fun seekTimestamp(fraction: Float, durationMs: Long): Long {
    if (durationMs <= 0 || !fraction.isFinite()) return 0L
    return (durationMs * fraction.toDouble().coerceIn(0.0, 1.0)).toLong()
}
