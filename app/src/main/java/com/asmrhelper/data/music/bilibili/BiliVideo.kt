package com.asmrhelper.data.music.bilibili

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject

data class BiliPart(val number: Int, val cid: Long, val title: String, val seconds: Long)

data class BiliVideo(
    val id: String, val title: String, val cover: String,
    val parts: List<BiliPart>, val selected: BiliPart
) {
    val displayTitle: String get() = if (parts.size == 1) title
        else "$title · P${selected.number} ${selected.title}".trimEnd()
    val link: String get() = BiliLink(id, selected.number).url
}

data class BiliLink(val id: String, val page: Int = 1) {
    val url: String get() = "https://www.bilibili.com/video/$id" + if (page == 1) "" else "?p=$page"

    companion object {
        private val bv = Regex("""BV[A-Za-z0-9]{10}""")
        private val link = Regex("""(?i)https?://[^\s<>"，。！？、【】（）]+""")

        fun shareUrl(text: String): HttpUrl? = link.findAll(text).mapNotNull {
            it.value.trimEnd('.', ',', ')', ']','!').toHttpUrlOrNull()
        }.firstOrNull {
            it.host in setOf("b23.tv", "www.bilibili.com", "bilibili.com", "m.bilibili.com") &&
                it.port == (if (it.isHttps) 443 else 80) && it.username.isEmpty() && it.password.isEmpty()
        }

        fun parse(text: String): BiliLink? {
            val raw = text.trim()
            if (bv.matches(raw)) return BiliLink(raw)
            val uri = shareUrl(raw) ?: return null
            if (uri.host == "b23.tv") return null
            val id = uri.pathSegments.firstOrNull { bv.matches(it) } ?: return null
            val page = uri.queryParameter("p")?.let { it.toIntOrNull()?.takeIf { n -> n > 0 } ?: return null }
            return BiliLink(id, page ?: 1)
        }

        fun recognizes(text: String) = bv.matches(text.trim()) || shareUrl(text) != null
    }

    fun video(json: JSONObject): BiliVideo? {
        val data = json.optJSONObject("data") ?: return null
        val pages = data.optJSONArray("pages")
        val parts = if (pages == null || pages.length() == 0) {
            val cid = data.optLong("cid")
            if (cid <= 0) return null
            listOf(BiliPart(1, cid, "", data.optLong("duration")))
        } else (0 until pages.length()).mapNotNull { index ->
            val part = pages.optJSONObject(index) ?: return@mapNotNull null
            val cid = part.optLong("cid")
            if (cid <= 0) return@mapNotNull null
            BiliPart(part.optInt("page", index + 1), cid, part.optString("part"),
                part.optLong("duration", if (pages.length() == 1) data.optLong("duration") else 0L))
        }
        return BiliVideo(id, data.optString("title").ifBlank { id }, BilibiliJson.https(data.optString("pic")),
            parts, parts.firstOrNull { it.number == page } ?: return null)
    }
}

/** Immutable per-play state. One backup first, then at most one new request for fresh URLs. */
internal data class BiliRoutes(
    val urls: List<String>,
    private val tried: Set<String> = emptySet(),
    private val refreshed: Boolean = false
) {
    val next get() = urls.firstOrNull { it !in tried }

    suspend fun afterFailure(failed: String, reload: suspend () -> List<String>): BiliRoutes {
        val rejected = tried + failed
        return if (!refreshed && (rejected.size > 1 || urls.all { it in rejected }))
            BiliRoutes(reload(), rejected, refreshed = true)
        else copy(tried = rejected)
    }
}
