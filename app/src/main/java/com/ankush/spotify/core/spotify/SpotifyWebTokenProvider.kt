package com.ankush.spotify.core.spotify

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.ankush.spotify.core.network.HttpStack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

data class SpotifyWebTokens(
    val bearer: String,
    val clientToken: String?,
)

/**
 * Obtains genuine Spotify Web Player bearer & Client-Token credentials by
 * loading open.spotify.com inside a short-lived offscreen WebView with the
 * signed-in sp_dc cookie and observing its own /api/token response.
 */
class SpotifyWebTokenProvider(
    private val context: Context,
    private val authStore: SpotifyAuthStore,
) {
    private val mutex = Mutex()

    @Volatile private var cachedBearer: String? = null
    @Volatile private var bearerExpiresAtMs: Long = 0L
    @Volatile private var cachedClientId: String? = null
    @Volatile private var cachedClientToken: String? = null
    @Volatile private var clientTokenExpiresAtMs: Long = 0L
    @Volatile private var deviceId: String = UUID.randomUUID().toString().replace("-", "")

    private data class TokenMint(val token: String, val expiresAt: Long, val clientId: String?)

    fun invalidate() {
        cachedBearer = null
        bearerExpiresAtMs = 0L
        cachedClientId = null
        cachedClientToken = null
        clientTokenExpiresAtMs = 0L
    }

    suspend fun getTokens(): SpotifyWebTokens? {
        val spDc = authStore.spDc ?: return null
        val now = System.currentTimeMillis()
        val liveBearer = cachedBearer?.takeIf { now < bearerExpiresAtMs - 30_000L }
        if (liveBearer != null) {
            val ct = cachedClientToken?.takeIf { now < clientTokenExpiresAtMs - 30_000L }
                ?: withContext(Dispatchers.IO) { fetchClientToken() }
            return SpotifyWebTokens(liveBearer, ct)
        }

        return mutex.withLock {
            val againNow = System.currentTimeMillis()
            val reuse = cachedBearer?.takeIf { againNow < bearerExpiresAtMs - 30_000L }
            val mint = if (reuse != null) {
                TokenMint(reuse, bearerExpiresAtMs, cachedClientId)
            } else {
                withContext(Dispatchers.Main) { harvestInWebView(spDc) } ?: return@withLock null
            }
            cachedBearer = mint.token
            bearerExpiresAtMs = mint.expiresAt
            mint.clientId?.let { cachedClientId = it }
            val clientToken = cachedClientToken?.takeIf { againNow < clientTokenExpiresAtMs - 30_000L }
                ?: withContext(Dispatchers.IO) { fetchClientToken() }
            SpotifyWebTokens(mint.token, clientToken)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun harvestInWebView(spDc: String): TokenMint? {
        val deferred = CompletableDeferred<TokenMint?>()
        val cm = CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setCookie("https://open.spotify.com/", "sp_dc=$spDc; Domain=.spotify.com; Path=/; Secure")
            setCookie("https://accounts.spotify.com/", "sp_dc=$spDc; Domain=.spotify.com; Path=/; Secure")
            flush()
        }
        runCatching {
            val storage = WebStorage.getInstance()
            storage.deleteOrigin("https://open.spotify.com")
            storage.deleteOrigin("https://accounts.spotify.com")
        }

        val currentUrl = AtomicReference<String?>(null)
        var webView: WebView? = null
        return try {
            webView = WebView(context.applicationContext).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = SPOTIFY_UA
                cm.setAcceptThirdPartyCookies(this, true)
                webChromeClient = WebChromeClient()
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun reportToken(rawJson: String?) {
                        if (rawJson.isNullOrBlank() || deferred.isCompleted) return
                        if (!isSpotifyUrl(currentUrl.get())) return
                        runCatching {
                            val obj = HttpStack.json.parseToJsonElement(rawJson).jsonObject
                            val access = obj["accessToken"]?.jsonPrimitive?.contentOrNull
                            val isAnon = obj["isAnonymous"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: false
                            if (access.isNullOrBlank() || isAnon) return
                            val expiry = obj["accessTokenExpirationTimestampMs"]?.jsonPrimitive?.contentOrNull
                                ?.toLongOrNull()?.takeIf { it > System.currentTimeMillis() }
                                ?: (System.currentTimeMillis() + 3_600_000L)
                            val cid = obj["clientId"]?.jsonPrimitive?.contentOrNull
                            deferred.complete(TokenMint(access, expiry, cid))
                        }
                    }
                }, BRIDGE_NAME)

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = !isSpotifyUrl(url)

                    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                        currentUrl.set(url)
                        view.evaluateJavascript(INTERCEPT_JS, null)
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        currentUrl.set(url)
                        view.evaluateJavascript(INTERCEPT_JS, null)
                    }
                }
                loadUrl("https://open.spotify.com/")
            }
            withTimeoutOrNull(22_000L) { deferred.await() }
        } catch (_: Exception) {
            null
        } finally {
            runCatching {
                webView?.removeJavascriptInterface(BRIDGE_NAME)
                webView?.stopLoading()
                webView?.destroy()
            }
        }
    }

    private fun fetchClientToken(): String? {
        val clientId = cachedClientId ?: return null
        val payload = """
            {"client_data":{"client_version":"1.2.52.442.g04d63218","client_id":"$clientId","js_sdk_data":{"device_brand":"unknown","device_model":"unknown","os":"android","os_version":"${Build.VERSION.RELEASE.orEmpty()}","device_id":"$deviceId","device_type":"smartphone"}}}
        """.trimIndent()
        val req = Request.Builder()
            .url("https://clienttoken.spotify.com/v1/clienttoken")
            // Spotify rejects application/json; charset=utf-8 here — send bare bytes.
            .post(payload.toByteArray(Charsets.UTF_8).toRequestBody("application/json".toMediaType()))
            .header("Accept", "application/json")
            .header("User-Agent", SPOTIFY_UA)
            .build()
        return runCatching {
            HttpStack.okHttp.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string().orEmpty()
                val root = HttpStack.json.parseToJsonElement(body).jsonObject
                if (root["response_type"]?.jsonPrimitive?.contentOrNull != "RESPONSE_GRANTED_TOKEN_RESPONSE") {
                    return@use null
                }
                val granted = root["granted_token"]?.jsonObject ?: return@use null
                val tok = granted["token"]?.jsonPrimitive?.contentOrNull ?: return@use null
                val expiresSec = granted["expires_after_seconds"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 3600L
                cachedClientToken = tok
                clientTokenExpiresAtMs = System.currentTimeMillis() + expiresSec * 1000L
                tok
            }
        }.getOrNull()
    }

    private fun isSpotifyUrl(url: String?): Boolean {
        val host = runCatching { URI(url ?: return false).host?.lowercase() }.getOrNull() ?: return false
        return host == "open.spotify.com" || host == "accounts.spotify.com" || host.endsWith(".spotify.com")
    }

    companion object {
        const val SPOTIFY_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        private const val BRIDGE_NAME = "SpTokenBridge"
        private val INTERCEPT_JS = """
            (function(){
              if(window.__spHookInstalled) return;
              window.__spHookInstalled = true;
              function match(u){ try { return String(u).indexOf('/api/token') !== -1; } catch(e){ return false; } }
              function send(t){ try { $BRIDGE_NAME.reportToken(t); } catch(e){} }
              var origFetch = window.fetch;
              if(origFetch){
                window.fetch = function(input){
                  var u = (input && input.url) ? input.url : input;
                  var p = origFetch.apply(this, arguments);
                  if(match(u)){ p.then(function(r){ r.clone().text().then(send).catch(function(){}); }).catch(function(){}); }
                  return p;
                };
              }
              var origOpen = XMLHttpRequest.prototype.open;
              XMLHttpRequest.prototype.open = function(m, u){ this.__spUrl = u; return origOpen.apply(this, arguments); };
              var origSend = XMLHttpRequest.prototype.send;
              XMLHttpRequest.prototype.send = function(){
                var self = this;
                self.addEventListener('load', function(){ if(match(self.__spUrl)) send(self.responseText); });
                return origSend.apply(this, arguments);
              };
            })();
        """.trimIndent()
    }
}
