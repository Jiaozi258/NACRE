package com.asmrhelper.ui.studio

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

internal data class XimaId(val kind: String, val id: String) {
    val key get() = "$kind/$id"
    val url get() = "https://m.ximalaya.com/$key"
    val album get() = kind == "album"
    companion object {
        private val links = Regex("""(?i)https?://[^\s<>"，。！？、【】（）]+""")
        private val pages = setOf("www.ximalaya.com","m.ximalaya.com","ximalaya.com")
        private val shortcuts = setOf("xima.tv","www.xima.tv","s.ximalaya.com")
        private val number = Regex("[1-9][0-9]{0,17}")
        fun allowed(url: HttpUrl) = url.host in pages && url.isHttps && url.port == 443 &&
            url.username.isEmpty() && url.password.isEmpty()
        fun link(text: String): HttpUrl? = links.findAll(text.take(8192)).mapNotNull {
            it.value.trimEnd('.',',',')',']','!','。','”').toHttpUrlOrNull()
        }.firstOrNull { (it.host in pages || it.host in shortcuts) && it.username.isEmpty() &&
            it.password.isEmpty() && it.port == (if (it.isHttps) 443 else 80) }
            ?.newBuilder()?.scheme("https")?.port(443)?.fragment(null)?.build()

        fun parse(raw: String): XimaId? {
            val uri = raw.toHttpUrlOrNull()?.takeIf(::allowed) ?: return null
            val parts = uri.pathSegments.filter(String::isNotEmpty).dropWhile { it == "share" }
            val kind = parts.firstOrNull() ?: return null
            val id = parts.getOrNull(1)?.takeIf { number.matches(it) } ?: return null
            return when (kind) {
                "album", "sound" -> XimaId(kind,id)
                "track" -> XimaId("sound",id)
                "youshengshu","ertong","renwen","lishi","xiangsheng","jiaoyu","wenzhai","yinyue" ->
                    parts.getOrNull(2)?.takeIf { number.matches(it) }?.let { XimaId("sound",it) } ?: XimaId("album",id)
                else -> null
            }
        }
        fun fromKey(key: String) = parse("https://m.ximalaya.com/$key")?.takeIf { it.key == key }
    }
}

internal data class XimaBook(
    val root: XimaId, val title: String, val chapter: XimaId = root,
    val chapterName: String = "", val seconds: Int = 0, val length: Int = 0,
    val manual: Boolean = false,
    val positions: Map<String, Int> = emptyMap()
) {
    fun savedPosition(page: XimaId) = if (chapter == page) seconds else positions[page.key] ?: 0

    fun json() = JSONObject().put("root",root.key).put("title",title).put("chapter",chapter.key)
        .put("name",chapterName).put("seconds",seconds).put("length",length).put("manual",manual).put("positions",JSONObject(positions))

    fun record(page: XimaId, name: String, position: Int, duration: Int, bookmark: Boolean): XimaBook {
        if (!root.album && page != root) return this
        val end = duration.coerceAtLeast(0)
        val history = if (chapter == page || seconds <= 0) positions else positions + (chapter.key to seconds)
        return copy(chapter = page, positions = history - page.key, chapterName = name.ifBlank { if (page == chapter) chapterName else "" }.take(140),
            seconds = position.coerceIn(0, if (end > 0) end else Int.MAX_VALUE), length = end, manual = bookmark)
    }

    companion object {
        fun decode(raw: String): List<XimaBook> {
            val items = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            return (0 until items.length()).mapNotNull { index ->
                val item = items.optJSONObject(index) ?: return@mapNotNull null
                val root = XimaId.fromKey(item.optString("root")) ?: return@mapNotNull null
                val chapter = XimaId.fromKey(item.optString("chapter")) ?: root
                val saved = item.optJSONObject("positions") ?: JSONObject()
                val history = saved.keys().asSequence().filter { XimaId.fromKey(it) != null && saved.optInt(it) > 0 }
                    .associateWith { saved.optInt(it) }
                XimaBook(root,item.optString("title"), positions = history).record(chapter,item.optString("name"),
                    item.optInt("seconds"),item.optInt("length"),item.optBoolean("manual"))
            }.distinctBy { it.root }
        }
    }
}

internal fun List<XimaBook>.putBook(book: XimaBook) = listOf(book) + filterNot { it.root == book.root }

internal fun ximaTime(seconds: Int): String = java.lang.String.format(java.util.Locale.ROOT,
    "%02d:%02d", seconds / 60, seconds % 60)

internal fun parseXimaTime(raw: String): Int? {
    val parts = raw.trim().replace('：',':').split(':')
    if (parts.size !in 2..3 || parts.any { it.length !in 1..5 || !it.all(Char::isDigit) }) return null
    val values = parts.map { it.toIntOrNull() ?: return null }
    if (values.drop(1).any { it > 59 }) return null
    return values.fold(0) { result, n -> result * 60 + n }
}

internal fun List<XimaBook>.visibleBooks(query: String, pinned: Set<String>): List<XimaBook> {
    val term = query.trim()
    return filter { it.title.contains(term,true) || it.chapterName.contains(term,true) || it.root.id == term }
        .sortedByDescending { it.root.key in pinned }
}

internal fun bookSeek(currentMs: Long, deltaMs: Long, lengthMs: Long): Long =
    (currentMs.coerceAtLeast(0) + deltaMs.coerceIn(-60000,60000)).coerceIn(0, lengthMs.coerceAtLeast(0))

internal fun resumePoint(seconds: Int, length: Int): Int =
    if (length > 0 && seconds >= length) 0 else seconds.coerceAtLeast(0)
