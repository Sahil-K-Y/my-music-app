package com.ankush.spotify.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.ankush.spotify.core.network.HttpStack
import com.ankush.spotify.core.ytmusic.YtCapturedSession
import com.ankush.spotify.core.ytmusic.hasYouTubeAuthCookie
import com.ankush.spotify.core.ytmusic.normalizeDataSyncId
import com.ankush.spotify.ui.theme.SpColors
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

private const val MUSIC_ORIGIN = "https://music.youtube.com"
private const val YT_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&prompt=select_account&continue=https%3A%2F%2Fmusic.youtube.com%2F"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YtMusicLoginScreen(
    onCaptured: (YtCapturedSession) -> Unit,
    onClose: () -> Unit,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var onMusicPage by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Sign in, choose your account/channel, then tap Confirm") }

    Column(
        Modifier
            .fillMaxSize()
            .background(SpColors.Black)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.ArrowBack, "Close", tint = SpColors.White)
            }
            Column(Modifier.weight(1f)) {
                Text("YouTube Music Login", color = SpColors.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(statusText, color = SpColors.TextSecondary, fontSize = 11.sp, maxLines = 1)
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = {
                    val view = webViewRef ?: return@Button
                    val cm = CookieManager.getInstance()
                    cm.flush()
                    val merged = listOf(MUSIC_ORIGIN, "https://www.youtube.com", "https://youtube.com")
                        .mapNotNull { cm.getCookie(it) }
                        .flatMap { it.split(";") }
                        .map { it.trim() }
                        .filter { it.contains("=") }
                        .associateBy({ it.substringBefore("=") }, { it })
                        .values.joinToString("; ")
                    if (!hasYouTubeAuthCookie(merged)) {
                        statusText = "Please finish signing in first"
                        return@Button
                    }
                    view.evaluateJavascript(
                        """
                        (function(){
                          try {
                            if(!window.ytcfg || !window.ytcfg.get) return null;
                            function g(k){ var v = window.ytcfg.get(k); return (v===undefined||v===null||v==='')?null:String(v); }
                            return {
                              loggedIn: String(!!window.ytcfg.get('LOGGED_IN')),
                              pageId: g('DELEGATED_SESSION_ID'),
                              dataSyncId: g('DATASYNC_ID'),
                              authUser: g('SESSION_INDEX'),
                              visitorData: g('VISITOR_DATA'),
                              clientVersion: g('INNERTUBE_CLIENT_VERSION')
                            };
                          } catch(e){ return null; }
                        })()
                        """.trimIndent(),
                    ) { raw ->
                        val obj = runCatching { HttpStack.json.parseToJsonElement(raw).jsonObject }.getOrNull()
                        val loggedIn = (obj?.get("loggedIn") as? JsonPrimitive)?.contentOrNull == "true"
                        if (obj != null && loggedIn) {
                            val pageId = (obj["pageId"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                            val ds = pageId ?: normalizeDataSyncId((obj["dataSyncId"] as? JsonPrimitive)?.contentOrNull)
                            val authUser = (obj["authUser"] as? JsonPrimitive)?.contentOrNull
                            val visitor = (obj["visitorData"] as? JsonPrimitive)?.contentOrNull
                            val cver = (obj["clientVersion"] as? JsonPrimitive)?.contentOrNull
                            onCaptured(YtCapturedSession(merged, ds, pageId, authUser, visitor, cver))
                        } else {
                            // Still save valid cookie if user tapped Confirm on music.youtube.com
                            onCaptured(YtCapturedSession(merged))
                        }
                    }
                },
                enabled = onMusicPage,
                colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = HttpStack.DESKTOP_CHROME_UA.replace("Windows NT 10.0; Win64; x64", "Linux; Android 13")
                    cm.setAcceptThirdPartyCookies(this, true)
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            val ready = url?.startsWith(MUSIC_ORIGIN) == true
                            onMusicPage = ready
                            if (ready) statusText = "Tap Confirm to connect this profile"
                        }
                    }
                    webViewRef = this
                    loadUrl(YT_LOGIN_URL)
                }
            },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyLoginScreen(
    onCaptured: (String) -> Unit,
    onClose: () -> Unit,
) {
    var completed by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Sign in to your Spotify account") }

    Column(
        Modifier
            .fillMaxSize()
            .background(SpColors.Black)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.ArrowBack, "Close", tint = SpColors.White)
            }
            Column(Modifier.weight(1f)) {
                Text("Spotify Login", color = SpColors.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(statusText, color = SpColors.TextSecondary, fontSize = 11.sp, maxLines = 1)
            }
            Button(
                onClick = {
                    val spDc = extractSpDcCookie()
                    if (!spDc.isNullOrBlank()) {
                        completed = true
                        onCaptured(spDc)
                    } else {
                        statusText = "Sign in first so sp_dc cookie is available"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SpColors.Green, contentColor = Color.Black),
            ) {
                Text("Connect", fontWeight = FontWeight.Bold)
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    cm.setAcceptThirdPartyCookies(this, true)
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            val spDc = extractSpDcCookie()
                            if (!completed && !spDc.isNullOrBlank() && url?.contains("open.spotify.com") == true) {
                                completed = true
                                statusText = "Connected!"
                                onCaptured(spDc)
                            }
                        }
                    }
                    loadUrl("https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F")
                }
            },
        )
    }
}

private fun extractSpDcCookie(): String? {
    val cm = CookieManager.getInstance()
    cm.flush()
    val raw = listOf("https://open.spotify.com", "https://.spotify.com", "https://accounts.spotify.com")
        .mapNotNull { cm.getCookie(it) }
        .joinToString("; ")
    return raw.split(";")
        .map { it.trim() }
        .firstOrNull { it.startsWith("sp_dc=") }
        ?.removePrefix("sp_dc=")
        ?.takeIf { it.isNotBlank() }
}
