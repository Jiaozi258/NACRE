package com.asmrhelper.data.repository

import android.os.SystemClock
import com.asmrhelper.data.music.MusicSourceManager
import com.asmrhelper.data.music.netease.NeteaseMusicSource
import com.asmrhelper.domain.model.ListenTogetherState
import com.asmrhelper.domain.repository.ListenTogetherRepository
import com.asmrhelper.player.PlayerManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

@Singleton
class ListenTogetherRepositoryImpl @Inject constructor(
    sources: MusicSourceManager,
    private val player: PlayerManager
) : ListenTogetherRepository {
    private val source by lazy { sources.sourceForId("netease") as NeteaseMusicSource }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutable = MutableStateFlow(ListenTogetherState())
    override val state = mutable.asStateFlow()
    private var loop: Job? = null
    private var clock: PartyClock? = null
    private var interval = 5000L
    private var lastLocal: String? = null

    private fun reset(message: String = "") {
        clock = null
        lastLocal = null
        interval = 5000L
        mutable.value = ListenTogetherState(error = message)
    }

    private suspend fun request(action: String, body: JSONObject = JSONObject()): JSONObject {
        currentCoroutineContext().ensureActive()
        val owner = state.value.uid
        if (owner.isNotEmpty() && owner != source.partyUid) {
            reset()
            error("网易云账号已变更")
        }
        val response = source.partyRequest(action, body)
        currentCoroutineContext().ensureActive()
        val code = response.optInt("code")
        if (code in listOf(488, 301, 302, 401)) {
            reset()
            error(if (code == 488) "房间已关闭" else "请重新登录网易云音乐")
        }
        val data = response.optJSONObject("data") ?: response
        check(code == 200 && data.optBoolean("result", true) && data.optInt("failedCode") == 0) {
            "网易云未确认操作（$code）" + response.optString("message", response.optString("msg")).take(90)
        }
        return data
    }

    private fun command(block: suspend () -> Unit) {
        if (state.value.busy) return
        val previous = loop
        mutable.value = state.value.copy(busy = true, error = "")
        loop = scope.launch {
            previous?.cancelAndJoin()
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.value = state.value.copy(error = message(e))
            } finally {
                if (isActive) mutable.value = state.value.copy(busy = false)
            }
            var count = 0
            var failures = 0
            while (isActive && state.value.inRoom) {
                delay(interval)
                try {
                    if (++count % 6 == 0) snapshot(state.value.roomId)
                    heartbeat()
                    failures = 0
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    mutable.value = state.value.copy(error = message(e), following = false)
                    if (++failures >= 3) {
                        reset("房间连接中断，请恢复房间或检查登录状态")
                        break
                    }
                }
            }
        }
    }

    private fun message(e: Exception) = if (e is IllegalStateException) e.message.orEmpty()
        else "无法同步网易云房间，请稍后重试"

    private suspend fun snapshot(expected: String?) {
        val data = request("match/status/get")
        val room = data.optJSONObject("multiLtRoomSnapshot")
        val id = room?.optString("roomId").orEmpty()
        if (room == null || !PartyInvite.validRoom.matches(id) || (expected != null && expected != id)) {
            reset()
            error("没有找到对应的活跃房间，可稍后尝试恢复")
        }
        val users = room.optJSONObject("multiLtRoomUserAgg") ?: room.optJSONObject("roomUserList")
        val list = users?.optJSONArray("onlineUserInfos")
        val names = (0 until (list?.length() ?: 0)).mapNotNull {
            list?.optJSONObject(it)?.optString("nickname")?.takeIf(String::isNotBlank)
        }
        mutable.value = state.value.copy(roomId = id, uid = source.partyUid,
            members = "在线 ${users?.optInt("onlineNums", names.size) ?: names.size} 人  " + names.take(6).joinToString("、"))
    }

    private suspend fun heartbeat(explicit: Boolean = false) {
        val start = SystemClock.elapsedRealtime()
        val data = request("match/heartbeat", JSONObject().put("roomId", state.value.roomId))
        val sample = start + (SystemClock.elapsedRealtime() - start) / 2
        interval = data.optLong("heartBeatDuration", 5).coerceIn(1, 60) * 1000
        val next = PartyClock.read(data.getJSONObject("roomPlaySongInfo"), sample)
        if (next.version < (clock?.version ?: -1)) return
        clock = next
        val current = player.state.value.currentAudio
        val local = current?.takeIf { it.sourceId == "netease" }?.let { it.sourceSongId ?: it.id.toString() }
        val song = next.song
        val follow = explicit || (state.value.following && local != null && (local == lastLocal || local == song))
        val aligned = song != null && follow && player.alignParty(song, explicit) {
            next.positionAt(SystemClock.elapsedRealtime())
        }
        currentCoroutineContext().ensureActive()
        lastLocal = if (aligned) song else local
        val title = player.state.value.playlist.firstOrNull {
            it.sourceId == "netease" && (it.sourceSongId ?: it.id.toString()) == song
        }?.title
        val queue = data.optJSONObject("roomPlaySongInfo")?.optJSONArray("nextSongs")
        val upcoming = (0 until minOf(3, queue?.length() ?: 0)).mapNotNull { index ->
            val id = queue?.optJSONObject(index)?.optString("songId") ?: return@mapNotNull null
            if (!PartyInvite.validId.matches(id)) return@mapNotNull null
            player.state.value.playlist.firstOrNull {
                it.sourceId == "netease" && (it.sourceSongId ?: it.id.toString()) == id
            }?.title ?: id
        }.joinToString(" · ")
        mutable.value = state.value.copy(following = aligned, error = "", upcoming = upcoming,
            track = if (song == null) "等待房间播放" else
                (title ?: "网易云歌曲 $song") + " · %d:%02d".format(next.position / 60000, next.position / 1000 % 60))
    }

    private fun connect(action: suspend () -> String?) = command {
        check(!state.value.inRoom)
        mutable.value = ListenTogetherState(busy = true)
        check(source.isLoggedIn.value) { "请先登录网易云音乐" }
        if (source.partyUid.isBlank()) source.checkConnection()
        check(PartyInvite.validId.matches(source.partyUid)) { "无法确认网易云账号，请重新登录" }
        mutable.value = state.value.copy(uid = source.partyUid)
        val expected = action()
        snapshot(expected)
        heartbeat(explicit = true)
    }

    override fun createRoom() = connect {
        val audio = player.state.value.currentAudio
        val song = audio?.takeIf { it.sourceId == "netease" }?.let { it.sourceSongId ?: it.id.toString() }
        check(song != null && PartyInvite.validId.matches(song)) { "请先选择一首网易云歌曲" }
        val data = request("room/create", JSONObject().put("type", 1).put("songId", song)
            .put("groupIds", "[]").put("inviteUids", "[]"))
        data.optJSONObject("multiLtRoomSnapshot")?.optString("roomId") ?: data.optString("roomId").ifBlank { null }
    }

    override fun joinRoom(invite: String) = connect {
        val parsed = PartyInvite.parse(invite) ?: error("请粘贴完整的网易云多人一起听邀请链接")
        request("match/ack", JSONObject().put("roomId", parsed.room).put("inviterUid", parsed.uid).put("agree", true))
        parsed.room
    }

    override fun restore() = connect { null }

    override fun follow() = command {
        snapshot(state.value.roomId)
        heartbeat(explicit = true)
    }

    override fun leaveRoom() = command {
        mutable.value = state.value.copy(following = false)
        request("match/exit", JSONObject().put("roomId", state.value.roomId).put("exitType", "NORMAL_END"))
        reset()
    }

    override fun inviteText() = state.value.let { s ->
        s.roomId?.let { PartyInvite(it, s.uid).link() }.orEmpty()
    }
}
