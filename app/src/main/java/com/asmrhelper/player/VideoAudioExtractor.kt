package com.asmrhelper.player

import android.content.Context
import android.media.MediaMetadataRetriever
import com.asmrhelper.R
import com.asmrhelper.data.music.bilibili.BilibiliFingerprint
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.data.music.bilibili.BiliLink
import com.asmrhelper.data.music.bilibili.BilibiliMusicSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

data class VideoInfo(
    val title: String,
    val platform: String,
    val durationMs: Long
)

data class ExtractionResult(
    val title: String,
    val platform: String,
    val sourceUrl: String,
    val filePath: String,
    val durationMs: Long,
    val fileSizeBytes: Long
)

@Singleton
class VideoAudioExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sources: MusicSourceManager
) {
    private var lastError: String? = null

    /** 当前进行中的下载连接，用于取消时主动断开以中断阻塞读取。 */
    @Volatile private var activeConnection: HttpURLConnection? = null

    private val bili get() = sources.sourceForId("bilibili") as BilibiliMusicSource

    /** 取消进行中的下载：断开底层 socket 使阻塞的 read() 抛出异常。 */
    fun cancelActiveDownload() {
        try { activeConnection?.disconnect() } catch (_: Exception) { }
        activeConnection = null
    }

    /** Set before [extractAudio] to force a specific platform extractor.
     *  "auto" (or null) → detect from URL; "bilibili" | "youtube" | "douyin" → force. */
    var selectedPlatform: String? = null

    enum class InitResult { OK }

    fun saveError() = context.getString(R.string.video_save_error)
    fun getLastError(): String = lastError ?: context.getString(R.string.video_extract_unknown_error)

    companion object {
        private const val CONNECT_TIMEOUT = 15_000
        private const val READ_TIMEOUT = 300_000
        // 下载最大重试次数：解决 CDN 提前断流导致的 ProtocolException: unexpected end of stream
        private const val MAX_DOWNLOAD_ATTEMPTS = 3
        private val CN_UA =
            "Mozilla/5.0 (Linux; Android 14; zh-CN) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        // Proxy instances for YouTube — Piped + Invidious.
        // In China, most are blocked by GFW. A VPN is needed.
        // Check https://docs.invidious.io/instances/ for current status.
        private val YOUTUBE_PROXIES = listOf(
            "https://pipedapi.kavin.rocks",       // Piped (often better uptime)
            "https://pipedapi.adminforge.de",
            "https://yewtu.be",                    // Invidious
            "https://inv.nadeko.net",
            "https://inv.bp.projectsegfau.lt",
            "https://invidious.privacyredirect.com",
            "https://vid.puffyan.us",
            "https://invidious.tiekoetter.com",
            "https://inv.zzls.xyz",
        )
    }

    suspend fun init(): InitResult = InitResult.OK
    fun resetInit() { lastError = null }

    // ── Public API ────────────────────────────────────────

    suspend fun extractInfo(url: String): VideoInfo? = withContext(Dispatchers.IO) {
        try {
            val platform = selectedPlatform ?: detectPlatform(url)
            when (platform) {
                "bilibili" -> extractBilibiliInfo(url, platform)
                "youtube" -> extractYoutubeInfo(url, platform)
                else -> extractBilibiliInfo(url, platform) // fallback
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BilibiliMusicSource.Failure) {
            lastError = e.message
            null
        } catch (e: Exception) {
            lastError = "${e.javaClass.simpleName}: ${e.message}"
            null
        }
    }

    suspend fun extractAudio(
        url: String,
        onProgress: (Float) -> Unit = {}
    ): ExtractionResult? = withContext(Dispatchers.IO) {
        try {
            val platform = selectedPlatform ?: detectPlatform(url)
            when (platform) {
                "bilibili" -> extractBilibiliAudio(url, platform, onProgress)
                "youtube" -> extractYoutubeAudio(url, platform, onProgress)
                "douyin" -> extractDouyinAudio(url, platform, onProgress)
                else -> {
                    lastError = context.getString(R.string.video_extract_unsupported_platform)
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BilibiliMusicSource.Failure) {
            lastError = e.message
            null
        } catch (e: Exception) {
            lastError = "${e.javaClass.simpleName}: ${e.message}"
            null
        }
    }

    // ═══════════════════════════════════════════════════════
    //  Bilibili (api.bilibili.com)
    // ═══════════════════════════════════════════════════════

    private suspend fun extractBilibiliInfo(url: String, platform: String): VideoInfo {
        val video = bili.video(url)
        return VideoInfo(video.displayTitle, platform, video.selected.seconds * 1000)
    }

    private class DownloadHttp(val status: Int, message: String) : IOException(message)

    private suspend fun extractBilibiliAudio(
        url: String, platform: String, onProgress: (Float) -> Unit
    ): ExtractionResult? {
        val video = bili.video(url)
        val job = currentCoroutineContext()
        val dir = outputDir(platform)
        val tried = mutableSetOf<String>()
        var detail = context.getString(R.string.bili_net)
        // A new file per candidate prevents splicing different bitrates on fallback.
        attempts@ for (pass in 0..1) {
            val urls = bili.streams(video, audioOnly = true)
            var expired = false
            for (candidate in urls.filterNot { it in tried }.take(if (pass == 0) 3 else 1)) {
                job.ensureActive()
                tried += candidate
                val file = File.createTempFile("bili-", ".m4a", dir)
                var keep = false
                try {
                    onProgress(0.05f)
                    downloadStream(candidate, file, mapOf("Referer" to "https://www.bilibili.com/",
                        "User-Agent" to BilibiliFingerprint.WEB_UA), {
                            job.ensureActive()
                            onProgress(it)
                        }, 0.05f, 0.95f, attempts = 1, readTimeoutMs = 25_000, bounded = true)
                    job.ensureActive()
                    if (file.length() < 1024L || !hasAudioTrack(file)) {
                        detail = context.getString(R.string.bili_invalid_file)
                        continue
                    }
                    val result = finalizeResult(file, video.displayTitle, platform, video.link, video.selected.seconds)
                        ?: continue
                    job.ensureActive()
                    keep = true
                    bili.report(R.string.bili_save, context.getString(R.string.bili_done))
                    return result
                } catch (e: DownloadHttp) {
                    detail = if (e.status == 403) context.getString(R.string.bili_cdn_denied) else e.message.orEmpty()
                    if (e.status == 412 || e.status == 429 || e.status == 401) break@attempts
                    if (e.status == 403 || e.status == 410) expired = true
                } catch (_: IOException) {
                    job.ensureActive()
                    detail = context.getString(R.string.bili_net)
                } finally {
                    if (!keep) file.delete()
                }
            }
            if (!expired) break
        }
        bili.report(R.string.bili_save, detail)
        lastError = context.getString(R.string.bili_save) + " · " + detail
        return null
    }

    //  YouTube (Invidious public API)
    // ═══════════════════════════════════════════════════════

    private fun extractYoutubeInfo(url: String, platform: String): VideoInfo? {
        val videoId = extractYoutubeId(url)
            ?: run { lastError = context.getString(R.string.video_extract_youtube_id_failed); return null }
        // YouTube in China: try Invidious/Piped proxies. If all fail, tell user.
        val resp = invidiousApi("videos/$videoId?fields=title,lengthSeconds")
        if (resp != null) {
            val title = resp.optString("title", context.getString(R.string.video_extract_unknown_video))
            val dur = resp.optLong("lengthSeconds", 0L)
            lastError = null
            return VideoInfo(title = title, platform = platform, durationMs = dur * 1000)
        }
        // All proxies failed — the error from invidiousApi already says why
        return null
    }

    private fun extractYoutubeAudio(
        url: String,
        platform: String,
        onProgress: (Float) -> Unit
    ): ExtractionResult? {
        val videoId = extractYoutubeId(url)
            ?: run { lastError = context.getString(R.string.video_extract_youtube_id_failed); return null }

        onProgress(0f)

        // YouTube is blocked in China. Try Invidious/Piped proxy instances.
        // The download itself also needs to go through — googlevideo.com may
        // also be blocked, in which case a VPN is required.
        val resp = invidiousApi("videos/$videoId?fields=title,lengthSeconds,adaptiveFormats")
        if (resp != null) {
            return extractFromInvidiousResponse(resp, videoId, url, platform, onProgress)
        }

        // All proxies blocked. lastError already set by invidiousApi.
        return null
    }

    /** Parse proxy API response and download audio.
     *  Handles both Invidious format (itag as string) and Piped format (itag as int). */
    private fun extractFromInvidiousResponse(
        resp: JSONObject, videoId: String, url: String, platform: String,
        onProgress: (Float) -> Unit
    ): ExtractionResult? {
        val title = resp.optString("title", context.getString(R.string.video_extract_unknown_video))
        val durSec = resp.optLong("lengthSeconds", 0L)
        val formats = resp.optJSONArray("adaptiveFormats")
            ?: run { lastError = context.getString(R.string.video_extract_proxy_no_stream); return null }

        // Best audio itags: 140 (m4a 128k), 251 (opus 160k), 139 (m4a 48k)
        val preferredItags = setOf("140", "251", "139", "140", "251", "139")
        var audioUrl: String? = null
        for (target in listOf("251", "140", "139")) {
            for (i in 0 until formats.length()) {
                val fmt = formats.getJSONObject(i)
                // Invidious: itag is string, Piped: itag may be int
                val itagStr = fmt.optString("itag", "")
                val itagInt = fmt.optInt("itag", -1).toString()
                if (itagStr == target || itagInt == target) {
                    audioUrl = fmt.optString("url", "")
                    if (!audioUrl.isNullOrEmpty()) break
                }
            }
            if (!audioUrl.isNullOrEmpty()) break
        }
        if (audioUrl.isNullOrEmpty()) { lastError = context.getString(R.string.video_extract_no_audio_itag); return null }

        val dir = outputDir(platform)
        val outputFile = File(dir, safeFileName(title) + ".m4a")
        onProgress(0.05f)
        downloadFileGeneric(audioUrl, outputFile, onProgress, startPct = 0.05f, endPct = 0.95f)
        return finalizeResult(outputFile, title, platform, url, durSec)
    }

    /** Try each YouTube proxy instance until one responds.
     *  Handles both Piped API (path without /api/v1 prefix for some calls)
     *  and Invidious API (/api/v1/ prefix). */
    private fun invidiousApi(path: String): JSONObject? {
        val errors = mutableListOf<String>()
        for (baseUrl in YOUTUBE_PROXIES) {
            try {
                // Piped uses /<path>, Invidious uses /api/v1/<path>
                val apiUrl = if (baseUrl.contains("pipedapi")) {
                    "$baseUrl/$path"  // Piped: no /api/v1 prefix
                } else {
                    "$baseUrl/api/v1/$path"  // Invidious
                }
                val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"; connectTimeout = 10_000; readTimeout = 20_000
                    setRequestProperty("User-Agent", CN_UA)
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                val body = if (code in 200..299)
                    conn.inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                else
                    conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                conn.disconnect()
                if (code in 200..299 && body.isNotBlank()) {
                    val json = JSONObject(body)
                    // Piped returns "title" directly; video details are in different format
                    if (json.has("title")) {
                        // If we need adaptiveFormats but don't have them, try Invidious format
                        val needsFormats = path.contains("adaptiveFormats")
                        if (!needsFormats || json.has("adaptiveFormats")) {
                            return json
                        }
                        // Piped doesn't include adaptiveFormats in basic video response.
                        // We need to convert Piped format to look like Invidious format.
                        errors.add(context.getString(R.string.video_extract_piped_needs_second, baseUrl))
                    }
                    errors.add(context.getString(R.string.video_extract_missing_field, baseUrl))
                } else {
                    errors.add(context.getString(R.string.video_extract_http, baseUrl, code))
                }
            } catch (e: UnknownHostException) { errors.add(context.getString(R.string.video_extract_dns_unreachable, baseUrl)) }
            catch (e: SocketTimeoutException) { errors.add(context.getString(R.string.video_extract_timeout, baseUrl)) }
            catch (e: Exception) { errors.add("$baseUrl → ${e.javaClass.simpleName}") }
        }
        val shownNodes = errors.take(4).joinToString("\n") { "• $it" }
        val nodeList = if (errors.size > 4) {
            shownNodes + "\n• " + context.resources.getQuantityString(R.plurals.video_extract_more_nodes, errors.size - 4, errors.size - 4)
        } else {
            shownNodes
        }
        lastError = context.resources.getQuantityString(R.plurals.video_extract_youtube_failed, errors.size, errors.size, nodeList)
        return null
    }

    /** Extract YouTube video ID from URL. */
    private fun extractYoutubeId(url: String): String? {
        // youtu.be/VIDEOID
        Regex("youtu\\.be/([a-zA-Z0-9_-]{11})").find(url)?.let { return it.groupValues[1] }
        // youtube.com/watch?v=VIDEOID
        Regex("v=([a-zA-Z0-9_-]{11})").find(url)?.let { return it.groupValues[1] }
        // youtube.com/embed/VIDEOID
        Regex("embed/([a-zA-Z0-9_-]{11})").find(url)?.let { return it.groupValues[1] }
        // youtube.com/shorts/VIDEOID
        Regex("shorts/([a-zA-Z0-9_-]{11})").find(url)?.let { return it.groupValues[1] }
        return null
    }

    // ═══════════════════════════════════════════════════════
    //  Douyin
    // ═══════════════════════════════════════════════════════

    private fun extractDouyinAudio(
        url: String,
        platform: String,
        onProgress: (Float) -> Unit
    ): ExtractionResult? {
        // Douyin requires signed API requests. Try cobalt as a bridge.
        // If cobalt is unreachable, tell the user.
        return tryCobaltExtract(url, platform, onProgress)
            ?: run {
                // lastError is set by tryCobaltExtract
                null
            }
    }

    /** One-shot cobalt API call as a fallback. */
    private fun tryCobaltExtract(
        videoUrl: String,
        platform: String,
        onProgress: (Float) -> Unit
    ): ExtractionResult? {
        // Single cobalt instance — quick fail if DNS blocked
        try {
            val requestBody = JSONObject().apply {
                put("url", videoUrl); put("isAudioOnly", true)
                put("aFormat", "m4a"); put("filenameStyle", "basic")
            }
            val conn = (URL("https://co.wuk.sh/api/json").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true
                connectTimeout = 15_000; readTimeout = 30_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(requestBody.toString().toByteArray()) }
            val code = conn.responseCode
            val body = if (code in 200..299) conn.inputStream?.bufferedReader()?.use { it.readText() } ?: ""
            else conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
            conn.disconnect()

            if (code !in 200..299) {
                lastError = context.getString(R.string.video_extract_douyin_http, code)
                return null
            }
            val json = JSONObject(body)
            val status = json.optString("status", "")
            if (status == "error") {
                val errCode = json.optJSONObject("error")?.optString("code", "unknown") ?: "unknown"
                lastError = when (errCode) {
                    "error.api.link" -> context.getString(R.string.video_extract_douyin_invalid)
                    "error.api.rate" -> context.getString(R.string.video_extract_douyin_rate)
                    else -> context.getString(R.string.video_extract_douyin_failed, errCode)
                }
                return null
            }
            val dlUrl = json.optString("url", "")
            if (dlUrl.isEmpty()) { lastError = context.getString(R.string.video_extract_no_download_link); return null }

            val fname = json.optString("filename", "audio.m4a")
            val title = parseTitle(fname)
            val dir = outputDir(platform)
            val outputFile = File(dir, safeFileName(title) + ".m4a")

            onProgress(0.1f)
            downloadFileGeneric(dlUrl, outputFile, onProgress, startPct = 0.1f, endPct = 0.95f)
            return finalizeResult(outputFile, title, platform, videoUrl, 0L)
        } catch (e: UnknownHostException) {
            lastError = context.getString(R.string.video_extract_douyin_offshore)
            return null
        } catch (e: SocketTimeoutException) {
            lastError = context.getString(R.string.video_extract_service_timeout)
            return null
        } catch (e: Exception) {
            lastError = "${e.javaClass.simpleName}: ${e.message?.take(120)}"
            return null
        }
    }

    // ═══════════════════════════════════════════════════════
    //  Shared helpers
    // ═══════════════════════════════════════════════════════

    /** Output directory for extracted audio, per-platform. */
    private fun outputDir(platform: String): File {
        val dir = File(context.filesDir, "video_audio/$platform")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeFileName(title: String): String =
        "${System.currentTimeMillis()}" // avoid name collisions
//        title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)

    private fun finalizeResult(
        file: File, title: String, platform: String,
        url: String, durSec: Long
    ): ExtractionResult? {
        if (!file.exists() || file.length() == 0L) {
            lastError = context.getString(R.string.video_extract_file_empty)
            return null
        }
        if (file.length() < 1024) {
            file.delete()
            lastError = context.getString(R.string.video_extract_file_too_small, file.length())
            return null
        }
        val durMs = if (durSec > 0) durSec * 1000 else getAudioDuration(file)
        lastError = null
        return ExtractionResult(
            title = title, platform = platform, sourceUrl = url,
            filePath = file.absolutePath, durationMs = durMs, fileSizeBytes = file.length()
        )
    }

    private fun downloadFileGeneric(
        urlString: String, dest: File,
        onProgress: (Float) -> Unit, startPct: Float = 0f, endPct: Float = 1f
    ) {
        downloadStream(
            urlString, dest,
            mapOf("User-Agent" to CN_UA),
            onProgress, startPct, endPct
        )
    }

    /** 带断点续传与重试的下载。B站/代理 CDN 有时会提前断开连接，直接读写
     *  HttpURLConnection 流会抛 ProtocolException: unexpected end of stream。
     *  这里用 Range 头续传，最多重试 [MAX_DOWNLOAD_ATTEMPTS] 次。 */
    private fun downloadStream(
        urlString: String,
        dest: File,
        headers: Map<String, String>,
        onProgress: (Float) -> Unit,
        startPct: Float,
        endPct: Float,
        attempts: Int = MAX_DOWNLOAD_ATTEMPTS,
        readTimeoutMs: Int = READ_TIMEOUT,
        bounded: Boolean = false
    ) {
        var lastCause: Exception? = null
        var failures = 0
        var range = if (bounded) BiliRange(dest.length()) else null
        while (failures < attempts) {
            val downloaded = if (dest.exists()) dest.length() else 0L
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = CONNECT_TIMEOUT; readTimeout = readTimeoutMs
                instanceFollowRedirects = true
                // 禁用透明 gzip，避免 Content-Length 与实际字节数不一致导致提前断流
                setRequestProperty("Accept-Encoding", "identity")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (range != null) setRequestProperty("Range", range!!.header)
                else if (downloaded > 0L) setRequestProperty("Range", "bytes=$downloaded-")
            }
            try {
                activeConnection = conn
                conn.connect()
                // Check HTTP status BEFORE reading the stream — HttpURLConnection
                // throws a raw FileNotFoundException for 403/404, which surfaced as
                // an unhelpful "FileNotFoundException" to the user.
                val code = conn.responseCode
                // 206 表示服务端接受续传；否则（200）从头重新下载
                val resumed = code == 206 && downloaded > 0L
                if (code !in 200..299) {
                    val msg = httpErrorMessage(code)
                    lastError = msg
                    android.util.Log.e("Extractor", "下载HTTP错误: $code, $msg")
                    throw DownloadHttp(code, msg)
                }
                if (conn.contentType?.startsWith("text/") == true) throw IOException("Expected media")
                val remaining = conn.contentLengthLong
                val chunk = range
                if (chunk != null && code == 206) {
                    chunk.accept(conn.getHeaderField("Content-Range"))
                    if (remaining >= 0 && remaining != chunk.remaining) throw IOException("Invalid media length")
                } else if (chunk != null && (code != 200 || downloaded > 0L)) {
                    throw IOException("Unexpected media response")
                }
                val input = conn.inputStream
                    ?: throw IOException(context.getString(R.string.video_extract_download_stream_empty))
                activeConnection = conn
                try {
                    FileOutputStream(dest, resumed).use { o ->
                        input.use { s ->
                            val buf = ByteArray(65536)
                            var written = 0L
                            var n: Int
                            while (s.read(buf).also { n = it } != -1) {
                                o.write(buf, 0, n)
                                written += n
                                val fullTotal = if (code == 206 && chunk != null) chunk.length + chunk.start else if (resumed) downloaded + remaining else remaining
                                if (fullTotal <= 0L) onProgress(startPct)
                                if (fullTotal > 0L) {
                                    val done = if (resumed) downloaded + written else written
                                    val pct = startPct + (endPct - startPct) * (done.toFloat() / fullTotal)
                                    onProgress(pct.coerceAtMost(endPct))
                                }
                            }
                            if (remaining > 0 && written != remaining) throw IOException("Incomplete media")
                            if (code == 206 && chunk != null) {
                                if (written != chunk.remaining) throw IOException("Truncated media")
                                chunk.advance(written.toInt())
                            }
                        }
                    }
                } finally {
                    activeConnection = null
                    conn.disconnect()
                }
                if (code == 206 && chunk != null && !chunk.done) continue
                return
            } catch (e: IOException) {
                failures++
                if (bounded) range = BiliRange(dest.length())
                lastCause = e
                activeConnection = null
                try { conn.disconnect() } catch (_: Exception) { }
                if (e is DownloadHttp && e.status in 400..499) throw e
            }
        }
        if (lastCause != null) throw lastCause
        throw IOException(context.getString(R.string.video_extract_network_error, ""))
    }

    /** Translate an HTTP status code into a human-readable Chinese message. */
    private fun httpErrorMessage(code: Int): String = when (code) {
        403 -> context.getString(R.string.http_error_403)
        404 -> context.getString(R.string.http_error_404)
        412 -> context.getString(R.string.http_error_412)
        429 -> context.getString(R.string.http_error_429)
        in 500..599 -> context.getString(R.string.http_error_5xx, code)
        else -> context.getString(R.string.http_error_other, code)
    }

    // ── General helpers ──────────────────────────────────

    fun detectPlatform(url: String): String = when {
        BiliLink.recognizes(url) -> "bilibili"
        "youtube.com" in url || "youtu.be" in url -> "youtube"
        "douyin.com" in url || "iesdouyin.com" in url -> "douyin"
        "tiktok.com" in url -> "douyin"
        else -> "other"
    }

    private fun parseTitle(filename: String): String {
        val noExt = filename.substringBeforeLast(".")
        return noExt.replace(Regex("""\s*-\s*(YouTube|Bilibili|TikTok|Douyin|Reddit|Twitter|Instagram|SoundCloud)\s*$""", RegexOption.IGNORE_CASE), "").trim().ifEmpty { noExt }
    }

    private fun hasAudioTrack(file: File): Boolean {
        val extractor = android.media.MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            (0 until extractor.trackCount).any {
                extractor.getTrackFormat(it).getString(android.media.MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
        } catch (_: Exception) { false } finally { extractor.release() }
    }

    private fun getAudioDuration(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try { retriever.release() } catch (_: Exception) { }
        }
    }
}
