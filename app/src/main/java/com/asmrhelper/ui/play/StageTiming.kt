package com.asmrhelper.ui.play

import com.asmrhelper.util.WordLyricLine
import java.text.BreakIterator
import kotlin.math.max

internal fun lineEnd(lines: List<WordLyricLine>, i: Int): Long {
    val l = lines[i]
    val next = lines.getOrNull(i + 1)?.startMs
    val end = l.words.lastOrNull()?.endMs?.takeIf { it > l.startMs } ?: l.endMs
    val until = if (next == null || next - end >= 3200 && end > l.startMs) end else next
    return if (until > l.startMs) until else l.startMs + 4000
}

internal fun linePhase(now: Long, start: Long, end: Long) =
    ((now - start).toFloat() / (end - start).coerceAtLeast(1L)).coerceIn(0f,1f)

internal data class SungUnit(val from: Int, val to: Int, val start: Long, val end: Long) {
    fun phase(now: Long) = linePhase(now, start, end)
}

// Segment visual units independently from provider timing. A single YRC interval may
// describe several Han characters, or only a syllable of a Latin word.
internal fun sungUnits(line: WordLyricLine, until: Long): List<SungUnit> {
    val text = line.text
    if (text.isBlank()) return emptyList()
    val chars = BreakIterator.getCharacterInstance()
    chars.setText(text)
    val runs = ArrayList<IntRange>()
    var a = chars.first()
    var word = -1
    fun flush(b: Int) {
        if (word >= 0) runs += word until b
        word = -1
    }
    while (a < text.length) {
        val cp = text.codePointAt(a)
        val b = chars.next()
        val single = when (Character.UnicodeScript.of(cp)) {
            Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA, Character.UnicodeScript.HANGUL -> true
            else -> false
        }
        val join = (cp == 39 || cp == 8217 || cp == 45) && word >= 0 &&
            b < text.length && Character.isLetter(text.codePointAt(b))
        when {
            single -> { flush(a); runs += a until b }
            Character.isLetterOrDigit(cp) || join -> if (word < 0) word = a
            else -> {
                flush(a)
                if (!Character.isWhitespace(cp)) {
                    if (runs.isNotEmpty() && runs.last().last == a-1 && cp < 0x10000)
                        runs[runs.lastIndex] = runs.last().first until b
                    else runs += a until b
                }
            }
        }
        a = b
    }
    flush(a)
    if (runs.isEmpty()) return emptyList()
    val span = (until - line.startMs).coerceAtLeast(1L)
    fun even() = runs.mapIndexed { i, r ->
        SungUnit(r.first, r.last+1, line.startMs + span*i/runs.size, line.startMs + span*(i+1)/runs.size)
    }
    if (!WordSweep(line).valid) return even()
    val starts = LongArray(runs.size) { Long.MAX_VALUE }
    val ends = LongArray(runs.size) { Long.MIN_VALUE }
    var cursor = 0
    var first = 0
    for (w in line.words) {
        val at = text.indexOf(w.text, cursor)
        cursor = at + w.text.length
        if (w.text.isBlank()) continue
        while (first < runs.size && runs[first].last < at) first++
        var last = first
        while (last < runs.size && runs[last].first < cursor) last++
        val length = w.endMs - w.startMs
        for (k in first until last) {
            starts[k] = minOf(starts[k],w.startMs + length*(k-first)/(last-first))
            ends[k] = max(ends[k],w.startMs + length*(k-first+1)/(last-first))
        }
    }
    if (runs.indices.any { starts[it] >= ends[it] || starts[it] >= until || ends[it] <= line.startMs }) return even()
    return runs.mapIndexed { i,r -> SungUnit(r.first,r.last+1,max(line.startMs,starts[i]),minOf(until,ends[i])) }
}
