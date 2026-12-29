package com.asmrhelper.player

import java.io.IOException

internal fun isBiliMedia(host: String?): Boolean {
    val name = host?.lowercase() ?: return false
    return name.endsWith(".bilivideo.com") || name.endsWith(".bilivideo.cn") ||
        name.endsWith(".hdslb.com") || name.endsWith(".biliimg.com")
}

// A 206 Content-Length describes this response, not the whole audio file.
internal class BiliRange(val start: Long, length: Long = -1L) {
    private var limit = if (length < 0) Long.MAX_VALUE else start + length
    private var size = -1L
    var position = start
        private set
    private var chunkEnd = start
    val length get() = if (limit == Long.MAX_VALUE) -1L else limit - start
    val done get() = position == limit
    val remaining get() = chunkEnd - position
    val requestSize get() = minOf(limit - position, 4L * 1024 * 1024)
    val header get() = "bytes=$position-${position + requestSize - 1}"

    fun acceptFull(total: Long) {
        if (position != 0L || total <= 0) throw IOException("Cannot resume full response")
        limit = minOf(limit, total)
        chunkEnd = limit
    }

    fun accept(contentRange: String?) {
        val match = range.matchEntire(contentRange?.trim().orEmpty())
            ?: throw IOException("Missing or invalid Content-Range")
        val first = match.groupValues[1].toLongOrNull()
        val last = match.groupValues[2].toLongOrNull() ?: throw IOException("Invalid range end")
        val total = match.groupValues[3].toLongOrNull() ?: throw IOException("Missing media size")
        if (first != position || last < position || last >= total || last-position >= requestSize ||
            (size >= 0 && total != size)) throw IOException("Inconsistent media range")
        size = total
        limit = minOf(limit, total)
        chunkEnd = last + 1
    }

    fun advance(bytes: Int) {
        if (bytes <= 0 || bytes > remaining) throw IOException("Incomplete media chunk")
        position += bytes
    }

    private companion object {
        val range = Regex("""bytes\s+(\d+)-(\d+)/(\d+)""", RegexOption.IGNORE_CASE)
    }
}
