package com.asmrhelper.ui.settings
import androidx.compose.material.icons.filled.Check

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.asmrhelper.ui.theme.*
import com.asmrhelper.ui.components.AppCard as Card
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import com.asmrhelper.ui.components.MotionIcon as Icon
import com.asmrhelper.ui.components.MotionButton as IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmrhelper.R
import com.asmrhelper.domain.music.SourceConfig
import com.asmrhelper.ui.theme.DarkBackground
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.CardShape
import com.asmrhelper.ui.theme.HairlineBorder
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary

/** 音源设置：选择在线音乐来源（原生平台，无自定义源）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSourceSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val sources by viewModel.musicSources.collectAsStateWithLifecycle()
    val activeSourceId by viewModel.activeSourceId.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.pageBackground(),
        topBar = {
            com.asmrhelper.ui.components.PageHeader(
                title = { Text(stringResource(R.string.music_source_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back), tint = TextPrimary)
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Text(
                stringResource(R.string.source_hint),
                color = TextHint,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            androidx.compose.runtime.CompositionLocalProvider(
                com.asmrhelper.ui.components.LocalGroupedSettings provides Ios) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = CardShape,
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                border = HairlineBorder
            ) {
                Column {
                    sources.forEachIndexed { index, config ->
                        SourceRow(
                            config = config,
                            isActive = config.id == activeSourceId,
                            onSelect = { viewModel.setActiveSource(config.id) }
                        )
                        if (index != sources.lastIndex) {
                            HorizontalDivider(
                                color = DarkSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SourceRow(
    config: SourceConfig,
    isActive: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (Ios) {
            Text(stringResource(config.displayNameRes),Modifier.weight(1f),color=TextPrimary,fontSize=16.sp)
            if (isActive) Icon(Icons.Filled.Check,null,Modifier.size(20.dp),tint=LocalAccentColor.current)
            return@Row
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 2.dp,
                    color = if (isActive) LocalAccentColor.current else TextHint,
                    shape = CircleShape
                )
                .then(
                    if (isActive) Modifier.background(LocalAccentColor.current, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isActive) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(DarkSurface, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(stringResource(config.displayNameRes), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
