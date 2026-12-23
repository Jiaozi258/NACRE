package com.asmrhelper.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.asmrhelper.domain.model.VideoAudio
import com.asmrhelper.domain.repository.VideoAudioRepository
import com.asmrhelper.player.DownloadManager
import com.asmrhelper.player.DownloadState
import dagger.hilt.android.lifecycle.HiltViewModel
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.data.music.bilibili.BilibiliMusicSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class VideoAudioViewModel @Inject constructor(
    private val repository: VideoAudioRepository,
    private val downloadManager: DownloadManager,
    private val sources: MusicSourceManager
) : ViewModel() {

    suspend fun previewBili(url: String) =
        (sources.sourceForId("bilibili") as BilibiliMusicSource).video(url)

    fun resetDownload() = downloadManager.resetStatus()

    val videoAudios: StateFlow<List<VideoAudio>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val downloadState: StateFlow<DownloadState> = downloadManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DownloadState())

    fun startDownload(url: String, platform: String? = null, onComplete: (Boolean) -> Unit = {}) {
        downloadManager.startDownload(url, platform) { result ->
            viewModelScope.launch { onComplete(result != null) }
        }
    }

    fun cancelDownload() = downloadManager.cancel()

    fun toggleFavorite(id: Long, isFavorite: Boolean) {
        viewModelScope.launch { repository.updateFavorite(id, isFavorite) }
    }

    fun deleteVideoAudio(videoAudio: VideoAudio, deleteFile: Boolean = false) {
        viewModelScope.launch {
            repository.deleteById(videoAudio.id)
            // Optionally delete local cache file
            if (deleteFile) {
                try { File(videoAudio.filePath).delete() } catch (_: Exception) {}
                videoAudio.coverPath?.let { try { File(it).delete() } catch (_: Exception) {} }
            }
        }
    }
}
