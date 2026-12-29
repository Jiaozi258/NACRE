package com.asmrhelper.ui.studio
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.asmrhelper.ui.components.AppAlertDialog
import com.asmrhelper.ui.components.AppField
import com.asmrhelper.ui.theme.*
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val redirectClient by lazy {
    OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(7, TimeUnit.SECONDS).build()
}

private suspend fun resolveBook(text: String): XimaId? = withContext(Dispatchers.IO) {
    var url = XimaId.link(text) ?: return@withContext null
    repeat(4) {
        ensureActive()
        XimaId.parse(url.toString())?.let { return@withContext it }
        val dest = redirectClient.newCall(Request.Builder().url(url).build()).execute().use {
            if (it.code !in 300..399) return@withContext null
            it.header("Location")?.let { value -> url.resolve(value) }
        } ?: return@withContext null
        url = XimaId.link(dest.toString()) ?: return@withContext null
    }
    XimaId.parse(url.toString())
}

@Composable
internal fun XimaShelf(s: Studio) {
    val engine = s.player.books
    val shelf = engine.shelf
    val session by engine.session.collectAsState()
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<XimaBook?>(null) }
    var opened by remember { mutableStateOf<XimaId?>(null) }
    var importing by remember { mutableStateOf(false) }
    var removal by remember { mutableStateOf<XimaBook?>(null) }
    var draft by remember { mutableStateOf("") }
    var duplicate by remember { mutableStateOf(false) }
    LaunchedEffect(engine.openRequested) {
        if (engine.openRequested) {
            opened = engine.root
            engine.openRequested = false
        }
    }
    fun back() {
        if (opened != null) opened = null else s.panel = null
    }
    LaunchedEffect(s.bookShare) {
        if (s.bookShare.isNotBlank()) {
            editing = null
            draft = s.bookShare
            s.bookShare = ""
            importing = true
            removal = null
            opened = null
        }
    }
    Dialog(onDismissRequest = ::back, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        EditorWindow()
        Column(Modifier.fillMaxSize().pageBackground().safeDrawingPadding().imePadding()) {
            val current = shelf.firstOrNull { it.root == opened }
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = ::back) {
                    Icon(if (current == null) Icons.Filled.Close else Icons.Filled.ChevronLeft,
                        tr("返回","Back"), tint = TextPrimary)
                }
                Text(current?.title ?: Panel.BOOKS.title(), Modifier.weight(1f), fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (current == null) TextButton(onClick = { draft = ""; importing = true }) {
                    Text(tr("＋ 导入","＋ Import"), color = LocalAccentColor.current)
                }
            }
            if (current != null) {
                key(current.root) {
                    XimaReader(current, s, ::back)
                }
            } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Hint(if (duplicate) tr("已在书架中，保留上次进度。","Already saved. Your place is preserved.")
                        else tr("支持喜马拉雅专辑、单集和分享短链。播放范围由官方页面决定。","Import album, episode or share links. Playback follows availability on Ximalaya."))
                }
                if (shelf.isNotEmpty()) item {
                    AppField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text(tr("搜索书名、章节或编号","Search titles, chapters or IDs")) })
                }
                val visible = shelf.visibleBooks(query, engine.pinned)
                if (shelf.isNotEmpty() && visible.isEmpty()) item {
                    Hint(tr("没有匹配的听书记录","No matching books"))
                }
                if (shelf.isEmpty()) item {
                    Column(Modifier.fillMaxWidth().padding(top = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Headphones, null, Modifier.size(52.dp), tint = LocalAccentColor.current)
                        Spacer(Modifier.height(16.dp))
                        Text(tr("从一本书开始","Start your shelf"), color = TextPrimary, fontSize = 19.sp)
                        TextButton(onClick = { draft = ""; importing = true }) {
                            Text(tr("粘贴链接，或从喜马拉雅分享到这里","Paste a link or share from Ximalaya"), color = LocalAccentColor.current)
                        }
                    }
                }
                items(visible, key = { it.root.key }) { book ->
                    Row(Modifier.fillMaxWidth().panel().clickable {
                        duplicate = false
                        opened = book.root
                    }.padding(start = 14.dp, top = 15.dp, bottom = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp, 58.dp).background(LocalAccentColor.current.copy(.13f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(if (book.root.album) Icons.AutoMirrored.Filled.LibraryBooks else Icons.Filled.Headphones, null, tint = LocalAccentColor.current)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            if (book.root.key in engine.pinned) Text(tr("置顶","Pinned"), color = LocalAccentColor.current, fontSize = 11.sp)
                            Text(book.title, color = TextPrimary, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (book.chapter != book.root) Text(book.chapterName.ifBlank { book.chapter.id },
                                color = TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val caption = when {
                                engine.root == book.root && session?.isPlaying == true -> tr("正在播放","Playing")
                                book.length > 0 && book.seconds >= book.length -> tr("已听完","Finished")
                                book.manual -> tr("手动标记","Bookmark")
                                book.seconds > 0 -> tr("续听","Resume")
                                book.root.album -> tr("专辑","Album")
                                else -> tr("单集","Episode")
                            }
                            Text(caption + if (book.seconds > 0) "  " + ximaTime(book.seconds) else "",
                                color = LocalAccentColor.current, fontSize = 13.sp)
                            if (book.length > 0) LinearProgressIndicator(progress = { book.seconds.toFloat() / book.length },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp), color = LocalAccentColor.current)
                        }
                        Column {
                            if (engine.root == book.root && session != null) {
                                val playing = session?.isPlaying == true
                                IconButton(onClick = { if (playing) engine.pause() else engine.play() }) {
                                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        if (playing) tr("暂停","Pause") else tr("续听","Resume"), tint = LocalAccentColor.current)
                                }
                            }
                            if ((engine.root != book.root || session == null) && !book.chapter.album) {
                                IconButton(onClick = {
                                    engine.quickStart = book.root
                                    opened = book.root
                                }) {
                                    Icon(Icons.Filled.PlayArrow, tr("快速续听","Resume"), tint = LocalAccentColor.current)
                                }
                            }
                            IconButton(onClick = { editing = book }) {
                                Icon(Icons.Filled.MoreHoriz, tr("管理","Manage"), tint = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
        val albumLabel = tr("专辑", "Album")
        val soundLabel = tr("单集", "Sound")
        if (importing) key(draft) {
            ImportBook(draft, { importing = false }) { id, name ->
                val previous = shelf.find { it.root == id }
                duplicate = previous != null
                val entry = previous ?: XimaBook(id, name.ifBlank {
                    (if (id.album) albumLabel else soundLabel) + " " + id.id
                })
                engine.save(engine.shelf.putBook(entry))
                query = ""
                importing = false
            }
        }
        editing?.let { book ->
            var title by remember(book.root) { mutableStateOf(book.title) }
            val pinned = book.root.key in engine.pinned
            AppAlertDialog(onDismissRequest = { editing = null }, scroll = true,
                title = { Text(tr("管理听书","Manage book")) },
                text = {
                    Column {
                        AppField(title, { title = it.take(140) }, Modifier.fillMaxWidth(),
                            singleLine = true, label = { Text(tr("名称","Title")) })
                        TextButton(onClick = { engine.pin(book.root); editing = null }) {
                            Text(if (pinned) tr("取消置顶","Unpin") else tr("置顶","Pin"))
                        }
                        if (engine.root == book.root && session != null) TextButton(onClick = {
                            engine.release()
                            editing = null
                        }) { Text(tr("结束听书","Stop listening")) }
                        TextButton(onClick = { editing = null; removal = book }) {
                            Text(tr("移出书架","Remove"), color = ErrorRed)
                        }
                    }
                },
                confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = {
                    engine.save(engine.shelf.map { if (it.root == book.root) it.copy(title = title.trim()) else it })
                    editing = null
                }) { Text(tr("保存","Save")) } },
                dismissButton = { TextButton(onClick = { editing = null }) { Text(tr("取消","Cancel")) } })
        }
        removal?.let { book ->
            AppAlertDialog(onDismissRequest = { removal = null }, title = { Text(tr("移出书架？","Remove from shelf?")) },
                text = { Text(book.title + tr(" 的本地进度也会删除。"," and its saved position will be removed.")) },
                confirmButton = { TextButton(onClick = {
                    engine.remove(book.root)
                    duplicate = false
                    removal = null
                }) { Text(tr("移除","Remove"), color = ErrorRed) } },
                dismissButton = { TextButton(onClick = { removal = null }) { Text(tr("取消","Cancel")) } })
        }
    }
}

@Composable
private fun ImportBook(initial: String, cancel: () -> Unit, accept: (XimaId, String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    var title by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AppAlertDialog(onDismissRequest = cancel, scroll = true, title = { Text(tr("导入喜马拉雅","Add from Ximalaya")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppField(text, { text = it.take(8192); error = false }, Modifier.fillMaxWidth(), enabled = !busy,
                    label = { Text(tr("分享文字或网址","Link or shared text")) }, maxLines = 4)
                AppField(title, { title = it.take(100) }, Modifier.fillMaxWidth(), enabled = !busy,
                    label = { Text(tr("名称（选填）","Title (optional)")) }, singleLine = true)
                if (error) Text(tr("未能解析，请粘贴喜马拉雅专辑或单集的完整链接。","Use a full Ximalaya album or episode URL."), color = ErrorRed)
            }
        }, confirmButton = {
            TextButton(enabled = !busy && text.isNotBlank(), onClick = {
                busy = true
                scope.launch {
                    val id = try { resolveBook(text) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                    busy = false
                    if (id == null) error = true else {
                        val shared = text.substringBefore("http", "").trim().trim('【','】','《','》').take(100)
                        accept(id, title.trim().ifEmpty { shared })
                    }
                }
            }) { Text(if (busy) tr("正在解析…","Checking…") else tr("加入书架","Add")) }
        }, dismissButton = { TextButton(onClick = cancel) { Text(tr("取消","Cancel")) } })
}
