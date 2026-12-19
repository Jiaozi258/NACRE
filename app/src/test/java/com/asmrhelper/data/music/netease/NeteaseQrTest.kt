package com.asmrhelper.data.music.netease

import com.asmrhelper.domain.model.music.MusicLogin
import com.asmrhelper.domain.music.QrStep
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NeteaseQrTest {
    private val key = NeteaseReply("""{"code":200,"unikey":"abc+123"}""")
    private val ok = NeteaseReply("""{"code":803}""", listOf("MUSIC_U=fresh==; Path=/", "__csrf=q; Secure"))
    private val session = NeteaseSession(MusicLogin(), {}, { _, _, _ -> error("Unexpected request") })

    @Test fun onlyAuthorizationPublishesFreshCredentials() = runBlocking {
        val replies = listOf(key, NeteaseReply("""{"code":801}"""), NeteaseReply("""{"code":802}"""), ok).iterator()
        val states = session.qrLogin(wait = {}) { _, _, _ ->
            assertFalse(session.isLoggedIn.value)
            replies.next()
        }.toList()
        assertEquals("https://music.163.com/login?codekey=abc%2B123", (states.first() as QrStep.Ready).url)
        assertEquals(listOf(QrStep.Confirm, QrStep.Success), states.drop(1))
        assertEquals("MUSIC_U=fresh==; __csrf=q", session.login.cookie)
    }

    @Test fun noCookieNoLogin() = runBlocking {
        val steps = session.qrLogin(wait = {}) { path, _, _ ->
            if (path.endsWith("unikey")) key else NeteaseReply("""{"code":803}""")
        }.toList()
        assertEquals(QrStep.Failed, steps.last())
        assertFalse(session.isLoggedIn.value)
    }

    @Test fun expirationAndNetworkFailuresStop() = runBlocking {
        for ((reply, end) in listOf(NeteaseReply("""{"code":800}""") to QrStep.Expired,
            NeteaseReply("") to QrStep.Failed)) {
            var calls = 0
            val steps = session.qrLogin(wait = {}) { _, _, _ -> if (++calls == 1) key else reply }.toList()
            assertEquals(end, steps.last())
            assertTrue(calls <= 4)
        }
    }

    @Test fun dismissalAndAccountSwitchInvalidateRequests() = runBlocking {
        session.qrLogin(wait = { error("Must stop polling") }) { _, _, _ -> key }.take(1).toList()
        val steps = session.qrLogin(wait = {}) { path, _, _ ->
            if (path.endsWith("unikey")) key else {
                session.signIn("MUSIC_U=other", "Other")
                ok
            }
        }.toList()
        assertEquals(QrStep.Failed, steps.last())
        assertEquals("MUSIC_U=other", session.login.cookie)
    }
}
