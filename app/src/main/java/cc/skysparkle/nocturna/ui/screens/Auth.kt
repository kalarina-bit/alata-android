package cc.skysparkle.nocturna.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import cc.skysparkle.nocturna.BuildConfig
import cc.skysparkle.nocturna.R
import cc.skysparkle.nocturna.data.Api
import cc.skysparkle.nocturna.ui.LocalApp
import cc.skysparkle.nocturna.ui.openUrl
import cc.skysparkle.nocturna.ui.theme.Nx
import kotlinx.coroutines.launch
import java.security.SecureRandom

/** Одноразовый код: сайт вернёт его вместе с ключом, чужой ответ не примется */
private fun newState(): String {
    val b = ByteArray(24); SecureRandom().nextBytes(b)
    return android.util.Base64.encodeToString(b, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)
}

/**
 * Вход и регистрация во встроенном окне с сайтом.
 * Пользователь входит как обычно (с проверкой Turnstile), подтверждает доступ, и сайт
 * отправляет ключ на адрес nocturna-app://auth — его ловит это окно. Пароль приложению не виден.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AuthScreen(register: Boolean, done: () -> Unit) {
    val app = LocalApp.current!!
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val server = app.settings.state.value.server.trimEnd('/')
    val host = remember(server) { Uri.parse(server).host }
    val state = remember { newState() }
    val start = remember {
        val authorize = "/app/authorize?state=$state"
        if (register) "$server/register?next=${Uri.encode(authorize)}" else "$server$authorize"
    }
    var progress by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var web by remember { mutableStateOf<WebView?>(null) }

    BackHandler { if (web?.canGoBack() == true) web?.goBack() else done() }

    fun finish(uri: Uri) {
        if (uri.getQueryParameter("state") != state) { error = "state"; return }
        val token = uri.getQueryParameter("token")
        if (token.isNullOrBlank()) { done(); return } // «Отмена» на сайте
        scope.launch {
            try {
                val s = app.settings.state.value
                val me = Api(app.http) { Api.Config(s.server, null, s.mature, token) }.me()
                app.settings.signIn(token, me)
                app.api.clearCache()
                done()
            } catch (e: Exception) { error = e.message }
        }
    }

    Column(Modifier.fillMaxSize().background(Nx.Bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = done) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
            Icon(Icons.Rounded.Lock, null, tint = Nx.Ok, modifier = Modifier.size(14.dp))
            Column(Modifier.padding(start = 6.dp)) {
                Text(title.ifBlank { stringResource(if (register) R.string.create_account else R.string.sign_in) }, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(host.orEmpty(), style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, drawStopIndicator = {}, modifier = Modifier.fillMaxWidth(), color = Nx.Rose2, trackColor = Nx.Bg)
        }
        if (error != null) Text(stringResource(R.string.sign_in_failed), color = Nx.Err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                CookieManager.getInstance().setAcceptCookie(true)
                WebView(c).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#0D0B17"))
                    settings.javaScriptEnabled = true       // нужно для проверки Turnstile
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.userAgentString = settings.userAgentString + " NocturnaAndroid/${BuildConfig.VERSION_NAME}"
                    webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onProgressChanged(view: WebView, p: Int) { progress = p }
                        override fun onReceivedTitle(view: WebView, t: String?) { title = t?.substringBefore(" — ")?.substringBefore(" | ").orEmpty() }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val u = request.url
                            if (u.scheme == "nocturna-app") { finish(u); return true }
                            if (u.host != host) { ctx.openUrl(u.toString()); return true }  // чужие сайты — в браузере
                            return false
                        }
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            if (url?.startsWith("nocturna-app:") == true) { view.stopLoading(); finish(Uri.parse(url)) }
                        }
                    }
                    loadUrl(start)
                    web = this
                }
            },
        )
    }
}

/** Выход: ключ отзывается на сервере, куки сайта во встроенном окне стираются */
suspend fun signOut(app: cc.skysparkle.nocturna.NocturnaApp) {
    app.api.revoke()
    app.settings.signOut()
    app.api.clearCache()
    runCatching { CookieManager.getInstance().removeAllCookies(null) }
}
