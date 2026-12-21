package com.asmrhelper.data.music.kugou

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.asmrhelper.domain.model.music.MusicLogin
import com.asmrhelper.domain.model.music.RemotePlaylist
import com.asmrhelper.domain.music.QrStep
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.security.KeyStore
import java.time.LocalDate
import java.time.ZoneId
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private object AccountVault {
    private const val alias = "nacre.kugou.login"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return store.getKey(alias, null) as? SecretKey ?: KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    fun seal(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(value.toByteArray()))
    }

    fun open(value: String): String {
        val input = Base64.getDecoder().decode(value)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, input, 0, 12))
        return String(cipher.doFinal(input, 12, input.size - 12), Charsets.UTF_8)
    }
}

internal enum class ClaimState { OFF, WAITING, RUNNING, ACCEPTED, DECLINED, UNKNOWN }

internal class KugouAccount(
    private val context: Context, http: OkHttpClient, initial: MusicLogin,
    private val save: (MusicLogin) -> Unit
) {
    private val prefs = context.getSharedPreferences("nacre_kugou", Context.MODE_PRIVATE)
    private val device = prefs.getString("device", null) ?: java.util.UUID.randomUUID().toString()
        .replace("-", "").also { prefs.edit().putString("device", it).apply() }
    private val api = KugouAccountApi(http, device)
    @Volatile private var login = initial
    val connected = MutableStateFlow(initial.uid.isNotBlank() && initial.cookie.isNotBlank())
    val enabled = MutableStateFlow(connected.value && prefs.getString("enabled", "") == initial.uid)
    val state = MutableStateFlow(if (enabled.value) ClaimState.WAITING else ClaimState.OFF)
    val syncFailed = MutableStateFlow(false)
    private val dailyLock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val nickname get() = login.nickname

    fun authorize() = flow<QrStep> {
        val before = login
        val key = api.key()?.takeIf { KugouCloud.accepted(it) }?.optJSONObject("data")?.optString("qrcode")
        if (key.isNullOrBlank() || key == "null" || key.length > 240) {
            emit(QrStep.Failed)
            return@flow
        }
        emit(QrStep.Ready("https://h5.kugou.com/apps/loginQRCode/html/index.html?qrcode=" +
            java.net.URLEncoder.encode(key, "UTF-8")))
        var failures = 0
        repeat(80) {
            delay(2000)
            val result = api.poll(key)
            val data = result?.takeIf { KugouCloud.accepted(it) }?.optJSONObject("data")
            when (data?.optInt("status", -1)) {
                0 -> { emit(QrStep.Expired); return@flow }
                1 -> failures = 0
                2 -> { failures = 0; emit(QrStep.Confirm) }
                4 -> {
                    val uid = data.optLong("userid")
                    val token = data.optString("token")
                    if (uid < 1 || token.isBlank() || token in listOf("0", "null")) {
                        emit(QrStep.Failed)
                        return@flow
                    }
                    val sealed = AccountVault.seal(token)
                    currentCoroutineContext().ensureActive()
                    val ok = synchronized(this@KugouAccount) {
                        if (login !== before) false else {
                            login = MusicLogin(sealed, data.optString("nickname").ifBlank { uid.toString() },
                                System.currentTimeMillis(), uid.toString())
                            save(login)
                            connected.value = true
                            true
                        }
                    }
                    emit(if (ok) QrStep.Success else QrStep.Failed)
                    return@flow
                }
                else -> if (++failures >= 3) { emit(QrStep.Failed); return@flow }
            }
        }
        emit(QrStep.Expired)
    }.flowOn(Dispatchers.IO).catch { emit(QrStep.Failed) }

    @Synchronized fun logout() {
        setAutomatic(false)
        login = MusicLogin()
        save(login)
        connected.value = false
        syncFailed.value = false
    }

    suspend fun playlists(): List<RemotePlaylist> = withContext(Dispatchers.IO) {
        val owner = login
        if (owner.uid.isEmpty()) return@withContext emptyList()
        val result = runCatching {
            val token = AccountVault.open(owner.cookie)
            KugouCloud.playlists(owner.uid) { page ->
                if (login === owner) api.lists(owner.uid, token, page) else null
            }
        }.getOrNull()
        currentCoroutineContext().ensureActive()
        if (login !== owner) return@withContext emptyList()
        syncFailed.value = result == null
        result.orEmpty()
    }

    suspend fun verify(): Boolean = withContext(Dispatchers.IO) {
        val owner = login
        if (owner.uid.isEmpty()) return@withContext false
        val data = api.lists(owner.uid, AccountVault.open(owner.cookie), 1)
        login === owner && KugouCloud.listRows(data) != null
    }

    suspend fun playlist(key: String): RemotePlaylist? = withContext(Dispatchers.IO) {
        val owner = login
        if (owner.uid.isBlank() || !key.startsWith("cloud:" + owner.uid + ":")) return@withContext null
        val id = key.substringAfterLast(':').toLongOrNull() ?: return@withContext null
        val token = AccountVault.open(owner.cookie)
        val tracks = KugouCloud.songs { page ->
            if (login === owner) api.tracks(owner.uid, token, id, page) else null
        } ?: return@withContext null
        if (login === owner) RemotePlaylist(key, "", songs = tracks) else null
    }

    @Synchronized fun setAutomatic(value: Boolean) {
        if (value && !connected.value) return
        enabled.value = value
        prefs.edit().putString("enabled", if (value) login.uid else "").apply()
        state.value = if (value) ClaimState.WAITING else ClaimState.OFF
        KugouDailyJob.schedule(context, value)
        if (value) checkToday()
    }

    fun checkToday() {
        if (enabled.value) scope.launch { claimToday() }
    }

    suspend fun claimToday() = dailyLock.withLock {
        val owner = login
        if (!enabled.value || owner.uid.isEmpty()) return@withLock
        val date = LocalDate.now(ZoneId.of("Asia/Shanghai")).toString()
        val key = "day_" + owner.uid
        if (prefs.getString(key, "") == date) {
            state.value = ClaimState.entries.find { it.name == prefs.getString("result_" + owner.uid, "") }
                ?: ClaimState.UNKNOWN
            return@withLock
        }
        val network = context.getSystemService(android.net.ConnectivityManager::class.java)
        val capabilities = network?.getNetworkCapabilities(network.activeNetwork)
        if (capabilities?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) != true)
            return@withLock
        val token = runCatching { AccountVault.open(owner.cookie) }.getOrNull()
        if (login !== owner || !enabled.value) return@withLock
        if (token == null || !prefs.edit().putString(key, date)
                .putString("result_" + owner.uid, ClaimState.UNKNOWN.name).commit()) {
            state.value = ClaimState.UNKNOWN
            return@withLock
        }
        state.value = ClaimState.RUNNING
        val reply = runCatching { api.daily(owner.uid, token, date) }.getOrNull()
        val result = when {
            reply == null -> ClaimState.UNKNOWN
            KugouCloud.accepted(reply) -> ClaimState.ACCEPTED
            else -> ClaimState.DECLINED
        }
        prefs.edit().putString("result_" + owner.uid, result.name).apply()
        if (login === owner && enabled.value) state.value = result
    }
}
