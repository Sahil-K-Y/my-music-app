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

private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fmusic.youtube.com%2F"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeMusicLoginScreen(
    onSignedIn: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var progress by remember { mutableIntStateOf(0) }
    var captured by remember { mutableStateOf(false) }
    var readyCookie by remember { mutableStateOf<String?>(null) }

    val readMergedCookies: () -> String? = {
        val cm = CookieManager.getInstance()
        cm.flush()
        val music = cm.getCookie("https://music.youtube.com").orEmpty()
        val yt = cm.getCookie("https://www.youtube.com").orEmpty()
        val map = linkedMapOf<String, String>()
        listOf(yt, music).forEach { raw ->
            raw.split(";").forEach { part ->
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

    val tryCaptureCookie: (String?) -> Unit = { url ->
        if (!captured && url != null && (url.contains("music.youtube.com") || url.contains("youtube.com"))) {
            val merged = readMergedCookies()
            if (YouTubeMusicAuthManager.hasAuthCookie(merged) && !merged.isNullOrBlank()) {
                readyCookie = merged
                if (url.contains("music.youtube.com") && !url.contains("accounts.google.com")) {
                    captured = true
                    onSignedIn(merged)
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
                    if (readyCookie != null) "Session ready — syncing…" else "Cookies stay on your device only",
                    color = if (readyCookie != null) SpotifyTokens.Green else SpotifyTokens.TextSecondary,
                    fontSize = 11.5.sp,
                )
            }
            if (readyCookie != null && !captured) {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val c = readyCookie ?: readMergedCookies()
                        if (!c.isNullOrBlank()) {
                            captured = true
                            onSignedIn(c)
                        }
                    },
                ) {
                    Text("Done", color = SpotifyTokens.Green, fontWeight = FontWeight.Bold)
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
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                tryCaptureCookie(request?.url?.toString())
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                tryCaptureCookie(url)
                            }
                        }
                        loadUrl(LOGIN_URL)
                    }
                },
            )
        }
    }
}
