package com.asmrhelper.ui.play

import com.asmrhelper.util.WordLyricLine
import kotlin.math.abs

internal enum class Performance(val zh: String, val en: String, val description: String, val hint: String) {
    ORIGINAL("原生", "Original", "保留逐句弹出与滑动歌词", "Original pop or scroll"),
    DEPTH("景深", "Depth", "弹簧滚动，前后句渐隐虚化", "Spring scrolling with soft focus"),
    GLOW("流光", "Glow", "随歌声点亮字词，长音轻轻上浮", "Timed highlights and a gentle lift"),
    POSTER("莫奈", "Monet", "封面渐隐，下一句柔焦", "Edge-to-edge cover and soft-focus preview"),
    CLOCK("时计", "Clock", "每句一圈，上下拖动选句", "One turn per line, drag to seek"),
    SCATTER("心象", "Fragments", "短语交错入场，随歌声停驻", "Phrases drift into focus"),
    PRISM("光辉", "Radiance", "光线聚字，下一句在闪箔间浮现", "Prismatic letters and a glowing outline"),
    WINDOW("雾窗", "Mist", "夜行车窗，指尖划开水雾", "Fingerwriting on a night drive"),
    STREET("街隅", "Street", "拖动旋转视角，门头预告下一句", "Drag to orbit. The marquee previews the next line.");

    val scene get() = this == PRISM || this == WINDOW || this == STREET


    fun label(english: Boolean) = if (english) en else zh
    companion object {
        fun restore(id: String?) = entries.firstOrNull { it.name == id } ?: ORIGINAL
    }
}

// Keep the UI's 200 ms player feed. Only the visible drawing layer needs intermediate frames.
internal class StageClock {
    private var base = 0L
    private var at = 0L
    private var running = false
    private var speed = 1f
    private var correction = 0L

    fun sample(position: Long, now: Long, playing: Boolean, rate: Float) {
        val estimate = positionAt(now)
        val delta = position - estimate
        val jump = !playing || !running || speed != rate || abs(delta) > 110
        base = if (jump) position else estimate
        correction = if (jump) 0L else delta.coerceIn(-32L,32L)
        at = now
        running = playing
        speed = rate
    }
    fun positionAt(now: Long): Long {
        if (!running) return base
        val dt = (now - at).coerceIn(0L, 350L)
        return base + (dt * speed + correction * dt.coerceAtMost(200) / 200f).toLong()
    }
}

// Resolve timed words once per visible line. Invalid timings use a whole-line fade.
internal class WordSweep(line: WordLyricLine) {
    private val words = line.words
    private val length = line.text.length
    private val offsets = IntArray(words.size)
    val valid: Boolean

    init {
        var cursor = 0
        var last = Long.MIN_VALUE
        var ok = words.isNotEmpty()
        for (i in words.indices) {
            val word = words[i]
            val start = line.text.indexOf(word.text, cursor)
            if (start < 0 || word.text.isEmpty() || word.endMs <= word.startMs || word.startMs < last) {
                ok = false
                break
            }
            offsets[i] = start
            cursor = start + word.text.length
            last = word.startMs
        }
        valid = ok
    }

    fun at(time: Long): Float {
        if (!valid) return -1f
        var lo = 0
        var hi = words.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (words[mid].startMs <= time) lo = mid + 1 else hi = mid
        }
        if (lo == 0) return 0f
        val i = lo - 1
        val word = words[i]
        if (time >= word.endMs && lo == words.size) return length.toFloat()
        return offsets[i] + word.text.length *
            ((time - word.startMs).toFloat() / (word.endMs - word.startMs)).coerceIn(0f, 1f)
    }
}

internal fun gapUntil(lines: List<WordLyricLine>, i: Int, now: Long): Long? {
    val line = lines.getOrNull(i) ?: return null
    if (now < line.startMs) return line.startMs
    val next = lines.getOrNull(i+1)?.startMs ?: return null
    val end = line.words.lastOrNull()?.endMs ?: line.endMs
    if (end <= line.startMs || next - end < 3200L || now < end + 400L || now >= next) return null
    return next
}

internal fun expandIsland(fraction: Float, velocity: Float) =
    fraction + velocity.coerceIn(-6f,6f) * .105f >= .5f

// Upper bound also handles simultaneous lines (e.g. a duet) consistently with currentLineIndex.
internal fun stageLine(lines: List<WordLyricLine>, position: Long): Int {
    var lo = 0
    var hi = lines.size
    while (lo < hi) {
        val mid = (lo + hi) ushr 1
        if (lines[mid].startMs <= position) lo = mid + 1 else hi = mid
    }
    return (lo-1).coerceAtLeast(0)
}
