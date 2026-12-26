package com.asmrhelper.ui.studio

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.asmrhelper.ui.components.AppAlertDialog
import com.asmrhelper.ui.components.AppField
import com.asmrhelper.ui.theme.*

@Composable
internal fun ColumnScope.XimaReader(book: XimaBook, studio: Studio, back: () -> Unit) {
    val engine = studio.player.books
    val context = LocalContext.current
    val session by engine.session.collectAsState()
    DisposableEffect(engine, book.root) {
        val instance = engine.open(book)
        onDispose { engine.detach(instance) }
    }
    val pageView = engine.reader?.takeIf { engine.root == book.root } ?: return
    val browser = pageView.browser
    val page = pageView.page
    val loading = pageView.loading
    val failed = pageView.failed
    val pending = pageView.pending
    val supported = pageView.supported
    val readable = pageView.readable
    val playing = session?.isPlaying == true
    val caption = when {
        failed -> tr("加载失败，请重试或在官方应用打开。","Could not load. Retry or open externally.")
        loading -> tr("正在打开喜马拉雅…","Opening Ximalaya…")
        !supported -> tr("当前页面不属于这本书，已暂停记录。","Outside this book. Saving paused.")
        pending > 0 -> tr("上次停在 ","Saved at ") + ximaTime(pending) +
            tr("，若未自动跳转请手动定位。"," · Seek manually if needed.")
        readable -> (if (playing) tr("播放中","Playing") else tr("已暂停","Paused")) +
            "    " + ximaTime(pageView.position) + " / " + ximaTime(pageView.duration)
        else -> tr("网页未提供播放时间，可手动标记。","No playback time available. Add a bookmark manually.")
    }
    Text(caption, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = TextSecondary, fontSize = 13.sp)
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = LocalAccentColor.current)
    if (readable && supported && !failed && !loading) {
        var drag by remember(page) { mutableStateOf<Float?>(null) }
        val length = pageView.duration.coerceAtLeast(1)
        com.asmrhelper.ui.components.AppSlider(
            value = drag ?: (pageView.position.toFloat() / length).coerceIn(0f,1f),
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { engine.seek((it * length * 1000L).toLong()) }
                drag = null
            }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), scrubbing = drag != null
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { engine.skip(-15000) }) { Text("−15 s") }
            TextButton(onClick = { if (playing) engine.pause() else engine.play() }) {
                Text(if (playing) tr("暂停","Pause") else tr("播放","Play"))
            }
            TextButton(onClick = { engine.skip(15000) }) { Text("+15 s") }
        }
    }
    AndroidView(factory = {
        (browser.parent as? android.view.ViewGroup)?.removeView(browser)
        browser
    }, modifier = Modifier.fillMaxWidth().weight(1f))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        if (failed || !supported) TextButton(onClick = { pageView.failed = false; browser.loadUrl(page.url) }) { Text(tr("重试","Retry")) }
        else if (book.root.album) TextButton(onClick = {
            browser.loadUrl(if (page == book.root) book.chapter.url else book.root.url)
        }) { Text(if (page == book.root && book.chapter != book.root) tr("续听","Resume") else tr("目录","Album")) }
        TextButton(enabled = !loading && supported && !failed, onClick = { pageView.marking = true }) { Text(tr("标记时间","Mark")) }
        TextButton(onClick = {
            engine.pause()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(page.url))
            if (runCatching { context.startActivity(intent) }.isSuccess) back() else pageView.failed = true
        }) { Text(tr("外部打开","Open externally")) }
    }
    if (pageView.marking) {
        var value by remember { mutableStateOf(ximaTime(book.savedPosition(page))) }
        val seconds = parseXimaTime(value)
        val length = if (page == book.chapter) book.length else 0
        val valid = seconds != null && (length == 0 || seconds <= length)
        AppAlertDialog(onDismissRequest = { pageView.marking = false },
            title = { Text(tr("手动标记进度","Bookmark position")) },
            text = {
                Column {
                    AppField(value, { value = it.take(12) }, label = { Text(tr("分:秒 或 时:分:秒","mm:ss or hh:mm:ss")) }, singleLine = true)
                    if (!valid) Text(tr("请检查时间范围和格式","Check the time and format"), color = ErrorRed)
                }
            },
            confirmButton = { TextButton(enabled = valid, onClick = {
                if (seconds != null) {
                    engine.save(engine.shelf.putBook(book.record(page, pageView.name, seconds, length, true)))
                    pageView.pending = seconds
                    pageView.attempts = 0
                    if (readable) engine.seek(seconds * 1000L)
                    pageView.marking = false
                }
            }) { Text(tr("保存","Save")) } },
            dismissButton = { TextButton(onClick = { pageView.marking = false }) { Text(tr("取消","Cancel")) } })
    }
}
