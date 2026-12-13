package com.asmrhelper.data.music.netease

import com.asmrhelper.domain.model.music.MusicLogin
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class NeteaseSessionTest {
    private val today = 8 * 86_400_000L
    private val old = MusicLogin("MUSIC_U=old; __csrf=a", "Name", 1000L)
    private val fresh = old.copy(uid = "42", refreshedAt = today)
    private val ok = NeteaseReply("""{"code":200,"profile":{"userId":42,"nickname":"User"}}""")
    private val rotated = NeteaseReply("""{"code":200}""", listOf("MUSIC_U=new==; Path=/; HttpOnly", "__csrf=b; Secure"))
    private val rejected = NeteaseReply("""{"code":301}""")

    @Test fun concurrentRequestsRenewOnceAndSurviveRestart() = runBlocking {
        var persisted = old
        var refreshes = 0
        val session = NeteaseSession(old, { persisted = it }, { path, body, cookie ->
            yield()
            when {
                path.endsWith("/refresh") -> { refreshes++; rotated }
                path.endsWith("/get") -> ok
                else -> {
                    assertEquals("MUSIC_U=new==; __csrf=b", cookie)
                    assertEquals("42", body)
                    NeteaseReply("private")
                }
            }
        }, { today })
        val results = List(3) { async { session.personal("list") { it } } }.awaitAll()
        assertEquals(listOf("private", "private", "private"), results)
        assertEquals(1, refreshes)
        assertEquals("User", persisted.nickname)
        assertEquals(old.loginTime, persisted.loginTime)
        assertEquals(today, persisted.refreshedAt)
        val restarted = NeteaseSession(persisted, {}, { _, _, _ -> error("redundant refresh") }, { today })
        restarted.refreshIfDue()
        assertTrue(restarted.isLoggedIn.value)
    }

    @Test fun stalePrivateRequestRetriesExactlyOnce() = runBlocking {
        var sends = 0
        val session = NeteaseSession(fresh, {}, { path, _, cookie ->
            when {
                path.endsWith("/refresh") -> rotated
                path.endsWith("/get") -> ok
                else -> {
                    sends++
                    if (cookie.contains("old")) rejected else NeteaseReply("private")
                }
            }
        }, { today })
        assertEquals("private", session.personal("daily"))
        assertEquals(2, sends)
    }

    @Test fun publicDataOrNetworkFailureCannotValidateOrEraseLogin() = runBlocking {
        for (body in listOf("", "bad", """{"code":500}""", """{"code":200,"result":[1]}""")) {
            val session = NeteaseSession(fresh, {}, { _, _, _ -> NeteaseReply(body) }, { today })
            assertFalse(session.verify())
            assertTrue(session.isLoggedIn.value)
            assertEquals(fresh, session.login)
        }
    }

    @Test fun confirmedExpiryAllowsReloginWithoutLosingNickname() = runBlocking {
        val session = NeteaseSession(fresh, {}, { path, _, _ ->
            if (path.endsWith("/refresh")) rejected else NeteaseReply("""{"code":200,"account":null,"profile":null}""")
        }, { today })
        assertFalse(session.verify())
        assertFalse(session.isLoggedIn.value)
        assertEquals(old.nickname, session.login.nickname)
        assertTrue(session.signIn("MUSIC_U=next", "New"))
        assertEquals("", session.login.uid)
        assertTrue(session.isLoggedIn.value)
    }

    @Test fun guestAndLateResponsesCannotOverwriteLogin() {
        val guest = MusicLogin()
        val session = NeteaseSession(guest, {}, { _, _, _ -> error("unexpected request") })
        assertFalse(session.signIn("__csrf=x; MUSIC_U=", ""))
        assertTrue(session.signIn("MUSIC_U=user", "User"))
        session.acceptGuest(guest, "MUSIC_A=guest")
        val user = session.login
        assertEquals("MUSIC_U=user", user.cookie)
        session.logout()
        session.acceptCookies(user, rotated)
        assertEquals(MusicLogin(), session.login)
    }

    @Test fun rotationKeepsMissingFieldsAndIgnoresAttributes() {
        val session = NeteaseSession(fresh, {}, { _, _, _ -> error("unexpected request") })
        session.acceptCookies(fresh, NeteaseReply("""{"code":200}""", listOf(
            "__csrf=new; Path=/", "MUSIC_U=; Max-Age=0", "irrelevant=1"
        )))
        assertEquals("MUSIC_U=old; __csrf=new", session.login.cookie)
    }

    @Test fun logoutDuringRefreshWins() = runBlocking {
        lateinit var session: NeteaseSession
        session = NeteaseSession(old, {}, { _, _, _ -> session.logout(); rotated }, { today })
        assertFalse(session.verify())
        assertEquals(MusicLogin(), session.login)
    }

    @Test fun refreshTimeoutDoesNotDiscardCredentials() = runBlocking {
        val session = NeteaseSession(fresh, {}, { path, _, _ ->
            if (path.endsWith("/refresh")) NeteaseReply("") else rejected
        }, { today })
        assertFalse(session.verify())
        assertEquals(fresh, session.login)
    }

    @Test fun cachedUidKeepsPlaylistsAvailableIfProfileLookupFails() = runBlocking {
        val session = NeteaseSession(old.copy(uid = "42"), {}, { path, body, _ ->
            if (path == "playlist") NeteaseReply(body) else NeteaseReply("")
        }, { today })
        assertEquals("42", session.personal("playlist") { it })
    }
}
