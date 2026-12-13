package com.asmrhelper.data.music.netease

import com.asmrhelper.domain.model.music.MusicLogin
import com.asmrhelper.util.Cookies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

internal data class NeteaseReply(val body: String, val cookies: List<String> = emptyList()) {
    val code = NeteaseJson.parseCode(body)
    val rejected get() = code == 301 || code == 401

    fun mergedCookies(previous: String): String {
        val fields = cookies.map { it.substringBefore(';') }.filter { it.substringAfter('=', "").isNotBlank() }
        return Cookies.select((listOf(previous) + fields).joinToString("; "), setOf("MUSIC_U", "__csrf"))
    }
}

/** 串行续期，网络请求期间仍可退出或切换账号。过期响应不能覆盖新的登录。 */
internal class NeteaseSession(
    initial: MusicLogin,
    private val save: (MusicLogin) -> Unit,
    private val post: suspend (String, String, String) -> NeteaseReply,
    private val now: () -> Long = System::currentTimeMillis
) {
    @Volatile var login = initial
        private set
    private val loggedIn = MutableStateFlow(hasLogin(initial.cookie))
    val isLoggedIn = loggedIn.asStateFlow()
    private val mutex = Mutex()
    @Volatile private var lastAttempt: Long? = null

    @Synchronized
    private fun replace(expected: MusicLogin, next: MusicLogin): Boolean {
        if (login !== expected) return false
        if (expected.loginTime != next.loginTime) lastAttempt = null
        login = next
        save(next)
        loggedIn.value = hasLogin(next.cookie)
        return true
    }

    fun signIn(cookie: String, nickname: String, uid: String = "", expected: MusicLogin = login): Boolean {
        if (!hasLogin(cookie)) return false
        val time = now()
        return replace(expected, MusicLogin(cookie, nickname, time, uid, time))
    }

    fun logout() = replace(login, MusicLogin())

    fun acceptGuest(expected: MusicLogin, cookie: String) {
        if (expected.cookie.isBlank() && cookie.startsWith("MUSIC_A=")) {
            replace(expected, expected.copy(cookie = cookie))
        }
    }

    fun acceptCookies(expected: MusicLogin, reply: NeteaseReply) {
        if (reply.cookies.isEmpty() || reply.code != 200 || !hasLogin(expected.cookie)) return
        val updated = reply.mergedCookies(expected.cookie)
        if (updated != expected.cookie) replace(expected, expected.copy(cookie = updated))
    }

    private fun due(snapshot: MusicLogin) = now() - snapshot.refreshedAt !in 0L until DAY

    suspend fun refreshIfDue() {
        if (isLoggedIn.value && due(login)) verify(onlyIfDue = true)
    }

    /** 只有用户资料能证明登录有效。超时、限流或非预期响应都保留登录信息。 */
    suspend fun verify(onlyIfDue: Boolean = false, rejected: MusicLogin? = null): Boolean = mutex.withLock {
        var current = login
        if (!hasLogin(current.cookie)) return false
        if (rejected != null && current !== rejected) return true
        if (onlyIfDue) {
            if (!due(current) && current.uid.isNotBlank()) return true
            if (lastAttempt?.let { now() - it in 0L until 60_000L } == true) return current.uid.isNotBlank()
        }
        lastAttempt = now()
        var renew = due(current) || rejected != null
        var renewalConfirmed = false
        repeat(2) {
            if (renew) {
                val refresh = post(REFRESH, "{}", current.cookie)
                if (login !== current) return false
                renewalConfirmed = refresh.code == 200 || refresh.rejected
                if (refresh.code == 200) {
                    val next = current.copy(cookie = refresh.mergedCookies(current.cookie), refreshedAt = now())
                    if (!replace(current, next)) return false
                    current = next
                }
            }

            val account = post(ACCOUNT, "{}", current.cookie)
            if (login !== current) return false
            val uid = NeteaseJson.parseLoginUid(account.body)
            if (account.code == 200 && uid.toLongOrNull()?.let { it > 0 } == true) {
                val nickname = NeteaseJson.parseLoginNickname(account.body).ifBlank { current.nickname }
                val next = current.copy(cookie = account.mergedCookies(current.cookie), nickname = nickname, uid = uid)
                return next == current || replace(current, next)
            }
            val anonymous = account.code == 200 && JSONObject(account.body).let {
                it.has("account") && it.isNull("account") && it.isNull("profile")
            }
            if (!account.rejected && !anonymous) return false
            if (renew) {
                if (!renewalConfirmed) return false // 续期超时或限流，保留凭据供下次重试
                // 无效的会话不能继续用于私人请求，保留资料以便提示重新登录。
                replace(current, current.copy(cookie = "", uid = "", refreshedAt = 0L))
                return false
            }
            // 资料接口提前报告失效时，尝试一次续期并重新验证。
            renew = true
        }
        false
    }

    suspend fun personal(path: String, body: (String) -> String = { "{}" }): String {
        if (!isLoggedIn.value) return ""
        val owner = login.loginTime
        // 资料接口暂时不可用时，仍可用原有 UID 尝试私人接口。
        if (!verify(onlyIfDue = true) && login.uid.isBlank()) return ""
        repeat(2) { attempt ->
            val current = login
            if (current.loginTime != owner || !hasLogin(current.cookie)) return ""
            val reply = post(path, body(current.uid), current.cookie)
            if (!reply.rejected) {
                acceptCookies(current, reply)
                return if (current.loginTime == login.loginTime && isLoggedIn.value) reply.body else ""
            }
            if (attempt != 0 || !verify(rejected = current)) return ""
        }
        return ""
    }

    companion object {
        private const val DAY = 24 * 60 * 60 * 1000L
        private const val REFRESH = "/weapi/login/token/refresh"
        private const val ACCOUNT = "/weapi/w/nuser/account/get"
        fun hasLogin(raw: String) = Cookies.select(raw, setOf("MUSIC_U")).substringAfter('=', "").isNotBlank()
    }
}
