package com.asmrhelper.data.music.kugou

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.mozilla.javascript.BaseFunction
import org.mozilla.javascript.Context
import org.mozilla.javascript.Scriptable
import java.security.MessageDigest

// Keep the upstream request helpers isolated. No remote code, network, Java classes or WebView.
internal object KugouClient {
    private val script by lazy {
        checkNotNull(javaClass.getResourceAsStream("/com/asmrhelper/kugou/client.js"))
            .bufferedReader().use { it.readText() }
    }

    fun requestSignature(web: Boolean, params: Map<String, String>, body: String): String {
        val ctx = Context.enter()
        try {
            ctx.languageVersion = Context.VERSION_ES6
            ctx.setInterpretedMode(true)
            val scope = ctx.initSafeStandardObjects()
            scope.put("cryptoMd5", scope, object : BaseFunction() {
                override fun call(cx: Context, scope: Scriptable, receiver: Scriptable, args: Array<out Any>): Any {
                    val bytes = Context.toString(args[0]).toByteArray(Charsets.UTF_8)
                    return MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
                }
            })
            val input = ctx.newObject(scope)
            params.forEach { (k,v) -> input.put(k, input, v) }
            scope.put("paramsInput", scope, input)
            scope.put("bodyInput", scope, body)
            val function = if (web) "signatureWebParams" else "signatureAndroidParams"
            val runtime = "var process={env:{platform:'lite'}}; var Buffer={isBuffer: function(){return false;}};\n"
            return Context.toString(ctx.evaluateString(scope,
                runtime + script + "\n$function(paramsInput, bodyInput);", "client.js", 1, null))
        } finally { Context.exit() }
    }
}

internal class KugouAccountApi(http: OkHttpClient, private val device: String) {
    // No request redirects carrying account parameters and no replay of a claim after a timeout.
    private val client = http.newBuilder().followRedirects(false).retryOnConnectionFailure(false).build()

    suspend fun key() = call("/v2/qrcode", mapOf("appid" to "1001", "type" to "1", "plat" to "4",
        "srcappid" to "2919", "qrcode_txt" to "https://h5.kugou.com/apps/loginQRCode/html/index.html?appid=3116&"))

    suspend fun poll(key: String) = call("/v2/get_userinfo_qrcode", mapOf(
        "plat" to "4", "srcappid" to "2919", "qrcode" to key))

    suspend fun lists(uid: String, token: String, page: Int) = call("/v7/get_all_list",
        mapOf("userid" to uid, "token" to token, "plat" to "1"),
        JSONObject().put("userid", uid).put("token", token).put("total_ver", 979)
            .put("type", 2).put("page", page).put("pagesize", 30).toString())

    suspend fun tracks(uid: String, token: String, id: Long, page: Int) = call("/v4/get_list_all_file_v3",
        mapOf("userid" to uid, "token" to token),
        JSONObject().put("listid", id).put("userid", uid).put("token", token).put("type", 0)
            .put("page", page).put("pagesize", 100).put("area_code", 1)
            .put("allplatform", 1).put("show_cover", 1).toString())

    suspend fun daily(uid: String, token: String, date: String) =
        call("/youth/v1/recharge/receive_vip_listen_song",
            mapOf("userid" to uid, "token" to token, "source_id" to "90139", "receive_day" to date), "")

    private suspend fun call(path: String, extra: Map<String, String>, body: String? = null): JSONObject? =
        withContext(Dispatchers.IO) {
            val web = path.startsWith("/v2/")
            val host = if (web) "login-user.kugou.com" else "gateway.kugou.com"
            val now = (System.currentTimeMillis() / 1000).toString()
            val params = linkedMapOf("dfid" to "-", "mid" to device, "uuid" to "-", "appid" to "3116",
                "clientver" to "11440", "clienttime" to now).apply { putAll(extra) }
            val url = "https://$host$path".toHttpUrl().newBuilder()
            params.forEach { (k,v) -> url.addQueryParameter(k, v) }
            url.addQueryParameter("signature", KugouClient.requestSignature(web, params, body.orEmpty()))
            val request = Request.Builder().url(url.build()).header("mid", device).header("dfid", "-")
                .header("clienttime", now).header("User-Agent", "NACRE/Android")
            if (path.startsWith("/v7/") || path.startsWith("/v4/"))
                request.header("x-router", "cloudlist.service.kugou.com")
            if (body != null) {
                val mime = if (body.isEmpty()) "application/x-www-form-urlencoded" else "application/json"
                request.post(body.toRequestBody(mime.toMediaType()))
            }
            try {
                client.newCall(request.build()).execute().use {
                    if (!it.isSuccessful) null else JSONObject(it.body?.string().orEmpty())
                }
            } catch (_: java.io.IOException) { null }
              catch (_: org.json.JSONException) { null }
        }
}
