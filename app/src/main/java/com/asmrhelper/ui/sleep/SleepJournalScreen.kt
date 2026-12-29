package com.asmrhelper.ui.sleep
import androidx.compose.foundation.layout.navigationBarsPadding

import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.studio.*
import com.asmrhelper.ui.components.AppCard as Card
import com.asmrhelper.ui.components.AppButton as Button
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.asmrhelper.ui.theme.AppWindow as Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.R
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.DarkBackground
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.ErrorRed
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SleepJournalScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SleepJournalViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .pageBackground().navigationBarsPadding()
    ) {
        // Header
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
                text = stringResource(R.string.sleep_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        // Stats card
        Entry(Panel.NIGHT)
        val stats = state.stats
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.sleep_stats), color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatItem(stringResource(R.string.sleep_total_sessions), "${stats.totalSessions}")
                    StatItem(stringResource(R.string.sleep_avg_duration), stringResource(R.string.sleep_minutes, stats.avgDurationMinutes.roundToInt()))
                    StatItem(stringResource(R.string.sleep_avg_quality), if (stats.avgQuality > 0) "%.1f/5".format(stats.avgQuality) else "--")
                }
            }
        }

        // Tracking button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (state.isTracking) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val hours = state.elapsedMs / 3600000
                    val mins = (state.elapsedMs % 3600000) / 60000
                    val secs = (state.elapsedMs % 60000) / 1000
                    Text(
                        text = stringResource(R.string.sleep_recording, hours, mins, secs),
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalAccentColor.current
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        Button(
                            onClick = { viewModel.stopTracking() },
                            colors = ButtonDefaults.buttonColors(containerColor = LocalAccentColor.current)
                        ) { Text(stringResource(R.string.sleep_stop)) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.cancelTracking() },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant)
                        ) { Text(stringResource(R.string.common_cancel), color = TextSecondary) }
                    }
                }
            } else {
                Button(
                    onClick = { viewModel.startTracking() },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalAccentColor.current),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.sleep_start))
                }
            }
        }

        // Entries list
        Text(
            text = stringResource(R.string.sleep_history),
            color = TextSecondary,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )

        if (state.entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.sleep_empty), color = TextHint, style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start=12.dp,end=12.dp,top=4.dp,
                    bottom=if (com.asmrhelper.ui.discover.LocalFloatingPlayer.current) 102.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.entries, key = { it.id }) { entry ->
                    SleepEntryCard(
                        entry = entry,
                        onDelete = { viewModel.deleteEntry(entry.id) }
                    )
                }
            }
        }
    }

    // Quality dialog
    if (state.showQualityDialog) {
        QualityDialog(
            onConfirm = { quality, notes -> viewModel.setQuality(quality, notes) },
            onDismiss = { viewModel.dismissQualityDialog() }
        )
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = LocalAccentColor.current, style = MaterialTheme.typography.headlineSmall)
        Text(text = label, color = TextHint, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SleepEntryCard(
    entry: com.asmrhelper.data.local.db.entity.SleepJournalEntity,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateFormat.format(Date(entry.startTimeMs)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.sleep_minutes, entry.durationMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (entry.quality > 0) {
                    Text(
                        text = stringResource(R.string.sleep_quality, "★".repeat(entry.quality) + "☆".repeat(5 - entry.quality)),
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalAccentColor.current
                    )
                }
                if (entry.notes.isNotEmpty()) {
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextHint
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = ErrorRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun QualityDialog(
    onConfirm: (quality: Int, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var quality by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.themeEntrance()
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.sleep_rate), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))

                // Star rating
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    for (i in 1..5) {
                        TextButton(onClick = { quality = i }) {
                            Text(
                                text = if (i <= quality) "★" else "☆",
                                color = if (i <= quality) LocalAccentColor.current else TextHint,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                // Notes input would go here, but Compose TextField needs more setup.
                // For simplicity, skip and just save quality.

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.sleep_skip), color = TextHint)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { onConfirm(quality, "") }) {
                        Text(stringResource(R.string.common_save), color = LocalAccentColor.current, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
