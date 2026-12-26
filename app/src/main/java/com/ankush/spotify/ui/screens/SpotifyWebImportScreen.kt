package com.ankush.spotify.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ankush.spotify.data.SpotifyImportClient
import com.ankush.spotify.data.SpotifyTrackSeed
import com.ankush.spotify.ui.components.pressScale
import com.ankush.spotify.ui.theme.SpotifyTokens
import org.json.JSONObject

private const val SPOTIFY_LOGIN_URL =
    "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"

private const val EXTRACT_DOM_JS = """
(function() {
  try {
    var titleEl = document.querySelector('h1, [data-testid="entityTitle"] h1, [data-testid="entityTitle"]');
    var title = titleEl ? titleEl.innerText.trim() : document.title.replace(/\s*\|\s*Spotify.*$/i, '').trim();
    var rows = document.querySelectorAll('[data-testid="tracklist-row"], [role="row"]');
    var tracks = [];
    var seen = {};
    rows.forEach(function(row) {
      var link = row.querySelector('a[href*="/track/"]');
      if (!link) return;
      var t = link.innerText ? link.innerText.trim() : '';
      if (!t || seen[t + '|' + (row.innerText || '').slice(0, 40)]) return;
      var artistLinks = row.querySelectorAll('a[href*="/artist/"]');
      var artists = [];
      artistLinks.forEach(function(a) {
        var name = a.innerText ? a.innerText.trim() : '';
        if (name && artists.indexOf(name) === -1) artists.push(name);
      });
      var key = t + '|' + artists.join(',');
      if (seen[key]) return;
      seen[key] = true;
      tracks.push({ title: t, artist: artists.join(', ') });
    });
    return JSON.stringify({ title: title || 'Spotify Import', url: location.href, tracks: tracks });
  } catch (e) {
    return JSON.stringify({ title: 'Spotify Import', url: location.href, tracks: [] });
  }
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyWebImportScreen(
    onImportLink: (String) -> Unit,
    onImportScrapedTracks: (title: String, tracks: List<SpotifyTrackSeed>, intoLiked: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var progress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(SPOTIFY_LOGIN_URL) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val isCollectionPage = remember(currentUrl) {
        currentUrl.contains("/playlist/") ||
            currentUrl.contains("/album/") ||
            currentUrl.contains("/track/") ||
            currentUrl.contains("/collection/tracks")
    }
    val isLikedPage = remember(currentUrl) {
        currentUrl.contains("/collection/tracks")
    }
    val hasDirectLink = remember(currentUrl) {
        SpotifyImportClient.isSpotifyUrl(currentUrl)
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
                .height(58.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close", tint = Color.White)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Spotify Login & Import", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Open any playlist or Liked Songs → Import (plays ad-free via YT Music)",
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
        Box(Modifier.weight(1f).fillMaxWidth()) {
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
                            userAgentString =
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (!url.isNullOrBlank()) currentUrl = url
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                if (!url.isNullOrBlank()) currentUrl = url
                            }
                        }
                        loadUrl(SPOTIFY_LOGIN_URL)
                    }
                },
            )
        }

        // Bottom import bar inside Spotify WebView
        Row(
            Modifier
                .fillMaxWidth()
                .background(SpotifyTokens.Sheet)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        isLikedPage -> "Liked Songs page open"
                        hasDirectLink -> "Spotify playlist / album / song ready"
                        else -> "Sign in & open a playlist or Liked Songs"
                    },
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (isCollectionPage) "Audio streams ad-free via YouTube Music" else "Works for private & public playlists",
                    color = SpotifyTokens.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isCollectionPage) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SpotifyTokens.Green)
                        .pressScale(0.93f)
                        .clickable {
                            val wv = webViewRef
                            if (wv != null) {
                                wv.evaluateJavascript(EXTRACT_DOM_JS) { raw ->
                                    val decoded = decodeJsString(raw)
                                    val obj = decoded?.let { runCatching { JSONObject(it) }.getOrNull() }
                                    val arr = obj?.optJSONArray("tracks")
                                    val seeds = mutableListOf<SpotifyTrackSeed>()
                                    if (arr != null) {
                                        for (i in 0 until arr.length()) {
                                            val item = arr.optJSONObject(i) ?: continue
                                            val t = item.optString("title").trim()
                                            val a = item.optString("artist").trim()
                                            if (t.isNotBlank()) seeds += SpotifyTrackSeed(t, a)
                                        }
                                    }
                                    if (seeds.isNotEmpty()) {
                                        val plTitle = obj?.optString("title")?.ifBlank { "Spotify Import" } ?: "Spotify Import"
                                        onImportScrapedTracks(plTitle, seeds, isLikedPage)
                                    } else if (hasDirectLink) {
                                        onImportLink(currentUrl)
                                    }
                                }
                            } else if (hasDirectLink) {
                                onImportLink(currentUrl)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Download, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (isLikedPage) "Import Likes" else "Import",
                        color = Color.Black,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

private fun decodeJsString(raw: String?): String? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return runCatching {
        JSONObject("{\"v\":$raw}").getString("v")
    }.getOrNull()
}
