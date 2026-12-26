package com.asmrhelper.ui.play

import com.asmrhelper.util.WordLyricLine
import kotlin.math.abs

internal enum class Performance(val zh: String, val en: String, val description: String, val hint: String) {
    ORIGINAL("原生", "Original", "保留逐句弹出与滑动歌词", "Original pop or scroll"),
    DEPTH("景深", "Depth", "弹簧滚动，前后句渐隐虚化", "Spring scrolling with soft focus"),
    GLOW("流光", "Glow", "字词依次旋转点亮，整句轻浮", "Rotating highlights and a gentle drift"),
    WHISPER("倾诉", "Whisper", "散文式断行，斜体重音与缓慢推近", "Intimate lines with italic emphasis"),
    STILL("静止", "Still", "三行居中，关闭歌词动效", "Three centered lines without motion"),
    POSTER("莫奈", "Monet", "封面与歌词并排，底部跟随已有频谱", "Cover poster with live spectrum when enabled"),
    CLOCK("时计", "Clock", "封面表盘与弧形歌词，拖动选句", "Cover dial with curved lines, drag to seek"),
    SCATTER("心象", "Fragments", "散落的字词随歌声聚合", "Scattered letters gather in time"),
    VERSE("商籁", "Sonnet", "镂空标题、短线与诗稿边框", "Outlined type and editorial rules"),
    ORBIT("回环", "Orbit", "歌词沿倾斜的环轨推进", "Lines orbit a tilted ellipse");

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

    fun sample(position: Long, now: Long, playing: Boolean, rate: Float) {
        val estimate = positionAt(now)
        val delta = position - estimate
        base = if (!playing || !running || speed != rate || abs(delta) > 110) position
            else estimate + delta / 4
        at = now
        running = playing
        speed = rate
    }
    fun positionAt(now: Long) = base + if (running) ((now - at).coerceIn(0L, 350L) * speed).toLong() else 0L
}

internal fun stageProgress(line: WordLyricLine, time: Long): Float {
    if (time < line.startMs) return 0f
    val span = (line.endMs - line.startMs).coerceAtLeast(1)
    return ((time - line.startMs).toFloat() / span).coerceIn(0f, 1f)
}

// Return the fractional UTF-16 offset reached by the singer, including pauses between words.
internal fun sungOffset(line: WordLyricLine, time: Long): Float {
    val text = line.text
    if (line.words.isEmpty()) return stageProgress(line, time) * text.length
    var cursor = 0
    for (word in line.words) {
        if (time < word.startMs) return cursor.toFloat()
        val start = text.indexOf(word.text, cursor)
        if (start < 0) return stageProgress(line, time) * text.length
        cursor = start + word.text.length
        if (time < word.endMs) return start + word.text.length *
            ((time - word.startMs).toFloat() / (word.endMs - word.startMs).coerceAtLeast(1))
    }
    return text.length.toFloat()
}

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
