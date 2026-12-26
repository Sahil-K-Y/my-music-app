package com.ankush.spotify.data

import android.content.Context
import android.os.Environment
import com.ankush.spotify.model.AudioQuality
import com.ankush.spotify.model.DownloadState
import com.ankush.spotify.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    private val context: Context,
    private val db: LocalDatabase,
    private val engine: YouTubeMusicEngine,
    private val settings: SettingsStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val _active = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val active: StateFlow<Map<String, DownloadState>> = _active.asStateFlow()

    private val _downloadedIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedIds: StateFlow<Set<String>> = _downloadedIds.asStateFlow()

    private val downloadsDir: File by lazy {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        File(base, "offline").apply { mkdirs() }
    }

    init {
        refreshDownloadedIds()
    }

    fun refreshDownloadedIds() {
        val valid = db.getDownloads().filter { (_, path) -> File(path).exists() }.map { it.first.id }.toSet()
        _downloadedIds.value = valid
    }

    fun getLocalFileFor(songId: String): File? {
        val path = db.getDownloadedPath(songId) ?: return null
        val file = File(path)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun startDownload(song: Song, onFinished: () -> Unit = {}) {
        if (song.isLocal || _active.value[song.id]?.inProgress == true) return
        if (getLocalFileFor(song.id) != null) return

        _active.update { it + (song.id to DownloadState(song.id, 0f, true)) }
        scope.launch {
            runCatching {
                val resolved = engine.resolveAudioStream(song.id, settings.audioQuality.value)
                val ext = if (resolved.mimeType.contains("mp4", true)) "m4a" else "webm"
                val safeId = song.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val target = File(downloadsDir, "$safeId.$ext")
                val tmp = File(downloadsDir, "$safeId.$ext.part")

                val req = Request.Builder()
                    .url(resolved.url)
                    .header("User-Agent", OkHttpNewPipeDownloader.USER_AGENT)
                    .build()

                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code}")
                    val body = res.body ?: error("Empty stream body")
                    val total = body.contentLength()
                    var downloaded = 0L
                    var lastEmit = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(tmp).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (total > 0 && now - lastEmit > 150L) {
                                    lastEmit = now
                                    val p = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    _active.update { it + (song.id to DownloadState(song.id, p, true)) }
                                }
                            }
                        }
                    }
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) error("Could not save file")

                db.recordDownload(song, target.absolutePath)
                refreshDownloadedIds()
                _active.update { it - song.id }
                onFinished()
            }.onFailure { err ->
                _active.update {
                    it + (song.id to DownloadState(song.id, 0f, false, err.message ?: "Download failed"))
                }
            }
        }
    }

    fun deleteDownload(songId: String) {
        val path = db.getDownloadedPath(songId)
        if (path != null) {
            runCatching { File(path).delete() }
        }
        db.deleteDownloadRecord(songId)
        refreshDownloadedIds()
    }

    fun totalOfflineSizeBytes(): Long {
        return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearAllDownloads() {
        db.getDownloads().forEach { (song, path) ->
            runCatching { File(path).delete() }
            db.deleteDownloadRecord(song.id)
        }
        refreshDownloadedIds()
    }
}
