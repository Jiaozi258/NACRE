package com.asmrhelper.ui.library

import com.asmrhelper.ui.components.AppAlertDialog as AlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmrhelper.R
import com.asmrhelper.data.music.bilibili.BiliLink
import com.asmrhelper.data.music.bilibili.BiliVideo
import com.asmrhelper.data.music.bilibili.BilibiliMusicSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import com.asmrhelper.player.DownloadState
import com.asmrhelper.player.DownloadStatus
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.ControlWhite
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.SuccessGreen
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary

data class PlatformOption(
    val key: String,      // "bilibili" | "youtube" | "douyin"
    val labelRes: Int     // Localized display name resource
)

private val PLATFORMS = listOf(
    PlatformOption("auto", R.string.download_platform_auto),
    PlatformOption("bilibili", R.string.download_platform_bilibili),
    PlatformOption("youtube", R.string.download_platform_youtube),
    PlatformOption("douyin", R.string.download_platform_douyin),
)

@Composable
fun DownloadDialog(
    initialUrl: String = "",
    previewBili: suspend (String) -> BiliVideo,
    downloadState: DownloadState,
    onStartDownload: (String, String?) -> Unit,   // (url, platform)
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }
    var selectedPlatform by remember(initialUrl) { mutableStateOf("auto") }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(initialUrl) {
        if (url.isEmpty()) {
            val clip = clipboardManager.getText()?.text.orEmpty()
            if (clip.startsWith("http") || BiliLink.recognizes(clip)) url = clip
        }
    }

    val bili = selectedPlatform == "bilibili" || selectedPlatform == "auto" && BiliLink.recognizes(url)
    var video by remember(url, bili) { mutableStateOf<BiliVideo?>(null) }
    var error by remember(url, bili) { mutableStateOf<String?>(null) }
    var choosing by remember(url, bili) { mutableStateOf(false) }
    val loading = bili && url.isNotBlank() && video == null && error == null
    val canStart = url.isNotBlank() && !loading
    val downloading = downloadState.isDownloading
    val invalidResponse = stringResource(R.string.bili_bad_data)
    LaunchedEffect(url, bili, downloading) {
        if (!loading || downloading) return@LaunchedEffect
        delay(550)
        try { video = previewBili(url.trim()) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: BilibiliMusicSource.Failure) { error = e.message }
        catch (_: Exception) { error = invalidResponse }
    }
    fun start() {
        onStartDownload(video?.link ?: url.trim(), selectedPlatform.takeUnless { it == "auto" })
    }
    if (choosing) video?.let { current ->
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.bili_part), color = TextPrimary) },
            text = {
                val list = androidx.compose.foundation.lazy.rememberLazyListState(
                    current.parts.indexOf(current.selected).coerceAtLeast(0))
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), state = list) {
                    items(current.parts) { part ->
                        Text("P" + part.number + " · " + part.title,
                            Modifier.fillMaxWidth().clickable {
                                video = current.copy(selected = part)
                                choosing = false
                            }.padding(vertical = 12.dp),
                            color = if (part == current.selected) LocalAccentColor.current else TextPrimary)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) {
                Text(stringResource(R.string.common_close), color = LocalAccentColor.current)
            } },
            containerColor = DarkSurface
        )
    }

    AlertDialog(
        onDismissRequest = { if (!downloadState.isDownloading) onDismiss() },
        title = {
            Column {
                Text(
                    text = if (downloadState.isDownloading) stringResource(R.string.download_extracting) else stringResource(R.string.library_extract_video_audio),
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(10.dp))

                // ── Platform selector ──
                if (!downloadState.isDownloading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PLATFORMS.forEach { platform ->
                            val isSelected = selectedPlatform == platform.key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) LocalAccentColor.current.copy(alpha = 0.2f)
                                        else DarkSurfaceVariant
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) LocalAccentColor.current else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedPlatform = platform.key }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(platform.labelRes),
                                    color = if (isSelected) LocalAccentColor.current else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // URL input (hidden during download)
                if (!downloadState.isDownloading && downloadState.status != DownloadStatus.SUCCESS) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (url.isEmpty()) {
                            Text(
                                stringResource(R.string.download_url_hint),
                                color = TextHint,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = url,
                            onValueChange = { url = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                            singleLine = true
                        )
                    }
                }

                if (!downloadState.isDownloading && bili) {
                    Spacer(Modifier.height(10.dp))
                    if (loading) Text(stringResource(R.string.bili_loading), color = TextSecondary, fontSize = 13.sp)
                    if (downloadState.status != DownloadStatus.FAILED) error?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
                    video?.let { current ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (current.cover.isNotBlank()) AsyncImage(current.cover, null,
                                Modifier.size(72.dp, 48.dp).clip(RoundedCornerShape(6.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            val part = current.selected
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text(current.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    color = TextPrimary, fontSize = 14.sp)
                                Text("P" + part.number + " · " + "%d:%02d".format(part.seconds / 60, part.seconds % 60) +
                                    "  " + part.title, color = TextSecondary, fontSize = 12.sp, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (current.parts.size > 1) TextButton(onClick = { choosing = true }) {
                            Text(stringResource(R.string.bili_part) + " (" + current.parts.size + ")", color = LocalAccentColor.current)
                        }
                    }
                }

                // Status / error / progress
                if (downloadState.status != DownloadStatus.IDLE) {
                    Spacer(Modifier.height(12.dp))
                    val isSuccess = downloadState.status == DownloadStatus.SUCCESS
                    val isError = downloadState.status == DownloadStatus.FAILED
                    Text(
                        text = when (downloadState.status) {
                            DownloadStatus.REQUESTING -> stringResource(R.string.download_status_requesting)
                            DownloadStatus.DOWNLOADING ->
                                if (downloadState.progress > 0f) stringResource(R.string.download_status_downloading, "${(downloadState.progress * 100).toInt()}%")
                                else stringResource(R.string.download_status_fetching)
                            DownloadStatus.SAVING -> stringResource(R.string.download_status_saving)
                            DownloadStatus.SUCCESS -> stringResource(R.string.download_status_success)
                            DownloadStatus.FAILED -> stringResource(R.string.download_status_failed, downloadState.errorDetail)
                            DownloadStatus.IDLE -> ""
                        },
                        color = when {
                            isSuccess -> SuccessGreen
                            isError -> ErrorRed
                            else -> LocalAccentColor.current
                        },
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (downloadState.isDownloading || downloadState.progress > 0f) {
                    if (downloadState.progress in 0.01f..0.99f) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { downloadState.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = LocalAccentColor.current,
                            trackColor = DarkSurfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                downloadState.isDownloading -> {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.common_cancel), color = ErrorRed)
                    }
                }
                downloadState.status == DownloadStatus.SUCCESS -> {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.common_done), color = SuccessGreen)
                    }
                }
                else -> TextButton(onClick = ::start, enabled = canStart) {
                    Text(stringResource(if (downloadState.status == DownloadStatus.FAILED)
                        R.string.common_retry else R.string.download_extract_action),
                        color = if (canStart) LocalAccentColor.current else TextHint)
                }
            }
        },
        dismissButton = {
            if (!downloadState.isDownloading && downloadState.status != DownloadStatus.SUCCESS) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_cancel), color = TextSecondary)
                }
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}
