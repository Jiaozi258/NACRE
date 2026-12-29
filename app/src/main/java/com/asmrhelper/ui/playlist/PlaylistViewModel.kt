package com.asmrhelper.ui.playlist

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.asmrhelper.R
import com.asmrhelper.domain.model.Audio
import com.asmrhelper.domain.model.Playlist
import com.asmrhelper.domain.repository.AudioRepository
import com.asmrhelper.domain.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.room.withTransaction
import com.asmrhelper.data.local.db.AsmrDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val database: AsmrDatabase,
    private val playlistRepository: PlaylistRepository,
    private val audioRepository: AudioRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val playlists: StateFlow<List<Playlist>> = playlistRepository.getAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allAudio: StateFlow<List<Audio>> = audioRepository.getAllAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedPlaylistId = MutableStateFlow<Long?>(null)
    val selectedPlaylistId: StateFlow<Long?> = _selectedPlaylistId.asStateFlow()

    val selectedPlaylistAudios: StateFlow<List<Audio>> = _selectedPlaylistId
        .flatMapLatest { id ->
            if (id != null) playlistRepository.getPlaylistAudios(id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectPlaylist(id: Long) {
        _selectedPlaylistId.value = if (_selectedPlaylistId.value == id) null else id
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name)
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(id)
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        viewModelScope.launch {
            playlistRepository.renamePlaylist(id, newName)
        }
    }

    fun addAudioToPlaylist(playlistId: Long, audioId: Long) {
        viewModelScope.launch {
            playlistRepository.addAudioToPlaylist(playlistId, audioId)
        }
    }

    /** 在线歌曲加入本地歌单：先持久化元数据拿本地 id，再建关联。 */
    fun addRemoteAudioToPlaylist(playlistId: Long, audio: Audio) {
        viewModelScope.launch {
            val id = audioRepository.upsertRemoteAudio(audio)
            playlistRepository.addAudioToPlaylist(playlistId, id)
        }
    }

    fun removeAudioFromPlaylist(playlistId: Long, audioId: Long) {
        viewModelScope.launch {
            playlistRepository.removeAudioFromPlaylist(playlistId, audioId)
        }
    }

    // ── Import / Export ────────────────────────────

    private val _exportResult = MutableSharedFlow<String>()
    val exportResult: SharedFlow<String> = _exportResult.asSharedFlow()

    suspend fun getExportJson(playlistId: Long): String? {
        val playlist = playlists.value.find { it.id == playlistId } ?: return null
        val audios = playlistRepository.getPlaylistAudios(playlistId).first()
        return withContext(Dispatchers.Default) { playlistJson(playlist.name, audios) }
    }

    fun importPlaylistFromJson(jsonStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val (name, tracks) = readPlaylistJson(jsonStr)
                database.withTransaction {
                    val newId = playlistRepository.createPlaylist(name)
                    for (track in tracks) {
                        val audioId = if (track.sourceId.isNotBlank()) audioRepository.upsertRemoteAudio(track)
                            else audioRepository.addAudio(track)
                        playlistRepository.addAudioToPlaylist(newId, audioId)
                    }
                }
                _exportResult.emit(context.getString(R.string.playlist_import_success, name))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _exportResult.emit(context.getString(R.string.playlist_import_failed, e.message))
            }
        }
    }
}

internal fun playlistJson(name: String, tracks: List<Audio>): String {
    val rows = JSONArray()
    for (a in tracks) rows.put(JSONObject().apply {
        put("title", a.title)
        put("artist", a.artist)
        put("durationMs", a.durationMs)
        put("filePath", if (a.sourceId.isBlank()) a.filePath else "")
        if (a.sourceId.isNotBlank()) {
            put("sourceId", a.sourceId)
            put("sourceSongId", a.sourceSongId?.takeIf { it.isNotBlank() } ?: a.id.toString())
            put("coverUrl", a.coverUrl)
            put("album", a.album)
            put("publishTime", a.publishTime)
        }
    })
    return JSONObject().put("version",2).put("playlist", JSONObject().put("name",name).put("audios",rows)).toString()
}

internal fun readPlaylistJson(input: String): Pair<String,List<Audio>> {
    val playlist = JSONObject(input).getJSONObject("playlist")
    val name = playlist.getString("name")
    val rows = playlist.getJSONArray("audios")
    return name to List(rows.length()) { i ->
        val row = rows.getJSONObject(i)
        val source = row.optString("sourceId","")
        val song = row.optString("sourceSongId","").takeIf { it.isNotBlank() }
        val path = if (source.isBlank()) row.getString("filePath") else ""
        require(if (source.isBlank()) path.isNotBlank() else song != null) { "第 ${i+1} 首缺少文件路径或平台歌曲编号" }
        Audio(title=row.getString("title"), artist=row.optString("artist",""), filePath=path,
            durationMs=row.optLong("durationMs",0), sourceId=source, sourceSongId=song,
            album=row.optString("album",""), publishTime=row.optLong("publishTime",0),
            coverUrl=row.optString("coverUrl","").takeIf { it.startsWith("https://") || it.startsWith("http://") })
    }
}
