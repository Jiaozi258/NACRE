package com.asmrhelper.ui.profile
import com.asmrhelper.ui.theme.*

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.asImageBitmap
import com.asmrhelper.ui.theme.AppWindow as Dialog
import androidx.compose.ui.window.DialogProperties
import com.asmrhelper.domain.music.QrLogin
import com.asmrhelper.domain.music.QrStep
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.asmrhelper.ui.components.AppField as OutlinedTextField
import com.asmrhelper.ui.components.AppButton as Button
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.asmrhelper.R
import com.asmrhelper.domain.music.MusicSource
import com.asmrhelper.domain.music.WebLoginConfig
import com.asmrhelper.ui.theme.DarkSurface
import com.asmrhelper.ui.theme.DarkSurfaceVariant
import com.asmrhelper.ui.theme.LocalAccentColor
import com.asmrhelper.ui.theme.TextHint
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import com.asmrhelper.util.Cookies
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 登录 WebView 的默认移动端 User-Agent，避免音源返回桌面版登录页。 */
private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

@Composable
fun MusicLoginDialog(source: MusicSource, onDismiss: () -> Unit) {
    val web = source.webLogin
    val qrOnly = source is QrLogin && web == null && !source.supportsAccountLogin
    var tab by remember(source) { mutableIntStateOf(0) }
    var password by remember(source) { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false
    )) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(8.dp),
            contentAlignment = Alignment.Center) {
            Surface(Modifier.widthIn(max = 540.dp).fillMaxWidth().iosEntrance().iosGlass(24.dp,opaque=true),
                shape = RoundedCornerShape(24.dp), color = if (Ios) Color.Transparent else DarkSurface) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(source.displayNameRes), Modifier.weight(1f), color = TextPrimary)
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.common_cancel), color = TextSecondary)
                        }
                    }
                    if (source is QrLogin && !qrOnly) {
                        TabRow(selectedTabIndex = tab, containerColor = Color.Transparent,
                            contentColor = LocalAccentColor.current) {
                            listOf(R.string.login_account_sms, R.string.login_qr).forEachIndexed { i, label ->
                                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(label)) })
                            }
                        }
                    }
                    val scroll = Modifier.fillMaxWidth().weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                    when {
                        (tab == 1 || qrOnly) && source is QrLogin -> Column(scroll, horizontalAlignment = Alignment.CenterHorizontally) {
                            QrPanel(source, onDismiss)
                        }
                        source.supportsAccountLogin && (password || web == null) -> Column(scroll) {
                            AccountLoginPanel(source, onDismiss)
                            if (web != null) TextButton({ password = false }) { Text(stringResource(R.string.login_sms)) }
                        }
                        web != null -> {
                            if (source.supportsAccountLogin) {
                                TextButton({ password = true }) { Text(stringResource(R.string.login_password)) }
                            }
                            // WebView handles scrolling and zooming within the remaining keyboard-safe viewport.
                            WebLoginPanel(source, web, onDismiss, Modifier.fillMaxWidth().weight(1f))
                        }
                        else -> Text(stringResource(R.string.login_unsupported), color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun QrPanel(source: QrLogin, onDone: () -> Unit) {
    val context = LocalContext.current
    val concept = source is com.asmrhelper.data.music.kugou.KugouMusicSource
    val hint = if (concept) R.string.kg_scan else R.string.login_scan
    var attempt by remember { mutableIntStateOf(0) }
    var code by remember(attempt) { mutableStateOf<Bitmap?>(null) }
    var status by remember(attempt) { mutableIntStateOf(R.string.login_loading) }
    LaunchedEffect(source, attempt) {
        source.loginByQr().collect { step ->
            when (step) {
                is QrStep.Ready -> {
                    code = withContext(Dispatchers.Default) {
                        val matrix = QRCodeWriter().encode(step.url, BarcodeFormat.QR_CODE, 640, 640)
                        val pixels = IntArray(640 * 640) { if (matrix[it % 640, it / 640]) 0xff000000.toInt() else -1 }
                        Bitmap.createBitmap(pixels, 640, 640, Bitmap.Config.ARGB_8888)
                    }
                    status = hint
                }
                QrStep.Confirm -> status = if (concept) R.string.kg_confirm else R.string.login_authorize
                QrStep.Success -> {
                    Toast.makeText(context, R.string.login_success, Toast.LENGTH_SHORT).show()
                    onDone()
                }
                QrStep.Expired, QrStep.Failed -> {
                    code = null
                    status = if (step == QrStep.Expired) R.string.login_expired else if (concept) R.string.kg_fail else R.string.login_qr_error
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    code?.let { Image(it.asImageBitmap(), stringResource(hint), Modifier.size(224.dp)) }
    Text(stringResource(status), color = TextPrimary, modifier = Modifier.padding(10.dp))
    if (status != R.string.login_loading) TextButton({ attempt++ }) { Text(stringResource(R.string.login_refresh)) }
}

@Composable
private fun AccountLoginPanel(source: MusicSource, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LocalAccentColor.current,
        unfocusedBorderColor = DarkSurfaceVariant,
        focusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.3f),
        unfocusedContainerColor = DarkSurfaceVariant.copy(alpha = 0.3f),
        cursorColor = LocalAccentColor.current,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        unfocusedLabelColor = TextHint,
        focusedLabelColor = LocalAccentColor.current
    )

    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text(stringResource(R.string.login_account_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors,
            shape = RoundedCornerShape(10.dp)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.common_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors,
            shape = RoundedCornerShape(10.dp)
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                if (username.isBlank()) {
                    Toast.makeText(context, context.getString(R.string.login_enter_account), Toast.LENGTH_SHORT).show()
                    return@Button
                }
                if (password.isBlank()) {
                    Toast.makeText(context, context.getString(R.string.login_enter_password), Toast.LENGTH_SHORT).show()
                    return@Button
                }
                scope.launch {
                    loading = true
                    source.loginAccount(username, password).collect { result ->
                        loading = false
                        result.onSuccess {
                            Toast.makeText(context, context.getString(R.string.login_success), Toast.LENGTH_SHORT).show()
                            onDone()
                        }.onFailure { t ->
                            // 展示服务器返回的具体原因（如「需要验证码」），而非笼统的「登录失败」
                            val msg = t.message?.takeIf { it.isNotBlank() }
                                ?: context.getString(R.string.login_failed)
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = LocalAccentColor.current),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(if (loading) stringResource(R.string.login_in_progress) else stringResource(R.string.common_login))
        }
    }
}

@Composable
private fun WebLoginPanel(source: MusicSource, config: WebLoginConfig, onDone: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(context.getString(R.string.login_loading)) }

    // 轮询 WebView cookie，检测到任一鉴权键即完成登录（按 name 精确匹配，避免误命中子串）。
    var loginPageReady by remember(config) { mutableStateOf(false) }
    LaunchedEffect(config, loginPageReady) {
        if (!loginPageReady) return@LaunchedEffect
        while (true) {
            val all = CookieManager.getInstance().getCookie(config.cookieDomain) ?: ""
            if (config.cookieKeys.any { Cookies.select(all, setOf(it)).substringAfter('=', "").isNotBlank() }) {
                source.importLogin(Cookies.select(all, config.cookieKeys + config.companionKeys), "")
                if (!source.isLoggedIn.value) {
                    delay(800)
                    continue
                }
                Toast.makeText(context, context.getString(R.string.login_success), Toast.LENGTH_SHORT).show()
                onDone()
                break
            }
            delay(800)
        }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            // Some mobile login forms pin the submit button below a non-scrolling document.
            // Keep a full phone viewport for those forms and let the user pan the viewport itself.
            val sms = source is QrLogin
            val height = if (sms) maxOf(maxHeight, 640.dp) else maxHeight
            Box(if (sms) Modifier.verticalScroll(rememberScrollState()) else Modifier) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = config.userAgent != null
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            if (config.userAgent != null) CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            // 桌面登录页（如 QQ 音乐）需桌面 UA 才渲染「登录」入口；config.userAgent 为空时用移动 UA。
                            settings.userAgentString = config.userAgent ?: MOBILE_UA
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                                    if (!request.isForMainFrame) return false
                                    val uri = request.url
                                    val host = uri.host?.lowercase() ?: return true
                                    val domains = when (source.id) {
                                        "netease" -> listOf("163.com", "126.com", "netease.com")
                                        "qq" -> listOf("qq.com", "weixin.com")
                                        "bilibili" -> listOf("bilibili.com")
                                        else -> listOfNotNull(android.net.Uri.parse(config.url).host)
                                    }
                                    return uri.scheme != "https" || domains.none { host == it || host.endsWith(".$it") }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    status = context.getString(config.hintRes ?: R.string.login_qr_hint)
                                }
                            }
                            // 打开登录页前清空旧 Cookie，避免退出后再次扫码自动登回上个账号
                            // 等旧登录页的 Cookie 清理完成后再轮询，防止误导入旧账号。
                            CookieManager.getInstance().removeAllCookies {
                                post {
                                    if (isAttachedToWindow) {
                                        loadUrl(config.url)
                                        loginPageReady = true
                                    }
                                }
                            }
                        }
                    },
                    onRelease = { it.stopLoading(); it.destroy() },
                    modifier = Modifier.fillMaxWidth().height(height)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(status, color = TextSecondary, fontSize = 13.sp)
    }
}
