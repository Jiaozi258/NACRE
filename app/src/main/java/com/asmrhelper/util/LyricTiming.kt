package com.asmrhelper.util

enum class LyricMode { JUMP, SCROLL }

/** 歌词副文本展示模式：关闭 / 翻译 / 谐音 / 双字幕。 */
enum class LyricCaptionMode { OFF, TRANSLATION, ROMANIZATION, BOTH }

/** 滑动歌词的视觉样式：平铺（普通居中高亮）或鱼眼（圆柱式缩放衰减）。 */
enum class LyricScrollStyle { FLAT, FISHEYE }

/** 当前进度对应的歌词行：最后一个 timeMs <= progressMs 的下标，无匹配取 0。 */
fun List<LrcLine>.currentLineIndex(progressMs: Long): Int =
    indexOfLast { it.timeMs <= progressMs }.coerceAtLeast(0)

/** 歌词滚动锚点：JUMP 直接跳当前行；SCROLL 让当前行尽量居中（上移 visibleCount/2 行）。 */
fun scrollAnchorIndex(currentIndex: Int, mode: LyricMode, visibleCount: Int): Int =
    when (mode) {
        LyricMode.JUMP -> currentIndex
        LyricMode.SCROLL -> (currentIndex - visibleCount / 2).coerceAtLeast(0)
    }

/** Pair secondary lines once per song. Never attach a missing translation to a neighbour twice. */
internal fun alignCaptions(
    lines: List<WordLyricLine>, mode: LyricCaptionMode,
    translated: List<WordLyricLine>, romanized: List<WordLyricLine>
): List<WordLyricLine> {
    if (mode == LyricCaptionMode.OFF || lines.isEmpty()) return emptyList()
    fun match(source: List<WordLyricLine>): Array<WordLyricLine?> {
        val result = arrayOfNulls<WordLyricLine>(lines.size)
        for (sub in source) {
            if (sub.text.isBlank()) continue
            val index = lines.binarySearchBy(sub.startMs) { it.startMs }
            val next = if (index >= 0) index else -index - 1
            val i = when {
                next == lines.size -> next - 1
                next > 0 && sub.startMs - lines[next-1].startMs <= lines[next].startMs - sub.startMs -> next - 1
                else -> next
            }
            val t = lines[i].startMs
            val delta = kotlin.math.abs(t - sub.startMs)
            val prev = result[i]
            if (delta <= 1500 && (prev == null || delta < kotlin.math.abs(prev.startMs - t))) result[i] = sub
        }
        return result
    }
    val a = if (mode != LyricCaptionMode.ROMANIZATION && translated.isNotEmpty()) match(translated) else null
    val b = if (mode != LyricCaptionMode.TRANSLATION && romanized.isNotEmpty()) match(romanized) else null
    if (a == null && b == null) return emptyList()
    return lines.mapIndexed { i, line ->
        val first = a?.get(i)?.text.orEmpty()
        val second = b?.get(i)?.text.orEmpty()
        val text = when {
            first.isEmpty() -> second
            second.isEmpty() || first == second -> first
            else -> "$first\n$second"
        }
        WordLyricLine(line.startMs, line.endMs, text)
    }
}
