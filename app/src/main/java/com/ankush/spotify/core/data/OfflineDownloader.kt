package com.ankush.spotify.core.data

import android.content.Context
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.network.HttpStack
import com.ankush.spotify.core.ytmusic.StreamEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

/**
 * Downloads resolved audio streams directly into app-private storage so
 * saved songs play instantaneously without network access.
 */
class OfflineDownloader(
    context: Context,
    private val db: AppDatabase,
    private val streamEngine: StreamEngine,
) {
    private val dir = File(context.applicationContext.filesDir, "downloads").apply { mkdirs() }

    private val _activeIds = MutableStateFlow<Set<String>>(emptySet())
    val activeIds: StateFlow<Set<String>> = _activeIds.asStateFlow()

    fun isDownloaded(id: String): Boolean {
        val path = db.getDownloadPath(id) ?: return false
        return File(path).exists()
    }

    fun localFileFor(id: String): File? {
        val path = db.getDownloadPath(id) ?: return null
        return File(path).takeIf { it.isFile && it.length() > 1024L }
    }

    suspend fun download(track: Track): Result<File> = withContext(Dispatchers.IO) {
        if (track.id in _activeIds.value) return@withContext Result.failure(IllegalStateException("Already downloading"))
        _activeIds.value = _activeIds.value + track.id
        try {
            val stream = streamEngine.resolve(track.id)
            val ext = if (stream.mimeType?.contains("mp4", true) == true) "m4a" else "webm"
            val target = File(dir, "${track.id}.$ext")
            val tmp = File(dir, "${track.id}.part")

            val req = Request.Builder()
                .url(stream.url)
                .apply { stream.headers.forEach { (k, v) -> header(k, v) } }
                .build()
            HttpStack.okHttp.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Download failed (HTTP ${res.code})")
                val body = res.body ?: error("Empty download body")
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            if (tmp.length() < 1024L) {
                tmp.delete()
                error("Downloaded file was incomplete")
            }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
            db.saveDownload(track, target.absolutePath)
            Result.success(target)
        } catch (e: Exception) {
            File(dir, "${track.id}.part").delete()
            Result.failure(e)
        } finally {
            _activeIds.value = _activeIds.value - track.id
        }
    }

    fun remove(id: String) {
        db.getDownloadPath(id)?.let { File(it).delete() }
        db.deleteDownload(id)
    }

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
        db.getDownloads().forEach { db.deleteDownload(it.id) }
    }
}
