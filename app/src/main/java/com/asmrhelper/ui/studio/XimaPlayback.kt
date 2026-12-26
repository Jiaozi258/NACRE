package com.asmrhelper.ui.studio

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.*
import androidx.compose.runtime.*
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.domain.model.LoopMode
import com.asmrhelper.domain.model.PlayerState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

// Use only the current public page and its standard audio controls. No native JS bridge.
private fun observeAudio(resume: Int) = """
    (function(){
      var a = Array.from(document.querySelectorAll('audio')).find(x => !x.paused) || document.querySelector('audio');
      var info = {url:location.href,title:document.title.slice(0,140)};
      if (!a || !isFinite(a.duration) || a.duration <= 0) return info;
      var t = $resume;
      if (t > 0 && !a.ended && a.duration > t && a.seekable.length &&
          a.seekable.start(0) <= t && a.seekable.end(a.seekable.length-1) >= t) {
        try { a.currentTime = t; info.requested = true; } catch(e) {}
      }
      info.rate = a.playbackRate;
      info.duration = Math.floor(a.duration);
      info.time = Math.floor(a.currentTime);
      info.playing = !a.paused && !a.ended;
      info.ended = a.ended;
      return info;
    })()
""".trimIndent()


// The application player owns the page while listening. No Activity or Compose view is retained.
internal class XimaPlayback(
    private val context: Context, private val scope: CoroutineScope, private val takeControls: () -> Unit
) {
    private val prefs = context.getSharedPreferences("xima_shelf", Context.MODE_PRIVATE)
    var shelf by mutableStateOf(XimaBook.decode(prefs.getString("books","[]") ?: "[]"))
        private set
    var pinned by mutableStateOf(prefs.getStringSet("pinned", emptySet()).orEmpty().toSet())
        private set
    val session = MutableStateFlow<PlayerState?>(null)
    var quickStart: XimaId? = null
    var openRequested by mutableStateOf(false)
    var rate = 1f
        private set
    var root by mutableStateOf<XimaId?>(null)
        private set
    var reader by mutableStateOf<BookPage?>(null)
        private set
    private var job: Job? = null
    private var flush: Job? = null
    private var attached = false

    fun save(items: List<XimaBook>, now: Boolean = true) {
        shelf = items
        if (now) persist()
        else if (flush?.isActive != true) flush = scope.launch { delay(4000); persist() }
    }

    fun persist() {
        prefs.edit().putString("books", JSONArray(shelf.map { it.json() }).toString()).apply()
    }

    fun pin(id: XimaId) {
        pinned = if (id.key in pinned) pinned - id.key else pinned + id.key
        prefs.edit().putStringSet("pinned",pinned).apply()
    }

    fun remove(id: XimaId) {
        if (root == id) release()
        if (id.key in pinned) pin(id)
        save(shelf.filterNot { it.root == id })
    }

    fun open(book: XimaBook): BookPage {
        attached = true
        if (root == book.root) reader?.let {
            if (quickStart == book.root) it.startRequested = true
            quickStart = null
            return it
        }
        release()
        root = book.root
        val page = BookPage(context,book)
        page.startRequested = quickStart == book.root
        quickStart = null
        reader = page
        job = scope.launch {
            while (isActive) {
                sample()
                delay(when {
                    session.value?.isPlaying == true -> 950L
                    !attached -> 4000L
                    else -> 650L
                })
            }
        }
        return page
    }

    fun detach(page: BookPage) {
        if (page !== reader) return
        page.startRequested = false
        page.marking = false
        attached = false
        sample()
        persist()
        scope.launch {
            delay(1200)
            if (!attached && reader === page && session.value == null) release()
        }
    }

    fun relinquish() {
        reader?.startRequested = false
        if (session.value == null) return
        reader?.apply { suppressed = true; command("a.pause()") }
        session.value = null
        persist()
        if (!attached) release()
    }

    fun release() {
        job?.cancel()
        val old = reader
        reader = null
        root = null
        session.value = null
        if (old != null) {
            old.browser.stopLoading()
            old.browser.loadUrl("about:blank")
            (old.browser.parent as? android.view.ViewGroup)?.removeView(old.browser)
            old.browser.destroy()
            persist()
        }
    }

    fun play() {
        reader?.apply {
            suppressed = false
            startRequested = false
            // Only an explicit user action can request play. Respect a rejected browser promise.
            command("if(a.ended) a.currentTime=0; a.play().catch(()=>{})")
            sample()
        }
    }
    fun pause() {
        reader?.startRequested = false
        reader?.command("a.pause()")
        sample()
        persist()
    }
    fun seek(ms: Long) {
        val page = reader ?: return
        val value = ms.coerceIn(0, page.duration * 1000L)
        page.pending = 0
        page.command("a.currentTime=" + value / 1000.0)
        sample()
    }
    fun skip(delta: Long) {
        val page = reader ?: return
        seek(bookSeek(page.position * 1000L,delta,page.duration * 1000L))
    }

    private fun sample() {
        val view = reader ?: return
        val book = shelf.firstOrNull { it.root == root } ?: return
        val target = view.browser.url?.let { XimaId.parse(it) }
        view.supported = target != null && (target == book.root || book.root.album && !target.album)
        if (view.loading || view.failed || !view.supported || target == null) {
            if (session.value?.isPlaying == true) session.value = session.value?.copy(isPlaying = false)
            return
        }
        if (view.page != target) {
            view.page = target
            view.pending = book.savedPosition(target)
            view.attempts = 0
            view.readable = false
            view.position = 0
            view.duration = 0
        }
        view.browser.evaluateJavascript(observeAudio(if (view.attempts >= 2) 0 else view.pending)) { raw ->
            if (reader !== view || view.loading || view.browser.url?.let { XimaId.parse(it) } != target) return@evaluateJavascript
            val data = runCatching { JSONObject(raw) }.getOrNull() ?: return@evaluateJavascript
            if (XimaId.parse(data.optString("url")) != target) return@evaluateJavascript
            var entry = shelf.firstOrNull { it.root == root } ?: return@evaluateJavascript
            view.name = data.optString("title").substringBefore("_").trim().takeUnless {
                it == "喜马拉雅" || it.contains("页面加载") || it.contains("访问验证")
            }.orEmpty()
            if (target == entry.root && view.name.isNotBlank() &&
                entry.title in listOf("Album ", "Sound ", "专辑 ", "单集 ").map { it + target.id })
                entry = entry.copy(title = view.name)
            view.readable = data.has("time") && data.optInt("duration") > 0
            if (view.readable) {
                val time = data.optInt("time")
                val length = data.optInt("duration")
                view.duration = length
                view.position = time
                if (data.optBoolean("requested")) view.attempts++
                if (view.pending >= length || kotlin.math.abs(time - view.pending) <= 2) view.pending = 0
                val playing = data.optBoolean("playing")
                if (playing) view.startRequested = false
                if (!playing) view.suppressed = false
                if (view.startRequested && !data.optBoolean("ended") && (view.pending == 0 || view.attempts >= 2)) play()
                if (playing && view.suppressed) { view.command("a.pause()"); return@evaluateJavascript }
                if (view.pending == 0 && (playing || time > 0 || data.optBoolean("ended")) && !view.marking &&
                    !(entry.manual && !playing))
                    entry = entry.record(target,view.name,if (data.optBoolean("ended")) length else time,length,false)
                if (playing || session.value != null) {
                    val start = session.value == null
                    rate = data.optDouble("rate",1.0).toFloat().coerceIn(.25f,4f)
                    val audio = Audio(title = entry.title, artist = view.name.takeIf { it != entry.title && it.isNotBlank() }
                        ?: "喜马拉雅", filePath = "", durationMs = length * 1000L, sourceId = "xima", addedAt = 0)
                    session.value = PlayerState(isPlaying = playing, currentAudio = audio, progressMs = time * 1000L,
                        durationMs = audio.durationMs, loopMode = LoopMode.NONE)
                    if (start) takeControls()
                }
            } else if (session.value?.isPlaying == true) session.value = session.value?.copy(isPlaying = false)
            if (entry != shelf.firstOrNull { it.root == root }) save(shelf.putBook(entry), !data.optBoolean("playing"))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
internal class BookPage(context: Context, book: XimaBook) {
    var page by mutableStateOf(book.chapter)
    var name = ""
    var pending by mutableIntStateOf(resumePoint(book.seconds,book.length))
    var attempts = 0
    var readable by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var supported by mutableStateOf(true)
    var loading by mutableStateOf(true)
    var marking by mutableStateOf(false)
    var position by mutableIntStateOf(0)
    var duration by mutableIntStateOf(0)
    var startRequested = false
    var suppressed = false
    val browser = WebView(context.applicationContext).apply {
            settings.apply {
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                mediaPlaybackRequiresUserGesture = true
                domStorageEnabled = true
                javaScriptEnabled = true
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val target = request.url.toString().toHttpUrlOrNull() ?: return true
                    return !XimaId.allowed(target)
                }
                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    loading = true
                    readable = false
                    failed = false
                    name = ""
                    attempts = 0
                }
                override fun onPageFinished(view: WebView, url: String) { loading = false }
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) { failed = true; loading = false }
                }
                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                    if (request.isForMainFrame) { failed = true; loading = false }
                }
            }
        }

    init { browser.loadUrl(page.url) }

    fun command(action: String) {
        if (browser.url?.let { XimaId.parse(it) } != page) return
        browser.evaluateJavascript("(function(){var a=Array.from(document.querySelectorAll('audio')).find(x=>!x.paused)||document.querySelector('audio');if(a){$action}})()",null)
    }
}
