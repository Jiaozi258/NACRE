package com.asmrhelper.data.repository

import org.json.JSONObject

internal data class PartyInvite(val room: String, val uid: String) {
    fun link() = "https://st.music.163.com/listen-together/multishare/index.html?roomId=$room&inviterUid=$uid&isFLT=false"

    companion object {
        val validRoom = Regex("[A-Za-z0-9_-]{1,128}")
        val validId = Regex("[1-9][0-9]{0,19}")
        fun parse(text: String): PartyInvite? {
            val query = Regex("""https://st\.music\.163\.com/listen-together/multishare/index\.html\?([A-Za-z0-9_&%=-]+)""")
                .find(text.replace("&amp;", "&").replace("&#38;", "&").replace("&#x26;", "&").replace("\\&", "&"))?.groupValues?.get(1) ?: return null
            val fields = query.split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
            if (fields["isFLT"].toBoolean()) return null
            return PartyInvite(fields["roomId"]?.takeIf(validRoom::matches) ?: return null,
                fields["inviterUid"]?.takeIf(validId::matches) ?: return null)
        }
    }
}

internal data class PartyClock(val song: String?, val version: Long, val position: Long,
                               val duration: Long, val sample: Long) {
    fun positionAt(now: Long): Long {
        val elapsed = (now - sample).coerceAtLeast(0)
        val end = if (duration > 0) (duration - 100).coerceAtLeast(0) else Long.MAX_VALUE
        return (position + elapsed).coerceIn(0, end)
    }

    companion object {
        fun read(info: JSONObject, sample: Long): PartyClock {
            val position = info.optLong("playedTime", -1)
            val version = info.optLong("version", -1)
            require(info.has("playSong") && position >= 0 && version >= 0)
            val id = info.optJSONObject("playSong")?.optString("songId")
            require(id == null || PartyInvite.validId.matches(id))
            return PartyClock(id, version, position, info.optLong("songDuration"), sample)
        }
    }
}
