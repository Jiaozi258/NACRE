package com.asmrhelper.ui.profile

import com.asmrhelper.data.music.kugou.ClaimState
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import com.asmrhelper.ui.studio.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.asmrhelper.ui.components.MusicPearl as PearlIcon
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppAlertDialog as AlertDialog
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppCard as Card
import com.asmrhelper.ui.components.AppButton as Button
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import com.asmrhelper.ui.theme.appleClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.asmrhelper.R
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.SourceConfig
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.CardShape
import com.asmrhelper.ui.theme.HairlineBorder
import com.asmrhelper.ui.theme.DarkBackground
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateToSettings: () -> Unit = {},
    onNavigateToListenStats: () -> Unit = {}
) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val username by viewModel.username.collectAsStateWithLifecycle()
    val avatarPath by viewModel.avatarPath.collectAsStateWithLifecycle()
    val audioCount by viewModel.audioCount.collectAsStateWithLifecycle()
    val playlistCount by viewModel.playlistCount.collectAsStateWithLifecycle()
    val bgImageCount by viewModel.bgImageCount.collectAsStateWithLifecycle()
    val musicSources by viewModel.musicSources.collectAsStateWithLifecycle()

    var loginConfig by remember { mutableStateOf<SourceConfig?>(null) }
    var logoutConfig by remember { mutableStateOf<SourceConfig?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Scaffold(
        modifier = modifier.pageBackground(),
        topBar = {
            com.asmrhelper.ui.components.PageHeader(
                title = { Text(stringResource(R.string.profile_title)) },
                actions = {
                    if (Styled) PearlIcon(Icons.Filled.Settings, stringResource(R.string.settings_title),
                        onNavigateToSettings, Modifier.padding(end = 14.dp))
                    else IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.settings_title), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground,
                    scrolledContainerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = if (Ios || Illustrated) androidx.compose.ui.graphics.Color.Transparent else DarkBackground
    ) { padding ->
        if (Styled) Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(106.dp).softAction(53.dp) { showEditDialog = true }.padding(8.dp).clip(CircleShape)) {
                if (isLoggedIn && avatarPath.isNotEmpty() && File(avatarPath).exists()) {
                    AsyncImage(model = File(avatarPath), contentDescription = stringResource(R.string.profile_avatar),
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else ShellAvatar()
            }
            Row(Modifier.appleClickable { showEditDialog = true }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(username.ifEmpty { stringResource(R.string.profile_default_user) },
                    color = TextPrimary, fontSize = 21.sp, fontWeight = themeWeight(FontWeight.SemiBold))
                Icon(Icons.Filled.Edit, stringResource(R.string.profile_edit_title),
                    Modifier.padding(start = 8.dp).size(16.dp), tint = TextHint)
            }
            if (!isLoggedIn) Text(stringResource(R.string.profile_login_hint),
                color = TextSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(vertical = 22.dp).panel().padding(vertical = 18.dp)) {
                listOf(R.string.ui_tracks to audioCount, R.string.profile_stat_playlists to playlistCount,
                    R.string.profile_stat_backgrounds to bgImageCount).forEachIndexed { i, (label, count) ->
                    if (i > 0) Box(Modifier.align(Alignment.CenterVertically).size(1.dp, 36.dp).background(DarkSurfaceVariant))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(count.toString(), color = TextPrimary, fontSize = 23.sp, fontWeight = themeWeight(FontWeight.Bold))
                        Text(stringResource(label), color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().softAction(20.dp, onClick = onNavigateToListenStats).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MusicNote, null, tint = LocalAccentColor.current)
                Text(stringResource(R.string.profile_listen_stats), Modifier.weight(1f).padding(start = 12.dp),
                    color = TextPrimary, fontWeight = themeWeight(FontWeight.Medium))
                Icon(Icons.Filled.ChevronRight, null, tint = TextHint)
            }
            Text(stringResource(R.string.profile_online_music), Modifier.align(Alignment.Start)
                .padding(start = 4.dp, top = 26.dp, bottom = 14.dp), color = TextSecondary,
                style = MaterialTheme.typography.labelLarge)
            Column(Modifier.fillMaxWidth().panel().padding(vertical = 6.dp)) {
                musicSources.forEach { config ->
                    MusicPlatformRow(config, viewModel.musicSourceFor(config)) { loggedIn ->
                        if (loggedIn) logoutConfig = config else loginConfig = config
                    }
                }
                Entry(Panel.BOOKS)
            }
            Entry(Panel.NIGHT)
            Entry(Panel.CLIP)
            if (isLoggedIn) TextButton(onClick = {
                viewModel.logout()
                Toast.makeText(context, context.getString(R.string.profile_local_cleared), Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.padding(top = 20.dp)) { Text(stringResource(R.string.profile_local_clear), color = TextSecondary) }
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {

            // ═══ 头像区域 ═══════════════════════════════════

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // 头像（登录后点击可编辑）
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(LocalAccentColor.current.copy(alpha = 0.2f))
                            .then(
                                if (isLoggedIn) Modifier.appleClickable { showEditDialog = true }
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoggedIn && avatarPath.isNotEmpty() && File(avatarPath).exists()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(File(avatarPath))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = stringResource(R.string.profile_avatar),
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = stringResource(R.string.profile_avatar),
                                tint = LocalAccentColor.current,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (isLoggedIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.appleClickable { showEditDialog = true }
                        ) {
                            Text(
                                username.ifEmpty { stringResource(R.string.profile_default_user) },
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = themeWeight(FontWeight.Bold)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.profile_edit_title),
                                tint = TextHint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            "${username}@nacre",
                            color = TextHint,
                            fontSize = 13.sp
                        )
                    } else {
                        Text(
                            stringResource(R.string.profile_default_user),
                            color = TextSecondary,
                            fontSize = 18.sp,
                            fontWeight = themeWeight(FontWeight.Medium)
                        )
                        Text(
                            stringResource(R.string.profile_login_hint),
                            color = TextHint,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ═══ 本机资料 ───────────────────────────────

            if (isLoggedIn) {
                // ── 已登录状态 ──────────────────────────────

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = CardShape,
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = HairlineBorder
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.profile_welcome, username.ifEmpty { stringResource(R.string.profile_default_user) }),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = themeWeight(FontWeight.SemiBold)
                        )

                        Spacer(Modifier.height(16.dp))

                        // 退出登录按钮
                        OutlinedButton(
                            onClick = {
                                viewModel.logout()
                                Toast.makeText(context, context.getString(R.string.profile_local_cleared), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.profile_local_clear))
                        }
                    }
                }
            } else {
                // ── 创建本机资料 ─────────────────────

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = CardShape,
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = HairlineBorder
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        var inputUsername by remember { mutableStateOf("") }

                        Text(
                            stringResource(R.string.profile_local),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = themeWeight(FontWeight.Bold)
                        )

                        Spacer(Modifier.height(14.dp))

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LocalAccentColor.current,
                            unfocusedBorderColor = DarkSurfaceVariant,
                            focusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.3f),
                            unfocusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.3f),
                            cursorColor = LocalAccentColor.current,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            unfocusedLabelColor = TextHint,
                            focusedLabelColor = LocalAccentColor.current
                        )

                        OutlinedTextField(
                            value = inputUsername,
                            onValueChange = { inputUsername = it },
                            label = { Text(stringResource(R.string.profile_username)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = {
                                if (inputUsername.isBlank()) {
                                    Toast.makeText(context, context.getString(R.string.profile_enter_username), Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.createProfile(inputUsername.trim())
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = LocalAccentColor.current),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(stringResource(R.string.profile_local_save))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ═══ 在线音乐平台 ═══════════════════════════════

            Text(
                stringResource(R.string.profile_online_music),
                color = LocalAccentColor.current,
                fontSize = 13.sp,
                fontWeight = themeWeight(FontWeight.Bold),
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurface)
            ) {
                Column {
                    Entry(Panel.BOOKS)
                    musicSources.forEachIndexed { index, config ->
                        MusicPlatformRow(
                            config = config,
                            source = viewModel.musicSourceFor(config),
                            onAction = { loggedIn ->
                                if (loggedIn) logoutConfig = config else loginConfig = config
                            }
                        )
                        if (index != musicSources.lastIndex) {
                            HorizontalDivider(
                                color = DarkSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ═══ 统计卡片 ═══════════════════════════════════

            Text(
                stringResource(R.string.profile_statistics),
                color = LocalAccentColor.current,
                fontSize = 13.sp,
                fontWeight = themeWeight(FontWeight.Bold),
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.MusicNote,
                    label = stringResource(R.string.profile_stat_favorites),
                    count = audioCount,
                    color = LocalAccentColor.current
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = stringResource(R.string.profile_stat_playlists),
                    count = playlistCount,
                    color = LocalAccentColor.current
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Image,
                    label = stringResource(R.string.profile_stat_backgrounds),
                    count = bgImageCount,
                    color = LocalAccentColor.current
                )
                Spacer(Modifier.weight(1f))
            }

            Spacer(Modifier.height(10.dp))

            // 听歌统计入口：统计本地与在线音乐的听歌次数/歌手次数/专辑次数
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .appleClickable { onNavigateToListenStats() },
                shape = CardShape,
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = HairlineBorder
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LocalAccentColor.current.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.MusicNote, null, tint = LocalAccentColor.current, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.profile_listen_stats), color = TextPrimary, fontSize = 15.sp, fontWeight = themeWeight(FontWeight.SemiBold))
                            Text(stringResource(R.string.stats_title), color = TextHint, fontSize = 12.sp)
                        }
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
                }
            }

            Column(Modifier.padding(horizontal=18.dp)) {
                Entry(Panel.NIGHT)
                Entry(Panel.CLIP)
            }
        }
    }

    // ── 在线音乐平台：登录 / 退出 ─────────────────────────

    loginConfig?.let { config ->
        MusicLoginDialog(
            source = viewModel.musicSourceFor(config),
            onDismiss = { loginConfig = null }
        )
    }

    logoutConfig?.let { config ->
        AlertDialog(
            scroll = true,
            onDismissRequest = { logoutConfig = null },
            containerColor = DarkSurface,
            title = { Text(stringResource(R.string.profile_logout), color = TextPrimary) },
            text = { Text(stringResource(R.string.profile_logout_confirm, stringResource(config.displayNameRes)), color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.musicSourceFor(config).logout()
                    logoutConfig = null
                }) { Text(stringResource(R.string.profile_logout_action), color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { logoutConfig = null }) { Text(stringResource(R.string.common_cancel), color = TextSecondary) }
            }
        )
    }

    // ── 编辑资料（头像 + 名字） ─────────────────────────

    if (showEditDialog) {
        EditProfileDialog(
            currentName = username,
            currentAvatarPath = avatarPath,
            onDismiss = { showEditDialog = false },
            onSave = { name, path ->
                if (!isLoggedIn) viewModel.createProfile(name)
                viewModel.updateProfile(name, path)
                showEditDialog = false
            }
        )
    }
}

// ── 编辑资料对话框 ──────────────────────────────────────────

@Composable
private fun EditProfileDialog(
    currentName: String,
    currentAvatarPath: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var avatarPath by remember { mutableStateOf(currentAvatarPath) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            // 头像复制走 IO 线程，避免在主线程拷贝大图造成卡顿。
            scope.launch(Dispatchers.IO) {
                val destFile = File(context.filesDir, "avatar.png")
                try {
                    context.contentResolver.openInputStream(selectedUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (destFile.exists() && destFile.length() > 0) {
                        withContext(Dispatchers.Main) { avatarPath = destFile.absolutePath }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, context.getString(R.string.profile_avatar_save_failed), Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, context.getString(R.string.profile_avatar_save_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    AlertDialog(
        scroll = true,
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        title = { Text(stringResource(R.string.profile_edit_title), color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(LocalAccentColor.current.copy(alpha = 0.2f))
                        .appleClickable { avatarPickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarPath.isNotEmpty() && File(avatarPath).exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(avatarPath))
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.profile_avatar),
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = stringResource(R.string.profile_avatar),
                            tint = LocalAccentColor.current,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Text(
                    stringResource(R.string.profile_edit_avatar_hint),
                    color = LocalAccentColor.current,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Spacer(Modifier.height(16.dp))

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LocalAccentColor.current,
                    unfocusedBorderColor = DarkSurfaceVariant,
                    focusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.3f),
                    unfocusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.3f),
                    cursorColor = LocalAccentColor.current,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    unfocusedLabelColor = TextHint,
                    focusedLabelColor = LocalAccentColor.current
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.profile_username)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    Toast.makeText(context, context.getString(R.string.profile_enter_username), Toast.LENGTH_SHORT).show()
                } else {
                    onSave(name.trim(), avatarPath)
                }
            }) { Text(stringResource(R.string.common_save), color = LocalAccentColor.current) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = TextSecondary) }
        }
    )
}

// ── 统计卡片组件 ──────────────────────────────────────────

@Composable
private fun StatCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    count: Int,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = HairlineBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(count.toString(), color = TextPrimary, fontSize = 18.sp, fontWeight = themeWeight(FontWeight.Bold))
                Text(label, color = TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

// ── 在线音乐平台行 ──────────────────────────────────────────

@Composable
private fun MusicPlatformRow(
    config: SourceConfig,
    source: MusicSource,
    onAction: (Boolean) -> Unit
) {
    val loggedIn by source.isLoggedIn.collectAsStateWithLifecycle()
    // 无任何登录能力（如 YouTube 匿名源）→ 显示「匿名」，点击不进入登录/退出。
    val context = LocalContext.current
    val concept = if (source.id == "kugou")
        context.packageManager.getLaunchIntentForPackage("com.kugou.android.lite") else null
    val canLogin = source.webLogin != null || source.supportsAccountLogin || source is com.asmrhelper.domain.music.QrLogin
    val stateText = when {
        loggedIn -> stringResource(R.string.profile_logged_in)
        source.id == "kugou" -> stringResource(R.string.login_qr)
        !canLogin -> stringResource(R.string.profile_anonymous)
        else -> stringResource(R.string.profile_not_logged_in)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleClickable(enabled = canLogin) { onAction(loggedIn) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(config.displayNameRes), color = TextPrimary, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (Styled) Box(Modifier.padding(end = 6.dp).size(7.dp)
                .background(if (loggedIn) Color(0xFF268275) else TextHint.copy(.4f), CircleShape))
            Text(
                stateText,
                color = if (loggedIn) LocalAccentColor.current else TextHint,
                fontSize = 12.sp
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.ChevronRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
        }
    }
    if (source is com.asmrhelper.data.music.bilibili.BilibiliMusicSource) {
        var open by remember { mutableStateOf(false) }
        TextButton(onClick = { open = true }, modifier = Modifier.padding(start = 8.dp)) {
            Text(stringResource(R.string.bili_diag), color = LocalAccentColor.current)
        }
        if (open) {
            val last by source.diagnostic.collectAsStateWithLifecycle()
            AlertDialog(onDismissRequest = { open = false },
                title = { Text(stringResource(R.string.bili_diag), color = TextPrimary) },
                text = { Text(if (last.isEmpty()) stringResource(R.string.bili_empty) else last, color = TextSecondary) },
                confirmButton = { TextButton(onClick = { open = false }) {
                    Text(stringResource(R.string.common_close), color = LocalAccentColor.current)
                } }, containerColor = DarkSurface)
        }
    }
    if (source is com.asmrhelper.data.music.kugou.KugouMusicSource) {
        if (loggedIn) source.account?.let { KugouControls(it) }
        if (concept != null) TextButton(onClick = {
            runCatching { context.startActivity(concept) }.onFailure {
                Toast.makeText(context, R.string.kugou_open_failed, Toast.LENGTH_SHORT).show()
            }
        }) { Text(stringResource(R.string.kugou_open), color = LocalAccentColor.current) }
    }
}

@Composable
private fun ShellAvatar() {
    val style = Style
    val ink = LocalAccentColor.current
    val base = DarkSurface
    Canvas(Modifier.fillMaxSize()) {
        if (style.illustrated) {
            drawCircle(base)
            repeat(26) { i ->
                val a = i * .38f
                val r = size.minDimension * (.025f + i * .012f)
                val point = center + Offset(kotlin.math.cos(a) * r, kotlin.math.sin(a) * r)
                drawCircle(if (i % 3 == 0) style.secondary() else ink, r * .38f, point,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
            return@Canvas
        }
        drawCircle(Brush.linearGradient(listOf(Color.White, Color(0xFFD3CEFF), Color(0xFF9A91DE))))
        val unit = size.minDimension
        fun point(t: Float): Offset {
            val r = unit * .38f * kotlin.math.exp((t - 13f) * .22f)
            return center + Offset(kotlin.math.cos(t) * r, kotlin.math.sin(t) * r)
        }
        for (i in 0..144) {
            val t = 13f * i / 144
            val radius = unit * .14f * kotlin.math.exp((t - 13f) * .22f)
            drawCircle(Color(0x22796EB6), radius, point(t) + Offset(unit * .015f, unit * .022f))
            drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFEBE9FF), Color(0xFFB6AFE6)),
                center = point(t) - Offset(radius * .35f, radius * .35f), radius = radius * 1.5f), radius, point(t))
        }
    }
}

@Composable
private fun KugouControls(account: com.asmrhelper.data.music.kugou.KugouAccount) {
    val enabled by account.enabled.collectAsStateWithLifecycle()
    val state by account.state.collectAsStateWithLifecycle()
    val failed by account.syncFailed.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        if (failed) Text(stringResource(R.string.kg_sync_failed), color = TextSecondary, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.kg_auto), Modifier.weight(1f), color = TextPrimary, fontSize = 14.sp)
            com.asmrhelper.ui.components.AppSwitch(enabled, account::setAutomatic)
        }
        val detail = when (state) {
            ClaimState.OFF -> R.string.kg_auto_off
            ClaimState.WAITING -> R.string.kg_auto_wait
            ClaimState.RUNNING -> R.string.kg_auto_running
            ClaimState.ACCEPTED -> R.string.kg_auto_accepted
            ClaimState.DECLINED -> R.string.kg_auto_declined
            ClaimState.UNKNOWN -> R.string.kg_auto_unknown
        }
        Text(stringResource(detail), color = TextSecondary, fontSize = 12.sp)
    }
}
