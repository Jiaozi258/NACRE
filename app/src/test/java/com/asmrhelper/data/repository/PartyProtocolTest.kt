package com.asmrhelper.data.repository

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PartyProtocolTest {
    @Test fun invitationPreservesCaseAndLongUid() {
        val invite = PartyInvite("Aa-B_123", "99999999999999999")
        assertEquals(invite, PartyInvite.parse("一起听 ${invite.link()}"))
        assertNull(PartyInvite.parse("ABC123"))
        assertNull(PartyInvite.parse(invite.link().replace("163.com", "example.org")))
        assertNull(PartyInvite.parse(invite.link().replace("false", "true")))
        assertNull(PartyInvite.parse(invite.link().substringBefore("&inviterUid")))
    }

    @Test fun clockUsesMillisecondsAndClampsAtTrackEnd() {
        val info = JSONObject().put("playSong", JSONObject().put("songId", 420))
            .put("version", 9).put("playedTime", 3300).put("songDuration", 6000)
        val clock = PartyClock.read(info, 12000)
        assertEquals("420", clock.song)
        assertEquals(3800L, clock.positionAt(12500))
        assertEquals(5900L, clock.positionAt(18000))
        assertTrue(runCatching { PartyClock.read(info.put("playedTime", -1), 1) }.isFailure)
    }
}
