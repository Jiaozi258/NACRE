package com.asmrhelper.data.music.netease

import com.asmrhelper.domain.music.QrStep
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.flow
import org.json.JSONObject
import java.net.URLEncoder

internal fun NeteaseSession.qrLogin(
    wait: suspend () -> Unit = { delay(2000) },
    post: suspend (String, String, String) -> NeteaseReply
) = flow<QrStep> {
    val initial = login
    val start = post("/weapi/login/qrcode/unikey", """{"type":3}""", initial.cookie)
    val key = if (start.code == 200) JSONObject(start.body).optString("unikey") else ""
    if (key.isBlank() || key == "null" || key.length > 256) {
        emit(QrStep.Failed)
        return@flow
    }
    emit(QrStep.Ready("https://music.163.com/login?codekey=" + URLEncoder.encode(key, "UTF-8")))
    val request = JSONObject().put("key", key).put("type", 3).toString()
    var failures = 0
    repeat(90) {
        wait()
        val reply = post("/weapi/login/qrcode/client/login", request, initial.cookie)
        currentCoroutineContext().ensureActive()
        when (reply.code) {
            801 -> failures = 0
            802 -> {
                failures = 0
                emit(QrStep.Confirm)
            }
            803 -> {
                // The response must contain a fresh credential. Never reuse a pre-login cookie.
                val fresh = reply.mergedCookies(NeteaseJson.parseQrCookie(reply.body))
                val ok = signIn(fresh, NeteaseJson.parseLoginNickname(reply.body),
                    NeteaseJson.parseLoginUid(reply.body), initial)
                emit(if (ok) QrStep.Success else QrStep.Failed)
                return@flow
            }
            800 -> {
                emit(QrStep.Expired)
                return@flow
            }
            else -> if (++failures >= 3) {
                emit(QrStep.Failed)
                return@flow
            }
        }
    }
    emit(QrStep.Expired)
}
