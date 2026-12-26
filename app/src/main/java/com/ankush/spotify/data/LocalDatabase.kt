package com.ankush.spotify.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.ankush.spotify.model.BrowseItem
import com.ankush.spotify.model.BrowseType
import com.ankush.spotify.model.Playlist
import com.ankush.spotify.model.Song

class LocalDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE liked_songs (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL DEFAULT '',
                artwork_url TEXT,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                local_uri TEXT,
                is_local INTEGER NOT NULL DEFAULT 0,
                liked_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE playlists (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                artwork_url TEXT,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE playlist_songs (
                playlist_id INTEGER NOT NULL,
                song_id TEXT NOT NULL,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL DEFAULT '',
                artwork_url TEXT,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                local_uri TEXT,
                is_local INTEGER NOT NULL DEFAULT 0,
                added_at INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, song_id),
                FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE downloads (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL DEFAULT '',
                artwork_url TEXT,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                file_path TEXT NOT NULL,
                downloaded_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE play_history (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL DEFAULT '',
                artwork_url TEXT,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                local_uri TEXT,
                is_local INTEGER NOT NULL DEFAULT 0,
                played_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE recent_searches (
                query TEXT PRIMARY KEY,
                searched_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE saved_collections (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL,
                artwork_url TEXT,
                type TEXT NOT NULL,
                url TEXT NOT NULL,
                saved_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS yt_playlist_map (
                local_id INTEGER PRIMARY KEY,
                remote_id TEXT NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS yt_playlist_map (
                local_id INTEGER PRIMARY KEY,
                remote_id TEXT NOT NULL
            )
            """.trimIndent(),
        )
    }

    // ---- Liked Songs ----
    fun getLikedSongs(): List<Song> {
        val list = mutableListOf<Song>()
        readableDatabase.rawQuery(
            "SELECT id, title, artist, album, artwork_url, duration_ms, local_uri, is_local FROM liked_songs ORDER BY liked_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list += Song(
                    id = c.getString(0),
                    title = c.getString(1),
                    artist = c.getString(2),
                    album = c.getString(3),
                    artworkUrl = c.getString(4),
                    durationMs = c.getLong(5),
                    localUri = c.getString(6),
                    isLocal = c.getInt(7) == 1,
                    sourceLabel = "Liked Songs",
                )
            }
        }
        return list
    }

    fun getLikedIds(): Set<String> {
        val set = mutableSetOf<String>()
        readableDatabase.rawQuery("SELECT id FROM liked_songs", null).use { c ->
            while (c.moveToNext()) set += c.getString(0)
        }
        return set
    }

    fun toggleLike(song: Song): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM liked_songs WHERE id = ?", arrayOf(song.id)).use { it.moveToFirst() }
        return if (exists) {
            db.delete("liked_songs", "id = ?", arrayOf(song.id))
            false
        } else {
            val cv = ContentValues().apply {
                put("id", song.id)
                put("title", song.title)
                put("artist", song.artist)
                put("album", song.album)
                put("artwork_url", song.artworkUrl)
                put("duration_ms", song.durationMs)
                put("local_uri", song.localUri)
                put("is_local", if (song.isLocal) 1 else 0)
                put("liked_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("liked_songs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    fun upsertLikedSong(song: Song, likedAtMs: Long = System.currentTimeMillis()) {
        val cv = ContentValues().apply {
            put("id", song.id)
            put("title", song.title)
            put("artist", song.artist)
            put("album", song.album)
            put("artwork_url", song.artworkUrl)
            put("duration_ms", song.durationMs)
            put("local_uri", song.localUri)
            put("is_local", if (song.isLocal) 1 else 0)
            put("liked_at", likedAtMs)
        }
        writableDatabase.insertWithOnConflict("liked_songs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---- Playlists ----
    fun getPlaylists(): List<Playlist> {
        val list = mutableListOf<Playlist>()
        readableDatabase.rawQuery(
            """
            SELECT p.id, p.name, p.description, p.artwork_url, p.created_at,
                   COUNT(ps.song_id) AS cnt,
                   (SELECT ps2.artwork_url FROM playlist_songs ps2 WHERE ps2.playlist_id = p.id AND ps2.artwork_url IS NOT NULL ORDER BY ps2.added_at DESC LIMIT 1) AS cover
            FROM playlists p
            LEFT JOIN playlist_songs ps ON p.id = ps.playlist_id
            GROUP BY p.id
            ORDER BY p.created_at DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list += Playlist(
                    id = c.getLong(0),
                    name = c.getString(1),
                    description = c.getString(2),
                    artworkUrl = c.getString(3) ?: c.getString(6),
                    createdAt = c.getLong(4),
                    songCount = c.getInt(5),
                )
            }
        }
        return list
    }

    fun createPlaylist(name: String, description: String = ""): Long {
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("description", description.trim())
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("playlists", null, cv)
    }

    fun renamePlaylist(id: Long, newName: String) {
        val cv = ContentValues().apply { put("name", newName.trim()) }
        writableDatabase.update("playlists", cv, "id = ?", arrayOf(id.toString()))
    }

    fun deletePlaylist(id: Long) {
        writableDatabase.delete("playlists", "id = ?", arrayOf(id.toString()))
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        val cv = ContentValues().apply {
            put("playlist_id", playlistId)
            put("song_id", song.id)
            put("title", song.title)
            put("artist", song.artist)
            put("album", song.album)
            put("artwork_url", song.artworkUrl)
            put("duration_ms", song.durationMs)
            put("local_uri", song.localUri)
            put("is_local", if (song.isLocal) 1 else 0)
            put("added_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("playlist_songs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: String) {
        writableDatabase.delete(
            "playlist_songs",
            "playlist_id = ? AND song_id = ?",
            arrayOf(playlistId.toString(), songId),
        )
    }

    fun getPlaylistSongs(playlistId: Long, playlistName: String): List<Song> {
        val list = mutableListOf<Song>()
        readableDatabase.rawQuery(
            """
            SELECT song_id, title, artist, album, artwork_url, duration_ms, local_uri, is_local
            FROM playlist_songs
            WHERE playlist_id = ?
            ORDER BY added_at DESC
            """.trimIndent(),
            arrayOf(playlistId.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list += Song(
                    id = c.getString(0),
                    title = c.getString(1),
                    artist = c.getString(2),
                    album = c.getString(3),
                    artworkUrl = c.getString(4),
                    durationMs = c.getLong(5),
                    localUri = c.getString(6),
                    isLocal = c.getInt(7) == 1,
                    sourceLabel = playlistName,
                )
            }
        }
        return list
    }

    // ---- Downloads ----
    fun recordDownload(song: Song, filePath: String) {
        val cv = ContentValues().apply {
            put("id", song.id)
            put("title", song.title)
            put("artist", song.artist)
            put("album", song.album)
            put("artwork_url", song.artworkUrl)
            put("duration_ms", song.durationMs)
            put("file_path", filePath)
            put("downloaded_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("downloads", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getDownloads(): List<Pair<Song, String>> {
        val list = mutableListOf<Pair<Song, String>>()
        readableDatabase.rawQuery(
            "SELECT id, title, artist, album, artwork_url, duration_ms, file_path FROM downloads ORDER BY downloaded_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val path = c.getString(6)
                list += Song(
                    id = c.getString(0),
                    title = c.getString(1),
                    artist = c.getString(2),
                    album = c.getString(3),
                    artworkUrl = c.getString(4),
                    durationMs = c.getLong(5),
                    localUri = "file://$path",
                    isLocal = true,
                    sourceLabel = "Downloads",
                ) to path
            }
        }
        return list
    }

    fun getDownloadedPath(songId: String): String? {
        return readableDatabase.rawQuery(
            "SELECT file_path FROM downloads WHERE id = ?",
            arrayOf(songId),
        ).use { if (it.moveToFirst()) it.getString(0) else null }
    }

    fun deleteDownloadRecord(songId: String) {
        writableDatabase.delete("downloads", "id = ?", arrayOf(songId))
    }

    // ---- Play History ----
    fun recordPlay(song: Song) {
        val cv = ContentValues().apply {
            put("id", song.id)
            put("title", song.title)
            put("artist", song.artist)
            put("album", song.album)
            put("artwork_url", song.artworkUrl)
            put("duration_ms", song.durationMs)
            put("local_uri", song.localUri)
            put("is_local", if (song.isLocal) 1 else 0)
            put("played_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("play_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        // Keep last 100 tracks
        writableDatabase.execSQL(
            "DELETE FROM play_history WHERE id NOT IN (SELECT id FROM play_history ORDER BY played_at DESC LIMIT 100)",
        )
    }

    fun getHistory(limit: Int = 50): List<Song> {
        val list = mutableListOf<Song>()
        readableDatabase.rawQuery(
            "SELECT id, title, artist, album, artwork_url, duration_ms, local_uri, is_local FROM play_history ORDER BY played_at DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list += Song(
                    id = c.getString(0),
                    title = c.getString(1),
                    artist = c.getString(2),
                    album = c.getString(3),
                    artworkUrl = c.getString(4),
                    durationMs = c.getLong(5),
                    localUri = c.getString(6),
                    isLocal = c.getInt(7) == 1,
                    sourceLabel = "Recently Played",
                )
            }
        }
        return list
    }

    fun clearHistory() {
        writableDatabase.delete("play_history", null, null)
    }

    // ---- Recent Searches ----
    fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val cv = ContentValues().apply {
            put("query", q)
            put("searched_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("recent_searches", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        writableDatabase.execSQL(
            "DELETE FROM recent_searches WHERE query NOT IN (SELECT query FROM recent_searches ORDER BY searched_at DESC LIMIT 20)",
        )
    }

    fun getRecentSearches(): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT query FROM recent_searches ORDER BY searched_at DESC LIMIT 20",
            null,
        ).use { c ->
            while (c.moveToNext()) list += c.getString(0)
        }
        return list
    }

    fun removeRecentSearch(query: String) {
        writableDatabase.delete("recent_searches", "query = ?", arrayOf(query))
    }

    fun clearRecentSearches() {
        writableDatabase.delete("recent_searches", null, null)
    }

    // ---- Saved Collections (Artists / Albums / Remote Playlists) ----
    fun toggleSaveCollection(item: BrowseItem): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM saved_collections WHERE id = ?", arrayOf(item.id)).use { it.moveToFirst() }
        return if (exists) {
            db.delete("saved_collections", "id = ?", arrayOf(item.id))
            false
        } else {
            val cv = ContentValues().apply {
                put("id", item.id)
                put("title", item.title)
                put("subtitle", item.subtitle)
                put("artwork_url", item.artworkUrl)
                put("type", item.type.name)
                put("url", item.url)
                put("saved_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("saved_collections", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    fun upsertSavedCollection(item: BrowseItem, savedAtMs: Long = System.currentTimeMillis()) {
        val cv = ContentValues().apply {
            put("id", item.id)
            put("title", item.title)
            put("subtitle", item.subtitle)
            put("artwork_url", item.artworkUrl)
            put("type", item.type.name)
            put("url", item.url)
            put("saved_at", savedAtMs)
        }
        writableDatabase.insertWithOnConflict("saved_collections", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getSavedCollections(): List<BrowseItem> {
        val list = mutableListOf<BrowseItem>()
        readableDatabase.rawQuery(
            "SELECT id, title, subtitle, artwork_url, type, url FROM saved_collections ORDER BY saved_at DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val type = runCatching { BrowseType.valueOf(c.getString(4)) }.getOrDefault(BrowseType.PLAYLIST)
                list += BrowseItem(
                    id = c.getString(0),
                    title = c.getString(1),
                    subtitle = c.getString(2),
                    artworkUrl = c.getString(3),
                    type = type,
                    url = c.getString(5),
                )
            }
        }
        return list
    }

    // ---- Remote YouTube Music Playlist Map ----
    fun setRemotePlaylistId(localId: Long, remoteId: String) {
        val cv = ContentValues().apply {
            put("local_id", localId)
            put("remote_id", remoteId.removePrefix("VL"))
        }
        writableDatabase.insertWithOnConflict("yt_playlist_map", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getRemotePlaylistId(localId: Long): String? {
        return readableDatabase.rawQuery(
            "SELECT remote_id FROM yt_playlist_map WHERE local_id = ?",
            arrayOf(localId.toString()),
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }

    fun deleteRemotePlaylistMap(localId: Long) {
        writableDatabase.delete("yt_playlist_map", "local_id = ?", arrayOf(localId.toString()))
    }

    companion object {
        private const val DB_NAME = "spotify_local.db"
        private const val DB_VERSION = 2
    }
}
