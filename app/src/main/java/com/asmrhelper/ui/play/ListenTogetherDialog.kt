package com.asmrhelper.ui.play

import com.asmrhelper.ui.components.AppField as OutlinedTextField
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.R
import com.asmrhelper.ui.components.FrostedAlertDialog
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.FrostedSurface
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary

/** 「一起听」房间会话对话框：创建 / 加入 / 复制邀请 / 分享 / 离开。 */
@Composable
fun ListenTogetherDialog(
    viewModel: ListenTogetherViewModel,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val accent = LocalAccentColor.current

    var link by remember { mutableStateOf("") }

    fun copyInvite() {
        val text = viewModel.inviteText()
        if (text.isNotBlank()) {
            clipboard.setText(AnnotatedString(text))
            Toast.makeText(context, R.string.listen_together_invite_copied, Toast.LENGTH_SHORT).show()
        }
    }

    fun shareInvite() {
        val text = viewModel.inviteText()
        if (text.isBlank()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.listen_together_share_invite))
        )
    }

    FrostedAlertDialog(
        scroll = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.listen_together_title), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.listen_together_service), color = accent)
                Text(stringResource(R.string.listen_together_join_hint), color = TextSecondary)
                if (state.error.isNotEmpty()) Text(state.error, color = ErrorRed)
                if (state.busy) Text(stringResource(R.string.listen_together_working), color = TextSecondary)
                else if (!state.inRoom) {
                    TextButton(onClick = viewModel::createRoom) { Text(stringResource(R.string.listen_together_create_room)) }
                    OutlinedTextField(value = link, onValueChange = { link = it.take(2048) },
                        label = { Text(stringResource(R.string.listen_together_enter_code)) }, modifier = Modifier.fillMaxWidth())
                    Row {
                        TextButton(onClick = { link = clipboard.getText()?.text.orEmpty().take(2048) }) { Text(stringResource(R.string.listen_together_clipboard)) }
                        TextButton(enabled = link.isNotBlank(), onClick = { viewModel.joinRoom(link) }) { Text(stringResource(R.string.listen_together_join_room)) }
                        TextButton(onClick = viewModel::restore) { Text(stringResource(R.string.listen_together_restore)) }
                    }
                } else {
                    Text(stringResource(R.string.listen_together_room_id) + " " + state.roomId, color = TextSecondary)
                    Text(state.members, color = TextPrimary)
                    Text(state.track, color = accent)
                    if (state.upcoming.isNotBlank()) Text(stringResource(R.string.listen_together_next) + "  " + state.upcoming, color = TextSecondary)
                    if (!state.following) Text(stringResource(R.string.listen_together_room_hint), color = TextSecondary)
                    TextButton(onClick = viewModel::follow) { Text(stringResource(R.string.listen_together_sync)) }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { copyInvite() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.listen_together_copy_invite), color = accent, fontSize = 14.sp)
                    }
                    TextButton(onClick = { shareInvite() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.listen_together_share_invite), color = accent, fontSize = 14.sp)
                    }
                    TextButton(onClick = { viewModel.leaveRoom() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.listen_together_leave_room), color = ErrorRed, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close), color = TextSecondary) }
        },
        containerColor = FrostedSurface,
        shape = RoundedCornerShape(16.dp)
    )
}
