package com.asmrhelper.ui.playlist

import androidx.compose.animation.core.tween
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppAlertDialog as AlertDialog
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppCard as Card
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.asmrhelper.R
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.domain.model.Playlist
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.ControlWhite
import com.asmrhelper.ui.theme.DarkBackground
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary

@Composable
fun PlaylistScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onPlayAudio: (Audio, List<Audio>) -> Unit = { _, _ -> },
    onPlayAll: (List<Audio>) -> Unit = {},
    viewModel: PlaylistViewModel = hiltViewModel()
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistId.collectAsStateWithLifecycle()
    val selectedPlaylistAudios by viewModel.selectedPlaylistAudios.collectAsStateWithLifecycle()
    val allAudio by viewModel.allAudio.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Collect import/export results
    LaunchedEffect(Unit) {
        viewModel.exportResult.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    // File picker for import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val jsonStr = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openInputStream(it)).bufferedReader().use { reader -> reader.readText() }
                    }
                    viewModel.importPlaylistFromJson(jsonStr)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Toast.makeText(context, context.getString(R.string.playlist_import_failed, e.message), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /* ──── Dialog state ──── */
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddAudioDialog by remember { mutableStateOf(false) }

    var newPlaylistName by remember { mutableStateOf("") }
    var renameText by remember { mutableStateOf("") }
    var targetPlaylistId by remember { mutableStateOf<Long?>(null) }
    var targetPlaylistForAdd by remember { mutableStateOf<Long?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pageBackground()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            /* ──── Top bar ──── */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                        tint = TextPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.playlist_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                // Import button
                IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }) {
                    Icon(
                        imageVector = Icons.Filled.FileOpen,
                        contentDescription = stringResource(R.string.playlist_import),
                        tint = LocalAccentColor.current
                    )
                }
            }

            /* ──── Empty or list ──── */
            if (playlists.isEmpty()) {
                EmptyPlaylistMessage()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            isExpanded = selectedPlaylistId == playlist.id,
                            audios = selectedPlaylistAudios,
                            onToggleExpand = { viewModel.selectPlaylist(playlist.id) },
                            onRenameRequest = {
                                targetPlaylistId = playlist.id
                                renameText = playlist.name
                                showRenameDialog = true
                            },
                            onDeleteRequest = {
                                targetPlaylistId = playlist.id
                                showDeleteDialog = true
                            },
                            onAddAudioRequest = {
                                targetPlaylistForAdd = playlist.id
                                showAddAudioDialog = true
                            },
                            onRemoveAudio = { audioId ->
                                viewModel.removeAudioFromPlaylist(playlist.id, audioId)
                            },
                            onPlayAudio = onPlayAudio,
                            onExport = {
                                scope.launch {
                                    val json = viewModel.getExportJson(playlist.id) ?: return@launch
                                    runCatching {
                                        // 清理非法文件名字符，避免含路径分隔符导致写入失败/越界。
                                        val safeName = playlist.name
                                            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                                            .trim().ifBlank { "playlist" }
                                        val file = File(context.cacheDir, "$safeName.json")
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { file.writeText(json) }
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.playlist_export_chooser)))
                                    }.onFailure {
                                        Toast.makeText(context, context.getString(R.string.playlist_export_failed), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onPlayAll = {
                                if (selectedPlaylistAudios.isNotEmpty()) {
                                    onPlayAll(selectedPlaylistAudios)
                                }
                            }
                        )
                    }
                }
            }
        }

        /* ──── FAB ──── */
        FloatingActionButton(
            onClick = {
                newPlaylistName = ""
                showCreateDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = LocalAccentColor.current,
            contentColor = ControlWhite,
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.playlist_create)
            )
        }
    }

    /* ════════════════════════════════════════════
       Dialogs
       ════════════════════════════════════════════ */

    // ── Create playlist ──
    if (showCreateDialog) {
        RenameOrCreateDialog(
            title = stringResource(R.string.playlist_create_title),
            initialText = newPlaylistName,
            onTextChange = { newPlaylistName = it },
            onConfirm = {
                val name = newPlaylistName.trim()
                if (name.isNotEmpty()) {
                    viewModel.createPlaylist(name)
                    showCreateDialog = false
                    newPlaylistName = ""
                }
            },
            onDismiss = { showCreateDialog = false },
            confirmLabel = stringResource(R.string.common_create)
        )
    }

    // ── Rename playlist ──
    if (showRenameDialog) {
        RenameOrCreateDialog(
            title = stringResource(R.string.playlist_rename_title),
            initialText = renameText,
            onTextChange = { renameText = it },
            onConfirm = {
                val name = renameText.trim()
                if (name.isNotEmpty()) {
                    targetPlaylistId?.let { viewModel.renamePlaylist(it, name) }
                    showRenameDialog = false
                    renameText = ""
                    targetPlaylistId = null
                }
            },
            onDismiss = {
                showRenameDialog = false
                renameText = ""
                targetPlaylistId = null
            },
            confirmLabel = stringResource(R.string.common_rename)
        )
    }

    // ── Delete confirmation ──
    if (showDeleteDialog) {
        AlertDialog(
            scroll = true,
            onDismissRequest = {
                showDeleteDialog = false
                targetPlaylistId = null
            },
            title = {
                Text(
                    text = stringResource(R.string.playlist_delete_title),
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.playlist_delete_confirm),
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    targetPlaylistId?.let { viewModel.deletePlaylist(it) }
                    showDeleteDialog = false
                    targetPlaylistId = null
                }) {
                    Text(stringResource(R.string.common_delete), color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    targetPlaylistId = null
                }) {
                    Text(stringResource(R.string.common_cancel), color = TextSecondary)
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── Add audio picker ──
    if (showAddAudioDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddAudioDialog = false
                targetPlaylistForAdd = null
            },
            title = {
                Text(
                    text = stringResource(R.string.playlist_add_audio),
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                if (allAudio.isEmpty()) {
                    Text(
                        text = stringResource(R.string.playlist_no_audio),
                        color = TextHint,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp)
                    ) {
                        items(allAudio, key = { it.id }) { audio ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        targetPlaylistForAdd?.let { pid ->
                                            viewModel.addAudioToPlaylist(pid, audio.id)
                                            Toast.makeText(context, context.getString(R.string.playlist_added, audio.title), Toast.LENGTH_SHORT).show()
                                        }
                                        showAddAudioDialog = false
                                        targetPlaylistForAdd = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = LocalAccentColor.current,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = audio.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (audio.artist.isNotEmpty()) {
                                        Text(
                                            text = audio.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    showAddAudioDialog = false
                    targetPlaylistForAdd = null
                }) {
                    Text(stringResource(R.string.common_cancel), color = TextSecondary)
                }
            },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

/* ═══════════════════════════════════════════════
   Sub-composables
   ═══════════════════════════════════════════════ */

@Composable
private fun EmptyPlaylistMessage() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.playlist_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = TextHint
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: Playlist,
    isExpanded: Boolean,
    audios: List<Audio>,
    onToggleExpand: () -> Unit,
    onRenameRequest: () -> Unit,
    onDeleteRequest: () -> Unit,
    onAddAudioRequest: () -> Unit,
    onRemoveAudio: (Long) -> Unit,
    onPlayAudio: (Audio, List<Audio>) -> Unit = { _, _ -> },
    onExport: () -> Unit = {},
    onPlayAll: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (LowMotion) Modifier else if (Illustrated) Modifier.animateContentSize(tween(Style.duration)) else Modifier.animateContentSize()),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            /* ── Header row ── */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = androidx.compose.ui.res.pluralStringResource(R.plurals.playlist_audio_count, playlist.audioCount, playlist.audioCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                IconButton(onClick = onRenameRequest) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.common_rename),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = onExport) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.common_export),
                        tint = LocalAccentColor.current,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = onDeleteRequest) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.common_delete),
                        tint = ErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            /* ── Expanded audio list ── */
            AnimatedVisibility(
                visible = isExpanded,
                enter = if (LowMotion) androidx.compose.animation.EnterTransition.None
                    else if (Illustrated) expandVertically(tween(Style.duration)) + fadeIn(tween(Style.duration)) else expandVertically() + fadeIn(),
                exit = if (LowMotion) androidx.compose.animation.ExitTransition.None
                    else if (Illustrated) shrinkVertically(tween(Style.duration / 2)) + fadeOut(tween(Style.duration / 2)) else shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(
                        color = DarkSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    // 播放全部
                    if (audios.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayAll() }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.playlist_play_all),
                                style = MaterialTheme.typography.labelLarge,
                                color = ControlWhite
                            )
                        }
                    }

                    // Add audio entry
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAddAudioRequest() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.playlist_add_audio),
                            tint = LocalAccentColor.current,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.playlist_add_audio),
                            style = MaterialTheme.typography.labelLarge,
                            color = LocalAccentColor.current
                        )
                    }

                    if (audios.isEmpty()) {
                        Text(
                            text = stringResource(R.string.playlist_list_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextHint,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        audios.forEach { audio ->
                            AudioItemRow(
                                audio = audio,
                                onPlay = { onPlayAudio(audio, audios) },
                                onRemove = { onRemoveAudio(audio.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioItemRow(
    audio: Audio,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = audio.title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (audio.artist.isNotEmpty()) {
                Text(
                    text = audio.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.common_remove),
                tint = ErrorRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RenameOrCreateDialog(
    title: String,
    initialText: String,
    onTextChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String
) {
    AlertDialog(
        scroll = true,
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = initialText,
                    onValueChange = onTextChange,
                    label = {
                        Text(stringResource(R.string.common_name), color = TextHint)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = LocalAccentColor.current,
                        focusedBorderColor = LocalAccentColor.current,
                        unfocusedBorderColor = DarkSurfaceVariant,
                        focusedLabelColor = LocalAccentColor.current,
                        unfocusedLabelColor = TextHint
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = LocalAccentColor.current)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel), color = TextSecondary)
            }
        },
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp)
    )
}
