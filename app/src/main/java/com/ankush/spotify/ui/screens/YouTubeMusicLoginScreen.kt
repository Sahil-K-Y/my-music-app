package com.ankush.spotify.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ankush.spotify.data.YouTubeMusicAuthManager
import com.ankush.spotify.ui.theme.SpotifyTokens
import org.json.JSONObject

data class YtSessionPayload(
    val cookie: String,
    val visitorData: String? = null,
    val dataSyncId: String? = null,
    val clientVersion: String? = null,
    val authUser: String? = null,
    val pageId: String? = null,
)

private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F"

private const val EXTRACT_YTCFG_JS = """
(function() {
  try {
    var d = (window.ytcfg && window.ytcfg.data_) ? window.ytcfg.data_ : {};
    var g = function(k) { return (d[k] !== undefined && d[k] !== null) ? String(d[k]) : ""; };
    return JSON.stringify({
      visitorData: g("VISITOR_DATA"),
      dataSyncId: g("DATASYNC_ID"),
      clientVersion: g("INNERTUBE_CLIENT_VERSION"),
      authUser: g("SESSION_INDEX"),
      pageId: g("DELEGATED_SESSION_ID")
    });
  } catch (e) {
    return "{}";
  }
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeMusicLoginScreen(
    onSignedIn: (YtSessionPayload) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var progress by remember { mutableIntStateOf(0) }
    var captured by remember { mutableStateOf(false) }
    var readyCookie by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val readMergedCookies: () -> String? = {
        val cm = CookieManager.getInstance()
        cm.flush()
        val urls = listOf("https://music.youtube.com", "https://www.youtube.com", "https://youtube.com")
        val map = linkedMapOf<String, String>()
        urls.forEach { target ->
            cm.getCookie(target).orEmpty().split(";").forEach { part ->
                val idx = part.indexOf('=')
                if (idx > 0) {
                    val k = part.substring(0, idx).trim()
                    val v = part.substring(idx + 1).trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
                }
            }
        }
        if (map.isEmpty()) null else map.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    val finishWithConfig: (WebView?, String) -> Unit = { wv, cookieStr ->
        if (!captured) {
            if (wv != null) {
                wv.evaluateJavascript(EXTRACT_YTCFG_JS) { raw ->
                    if (captured) return@evaluateJavascript
                    captured = true
                    val decoded = runCatching {
                        if (raw.isNullOrBlank() || raw == "null") null
                        else JSONObject("{\"v\":$raw}").getString("v")
                    }.getOrNull()
                    val obj = decoded?.let { runCatching { JSONObject(it) }.getOrNull() }
                    onSignedIn(
                        YtSessionPayload(
                            cookie = cookieStr,
                            visitorData = obj?.optString("visitorData")?.takeIf { it.isNotBlank() },
                            dataSyncId = obj?.optString("dataSyncId")?.takeIf { it.isNotBlank() },
                            clientVersion = obj?.optString("clientVersion")?.takeIf { it.isNotBlank() },
                            authUser = obj?.optString("authUser")?.takeIf { it.isNotBlank() },
                            pageId = obj?.optString("pageId")?.takeIf { it.isNotBlank() },
                        ),
                    )
                }
            } else {
                captured = true
                onSignedIn(YtSessionPayload(cookie = cookieStr))
            }
        }
    }

    val inspectPage: (WebView?, String?) -> Unit = { wv, url ->
        if (!captured && url != null && (url.contains("music.youtube.com") || url.contains("youtube.com"))) {
            val merged = readMergedCookies()
            if (YouTubeMusicAuthManager.hasAuthCookie(merged) && !merged.isNullOrBlank()) {
                readyCookie = merged
                val onMusicHome = url.contains("music.youtube.com") &&
                    !url.contains("accounts.google.com") &&
                    !url.contains("ServiceLogin") &&
                    !url.contains("CheckCookie")
                if (onMusicHome) {
                    // Let ytcfg & cookies finish settling on music.youtube.com
                    wv?.postDelayed({
                        if (!captured) {
                            val latest = readMergedCookies() ?: merged
                            finishWithConfig(wv, latest)
                        }
                    }, 900L)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpotifyTokens.Sheet)
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Sign in to YouTube Music", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (readyCookie != null) "Session detected — connecting…" else "Pick your Google account (saved locally only)",
                    color = if (readyCookie != null) SpotifyTokens.Green else SpotifyTokens.TextSecondary,
                    fontSize = 11.5.sp,
                )
            }
            if (readyCookie != null && !captured) {
                TextButton(
                    onClick = {
                        val c = readMergedCookies() ?: readyCookie
                        if (!c.isNullOrBlank()) {
                            finishWithConfig(webViewRef, c)
                        }
                    },
                ) {
                    Text("Connect", color = SpotifyTokens.Green, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = SpotifyTokens.Green,
                trackColor = Color(0xFF1A1A1A),
                modifier = Modifier.fillMaxWidth().height(2.dp),
            )
        }
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    CookieManager.getInstance().setAcceptCookie(true)
                    WebView(ctx).apply {
                        webViewRef = this
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                inspectPage(view, request?.url?.toString())
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                inspectPage(view, url)
                            }
                        }
                        loadUrl(LOGIN_URL)
                    }
                },
            )
        }
    }
}
