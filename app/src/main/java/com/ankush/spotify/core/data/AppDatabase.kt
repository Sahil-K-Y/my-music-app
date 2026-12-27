package com.ankush.spotify.core.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.ankush.spotify.core.model.BrowseCard
import com.ankush.spotify.core.model.ItemKind
import com.ankush.spotify.core.model.Track

class AppDatabase(context: Context) : SQLiteOpenHelper(context.applicationContext, "spotify_local.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE liked_tracks(
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                artist_id TEXT,
                album TEXT,
                album_id TEXT,
                duration_ms INTEGER NOT NULL,
                artwork_url TEXT,
                is_explicit INTEGER NOT NULL DEFAULT 0,
                added_at INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE history_tracks(
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                artist_id TEXT,
                album TEXT,
                duration_ms INTEGER NOT NULL,
                artwork_url TEXT,
                played_at INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE playlists(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                artwork_url TEXT,
                remote_id TEXT,
                updated_at INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE playlist_tracks(
                playlist_id INTEGER NOT NULL,
                track_id TEXT NOT NULL,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                artist_id TEXT,
                album TEXT,
                duration_ms INTEGER NOT NULL,
                artwork_url TEXT,
                set_video_id TEXT,
                position INTEGER NOT NULL,
                PRIMARY KEY(playlist_id, track_id)
            )""",
        )
        db.execSQL(
            """CREATE TABLE saved_cards(
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL,
                artwork_url TEXT,
                kind TEXT NOT NULL,
                playlist_id TEXT,
                owner TEXT,
                saved_at INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE downloads(
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                artist_id TEXT,
                album TEXT,
                duration_ms INTEGER NOT NULL,
                artwork_url TEXT,
                local_path TEXT NOT NULL,
                downloaded_at INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE search_history(
                query TEXT PRIMARY KEY,
                searched_at INTEGER NOT NULL
            )""",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // ---- Liked tracks -------------------------------------------------------

    fun isLiked(id: String): Boolean {
        readableDatabase.rawQuery("SELECT 1 FROM liked_tracks WHERE id=? LIMIT 1", arrayOf(id)).use {
            return it.moveToFirst()
        }
    }

    fun getLikedIds(): Set<String> {
        val out = HashSet<String>()
        readableDatabase.rawQuery("SELECT id FROM liked_tracks", null).use { c ->
            while (c.moveToNext()) out += c.getString(0)
        }
        return out
    }

    fun getLikedTracks(): List<Track> {
        val out = mutableListOf<Track>()
        readableDatabase.rawQuery("SELECT * FROM liked_tracks ORDER BY added_at DESC", null).use { c ->
            while (c.moveToNext()) {
                out += Track(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    artist = c.getString(c.getColumnIndexOrThrow("artist")),
                    artistId = c.getString(c.getColumnIndexOrThrow("artist_id")),
                    album = c.getString(c.getColumnIndexOrThrow("album")),
                    albumId = c.getString(c.getColumnIndexOrThrow("album_id")),
                    durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                    artworkUrl = c.getString(c.getColumnIndexOrThrow("artwork_url")),
                    isExplicit = c.getInt(c.getColumnIndexOrThrow("is_explicit")) == 1,
                    addedAtMs = c.getLong(c.getColumnIndexOrThrow("added_at")),
                )
            }
        }
        return out
    }

    fun setLiked(track: Track, liked: Boolean) {
        if (liked) {
            val cv = ContentValues().apply {
                put("id", track.id)
                put("title", track.title)
                put("artist", track.artist)
                put("artist_id", track.artistId)
                put("album", track.album)
                put("album_id", track.albumId)
                put("duration_ms", track.durationMs)
                put("artwork_url", track.artworkUrl)
                put("is_explicit", if (track.isExplicit) 1 else 0)
                put("added_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict("liked_tracks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        } else {
            writableDatabase.delete("liked_tracks", "id=?", arrayOf(track.id))
        }
    }

    fun replaceLikedTracks(tracks: List<Track>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("liked_tracks", null, null)
            val base = System.currentTimeMillis()
            tracks.forEachIndexed { idx, track ->
                val cv = ContentValues().apply {
                    put("id", track.id)
                    put("title", track.title)
                    put("artist", track.artist)
                    put("artist_id", track.artistId)
                    put("album", track.album)
                    put("album_id", track.albumId)
                    put("duration_ms", track.durationMs)
                    put("artwork_url", track.artworkUrl)
                    put("is_explicit", if (track.isExplicit) 1 else 0)
                    put("added_at", base - idx)
                }
                db.insertWithOnConflict("liked_tracks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---- Listening history --------------------------------------------------

    fun recordPlay(track: Track) {
        val cv = ContentValues().apply {
            put("id", track.id)
            put("title", track.title)
            put("artist", track.artist)
            put("artist_id", track.artistId)
            put("album", track.album)
            put("duration_ms", track.durationMs)
            put("artwork_url", track.artworkUrl)
            put("played_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("history_tracks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getHistory(limit: Int = 60): List<Track> {
        val out = mutableListOf<Track>()
        readableDatabase.rawQuery("SELECT * FROM history_tracks ORDER BY played_at DESC LIMIT ?", arrayOf(limit.toString())).use { c ->
            while (c.moveToNext()) {
                out += Track(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    artist = c.getString(c.getColumnIndexOrThrow("artist")),
                    artistId = c.getString(c.getColumnIndexOrThrow("artist_id")),
                    album = c.getString(c.getColumnIndexOrThrow("album")),
                    durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                    artworkUrl = c.getString(c.getColumnIndexOrThrow("artwork_url")),
                    addedAtMs = c.getLong(c.getColumnIndexOrThrow("played_at")),
                )
            }
        }
        return out
    }

    // ---- Local playlists ----------------------------------------------------

    fun createPlaylist(name: String, description: String = "", remoteId: String? = null, artworkUrl: String? = null): Long {
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("description", description)
            put("remote_id", remoteId)
            put("artwork_url", artworkUrl)
            put("updated_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("playlists", null, cv)
    }

    fun renamePlaylist(localId: Long, newName: String) {
        val cv = ContentValues().apply {
            put("name", newName.trim())
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("playlists", cv, "id=?", arrayOf(localId.toString()))
    }

    fun setRemotePlaylistId(localId: Long, remoteId: String?) {
        val cv = ContentValues().apply { put("remote_id", remoteId) }
        writableDatabase.update("playlists", cv, "id=?", arrayOf(localId.toString()))
    }

    fun getRemotePlaylistId(localId: Long): String? {
        readableDatabase.rawQuery("SELECT remote_id FROM playlists WHERE id=?", arrayOf(localId.toString())).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun deletePlaylist(localId: Long) {
        writableDatabase.delete("playlist_tracks", "playlist_id=?", arrayOf(localId.toString()))
        writableDatabase.delete("playlists", "id=?", arrayOf(localId.toString()))
    }

    fun getLocalPlaylists(): List<BrowseCard> {
        val out = mutableListOf<BrowseCard>()
        readableDatabase.rawQuery(
            """SELECT p.id, p.name, p.artwork_url, p.remote_id, COUNT(pt.track_id) AS cnt
               FROM playlists p LEFT JOIN playlist_tracks pt ON pt.playlist_id = p.id
               GROUP BY p.id ORDER BY p.updated_at DESC""",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val count = c.getInt(4)
                out += BrowseCard(
                    id = "local:$id",
                    title = c.getString(1),
                    subtitle = "Playlist • $count songs",
                    artworkUrl = c.getString(2),
                    kind = ItemKind.LOCAL_PLAYLIST,
                    playlistId = c.getString(3),
                    trackCount = count,
                    owner = "You",
                )
            }
        }
        return out
    }

    fun addTrackToPlaylist(localId: Long, track: Track, setVideoId: String? = null) {
        val db = writableDatabase
        val pos = db.rawQuery("SELECT COALESCE(MAX(position), 0) + 1 FROM playlist_tracks WHERE playlist_id=?", arrayOf(localId.toString())).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        val cv = ContentValues().apply {
            put("playlist_id", localId)
            put("track_id", track.id)
            put("title", track.title)
            put("artist", track.artist)
            put("artist_id", track.artistId)
            put("album", track.album)
            put("duration_ms", track.durationMs)
            put("artwork_url", track.artworkUrl)
            put("set_video_id", setVideoId)
            put("position", pos)
        }
        db.insertWithOnConflict("playlist_tracks", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL(
            "UPDATE playlists SET updated_at=?, artwork_url=COALESCE(artwork_url, ?) WHERE id=?",
            arrayOf<Any?>(System.currentTimeMillis(), track.artworkUrl, localId),
        )
    }

    fun removeTrackFromPlaylist(localId: Long, trackId: String) {
        writableDatabase.delete("playlist_tracks", "playlist_id=? AND track_id=?", arrayOf(localId.toString(), trackId))
    }

    fun getPlaylistTracks(localId: Long): List<Track> {
        val out = mutableListOf<Track>()
        readableDatabase.rawQuery(
            "SELECT * FROM playlist_tracks WHERE playlist_id=? ORDER BY position ASC",
            arrayOf(localId.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                out += Track(
                    id = c.getString(c.getColumnIndexOrThrow("track_id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    artist = c.getString(c.getColumnIndexOrThrow("artist")),
                    artistId = c.getString(c.getColumnIndexOrThrow("artist_id")),
                    album = c.getString(c.getColumnIndexOrThrow("album")),
                    durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                    artworkUrl = c.getString(c.getColumnIndexOrThrow("artwork_url")),
                    setVideoId = c.getString(c.getColumnIndexOrThrow("set_video_id")),
                )
            }
        }
        return out
    }

    // ---- Saved YT Music cards (playlists, albums, artists) ------------------

    fun replaceSavedCards(kind: ItemKind, cards: List<BrowseCard>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("saved_cards", "kind=?", arrayOf(kind.name))
            val now = System.currentTimeMillis()
            cards.forEachIndexed { idx, card ->
                val cv = ContentValues().apply {
                    put("id", card.id)
                    put("title", card.title)
                    put("subtitle", card.subtitle)
                    put("artwork_url", card.artworkUrl)
                    put("kind", kind.name)
                    put("playlist_id", card.playlistId)
                    put("owner", card.owner)
                    put("saved_at", now - idx)
                }
                db.insertWithOnConflict("saved_cards", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertSavedCard(card: BrowseCard) {
        val cv = ContentValues().apply {
            put("id", card.id)
            put("title", card.title)
            put("subtitle", card.subtitle)
            put("artwork_url", card.artworkUrl)
            put("kind", card.kind.name)
            put("playlist_id", card.playlistId)
            put("owner", card.owner)
            put("saved_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("saved_cards", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteSavedCard(id: String) {
        writableDatabase.delete("saved_cards", "id=?", arrayOf(id))
    }

    fun getSavedCards(): List<BrowseCard> {
        val out = mutableListOf<BrowseCard>()
        readableDatabase.rawQuery("SELECT * FROM saved_cards ORDER BY saved_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val kind = runCatching { ItemKind.valueOf(c.getString(c.getColumnIndexOrThrow("kind"))) }
                    .getOrDefault(ItemKind.PLAYLIST)
                out += BrowseCard(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    subtitle = c.getString(c.getColumnIndexOrThrow("subtitle")),
                    artworkUrl = c.getString(c.getColumnIndexOrThrow("artwork_url")),
                    kind = kind,
                    playlistId = c.getString(c.getColumnIndexOrThrow("playlist_id")),
                    owner = c.getString(c.getColumnIndexOrThrow("owner")),
                )
            }
        }
        return out
    }

    // ---- Downloads ----------------------------------------------------------

    fun saveDownload(track: Track, localPath: String) {
        val cv = ContentValues().apply {
            put("id", track.id)
            put("title", track.title)
            put("artist", track.artist)
            put("artist_id", track.artistId)
            put("album", track.album)
            put("duration_ms", track.durationMs)
            put("artwork_url", track.artworkUrl)
            put("local_path", localPath)
            put("downloaded_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("downloads", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getDownloadPath(id: String): String? {
        readableDatabase.rawQuery("SELECT local_path FROM downloads WHERE id=?", arrayOf(id)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun deleteDownload(id: String) {
        writableDatabase.delete("downloads", "id=?", arrayOf(id))
    }

    fun getDownloads(): List<Track> {
        val out = mutableListOf<Track>()
        readableDatabase.rawQuery("SELECT * FROM downloads ORDER BY downloaded_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val path = c.getString(c.getColumnIndexOrThrow("local_path"))
                out += Track(
                    id = c.getString(c.getColumnIndexOrThrow("id")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    artist = c.getString(c.getColumnIndexOrThrow("artist")),
                    artistId = c.getString(c.getColumnIndexOrThrow("artist_id")),
                    album = c.getString(c.getColumnIndexOrThrow("album")),
                    durationMs = c.getLong(c.getColumnIndexOrThrow("duration_ms")),
                    artworkUrl = c.getString(c.getColumnIndexOrThrow("artwork_url")),
                    localUri = path,
                    addedAtMs = c.getLong(c.getColumnIndexOrThrow("downloaded_at")),
                )
            }
        }
        return out
    }

    // ---- Search history -----------------------------------------------------

    fun addSearchQuery(q: String) {
        val trimmed = q.trim()
        if (trimmed.isEmpty()) return
        val cv = ContentValues().apply {
            put("query", trimmed)
            put("searched_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("search_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getSearchHistory(limit: Int = 15): List<String> {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT query FROM search_history ORDER BY searched_at DESC LIMIT ?", arrayOf(limit.toString())).use { c ->
            while (c.moveToNext()) out += c.getString(0)
        }
        return out
    }

    fun clearSearchHistory() {
        writableDatabase.delete("search_history", null, null)
    }

    fun removeSearchQuery(q: String) {
        writableDatabase.delete("search_history", "query=?", arrayOf(q))
    }
}
