package dev.h1s97x.cnbpocket.ui.explore

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle
import java.net.URI

internal enum class PublicWebNavigation { IN_APP, EXTERNAL, BLOCKED }

private fun publicHttpsUri(url: String): URI? {
    if (url.any { it.isWhitespace() || it.isISOControl() || it == '\\' || Character.getType(it) == Character.FORMAT.toInt() } ||
        Regex("%(?:0[0-9a-f]|1[0-9a-f]|7f|5c)", RegexOption.IGNORE_CASE).containsMatchIn(url)) return null
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val host = uri.host ?: return null
    return uri.takeIf {
        it.scheme.equals("https", ignoreCase = true) && it.rawUserInfo == null &&
            (it.port == -1 || it.port == 443) &&
            (it.rawAuthority.equals(host, true) || it.rawAuthority.equals("$host:443", true))
    }
}

internal fun isPublicWebUrl(url: String): Boolean = publicHttpsUri(url)?.host?.let {
    it.equals("cnb.cool", true) || it.equals("docs.cnb.cool", true)
} == true

internal fun publicWebNavigation(url: String): PublicWebNavigation = when {
    isPublicWebUrl(url) -> PublicWebNavigation.IN_APP
    publicHttpsUri(url) != null -> PublicWebNavigation.EXTERNAL
    else -> PublicWebNavigation.BLOCKED
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PublicWebScreen(url: String, title: String, onBack: () -> Unit): Unit = key(url) {
    val valid = remember { isPublicWebUrl(url) }
    var web by remember { mutableStateOf<WebView?>(null) }
    val history = rememberSaveable(saver = Saver<Bundle, Bundle>(
        save = { web?.saveState(it); it }, restore = { it },
    )) { Bundle() }
    var current by rememberSaveable { mutableStateOf(if (valid) url else "") }
    var failure by rememberSaveable { mutableStateOf(if (valid) null else "仅支持 CNB 官方 HTTPS 公开网页") }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(100) }
    val uriHandler = LocalUriHandler.current
    fun back() { if (web?.canGoBack() == true) { failure = null; web?.goBack() } else onBack() }
    fun retry() {
        if (valid) { failure = null; notice = null; progress = 0
            web?.let { if (isPublicWebUrl(it.url.orEmpty())) it.reload() else it.loadUrl(current.ifEmpty { url }) }
        }
    }
    fun navigate(target: String): Boolean = when (publicWebNavigation(target)) {
        PublicWebNavigation.IN_APP -> false
        PublicWebNavigation.EXTERNAL -> { pending = target; true }
        PublicWebNavigation.BLOCKED -> { notice = "已阻止不安全或不支持的链接，仅允许 HTTPS"; true }
    }
    fun fail(message: String) { failure = message; progress = 100 }
    BackHandler(onBack = ::back)
    Scaffold(topBar = {
        TopAppBar(title = { TopBarTitle(title, publicHttpsUri(current)?.host ?: "尚未加载") },
            navigationIcon = { IconButton(onClick = ::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
            actions = {
                IconButton(onClick = ::retry, enabled = valid) { Icon(Icons.Default.Refresh, "刷新") }
                TextButton(onClick = { pending = current }, enabled = isPublicWebUrl(current)) {
                    Text("浏览器")
                }
            })
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (progress < 100 && failure == null) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { web?.stopLoading(); progress = 100; notice = "已停止加载，可刷新重试" }) { Text("停止加载") }
            }
            notice?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp)) }
            Box(Modifier.fillMaxSize()) {
                if (valid) AndroidView(modifier = Modifier.fillMaxSize(), factory = { context ->
                    WebView(context).apply {
                        web = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.setSupportMultipleWindows(false)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                                if (request.isForMainFrame) navigate(request.url.toString()) else !isPublicWebUrl(request.url.toString())
                            override fun onPageStarted(view: WebView, target: String, favicon: Bitmap?) {
                                if (navigate(target)) { view.stopLoading(); progress = 100; return }
                                current = target; failure = null; notice = null; progress = 0
                            }
                            override fun doUpdateVisitedHistory(view: WebView, target: String, isReload: Boolean) {
                                if (isPublicWebUrl(target)) current = target
                            }
                            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                if (request.isForMainFrame && request.url.toString() == current) fail("网页加载失败（${error.errorCode}），请检查网络后重试")
                            }
                            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                                if (request.isForMainFrame && request.url.toString() == current) fail("网页请求失败（HTTP ${response.statusCode}）")
                            }
                            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                                handler.cancel()
                                if (error.url == current) fail("网页证书校验失败，已拒绝连接")
                            }
                        }
                        val restored = restoreState(history)
                        if (restored == null || (0 until restored.size).any { !isPublicWebUrl(restored.getItemAtIndex(it).url.orEmpty()) }) {
                            clearHistory(); loadUrl(url)
                        } else current = restored.currentItem?.url.orEmpty()
                    }
                }, onRelease = { released ->
                    released.saveState(history)
                    if (web === released) web = null
                    released.stopLoading(); released.webChromeClient = null; released.webViewClient = WebViewClient(); released.destroy()
                    // 公开网页只用于免登录浏览，离开时清掉 WebView 会话与本地存储，避免残留登录态。
                    runCatching { CookieManager.getInstance().removeAllCookies(null) }
                    runCatching { android.webkit.WebStorage.getInstance().deleteAllData() }
                })
                failure?.let { message ->
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(message, color = MaterialTheme.colorScheme.error)
                            if (valid) TextButton(onClick = ::retry) { Text("重试") }
                        }
                    }
                }
            }
        }
    }
    pending?.let { target ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("在外部浏览器打开？") },
            text = { Text("即将离开应用，打开 ${publicHttpsUri(target)?.host.orEmpty()}。\n$target") },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("取消") } },
            confirmButton = { TextButton(onClick = {
                pending = null
                if (publicWebNavigation(target) != PublicWebNavigation.BLOCKED) {
                    runCatching { uriHandler.openUri(target) }.onFailure { notice = "无法打开外部浏览器" }
                }
            }) { Text("打开") } })
    }
}
