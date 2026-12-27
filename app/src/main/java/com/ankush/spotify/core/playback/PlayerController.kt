package com.ankush.spotify.core.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ankush.spotify.core.data.AppDatabase
import com.ankush.spotify.core.data.AppSettings
import com.ankush.spotify.core.model.RepeatMode
import com.ankush.spotify.core.model.Track
import com.ankush.spotify.core.ytmusic.PlaybackTracker
import com.ankush.spotify.core.ytmusic.StreamEngine
import com.ankush.spotify.core.ytmusic.YtMusicEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val speed: Float = 1.0f,
    val sleepTimerRemainingSec: Int? = null,
    val error: String? = null,
)

class PlayerController(
    private val context: Context,
    private val db: AppDatabase,
    private val settings: AppSettings,
    private val ytEngine: YtMusicEngine,
    private val streamEngine: StreamEngine,
    private val playbackTracker: PlaybackTracker,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var radioLoadingForId: String? = null

    private val _state = MutableStateFlow(PlayerState(speed = settings.state.value.speed))
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    init {
        connect()
    }

    private fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.onSuccess { mc ->
                controller = mc
                mc.addListener(playerListener)
                mc.setPlaybackParameters(PlaybackParameters(settings.state.value.speed))
                pendingAction?.invoke(mc)
                pendingAction = null
                syncFromController()
                startProgressLoop()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun withController(block: (MediaController) -> Unit) {
        val mc = controller
        if (mc != null) block(mc)
        else {
            pendingAction = block
            connect()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                _state.value.currentTrack?.let { playbackTracker.onPlaying(it.id) }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = controller?.duration?.takeIf { d -> d > 0L } ?: it.durationMs,
                )
            }
            if (playbackState == Player.STATE_READY) {
                _state.update { it.copy(error = null) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val prevPosSec = (_state.value.positionMs / 1000L).coerceAtLeast(0L)
            playbackTracker.onTrackEndedOrChanged(prevPosSec)
            syncFromController()
            val current = _state.value.currentTrack ?: return
            scope.launch(Dispatchers.IO) { db.recordPlay(current) }
            playbackTracker.onPlaying(current.id)
            maybeExtendRadioQueue()
        }

        override fun onPlayerError(error: PlaybackException) {
            val msg = error.cause?.message ?: error.message ?: "Unable to play this track"
            _state.update { it.copy(error = msg, isBuffering = false) }
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIdx,
                currentTrack = tracks[safeIdx],
                durationMs = tracks[safeIdx].durationMs,
                positionMs = 0L,
                isBuffering = true,
                error = null,
            )
        }
        scope.launch(Dispatchers.IO) { db.recordPlay(tracks[safeIdx]) }

        val items = tracks.map(::toMediaItem)
        withController { mc ->
            mc.setMediaItems(items, safeIdx, 0L)
            mc.shuffleModeEnabled = _state.value.shuffleEnabled
            mc.repeatMode = toMedia3Repeat(_state.value.repeatMode)
            mc.setPlaybackParameters(PlaybackParameters(settings.state.value.speed))
            mc.prepare()
            mc.play()
        }
        // Pre-warm next track stream so skip/transition feels instantaneous.
        tracks.getOrNull(safeIdx + 1)?.let { next ->
            scope.launch(Dispatchers.IO) { runCatching { streamEngine.resolve(next.id) } }
        }
        maybeExtendRadioQueue()
    }

    fun appendToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val existingIds = _state.value.queue.map { it.id }.toSet()
        val unique = tracks.filter { it.id !in existingIds }
        if (unique.isEmpty()) return
        _state.update { it.copy(queue = it.queue + unique) }
        withController { mc ->
            mc.addMediaItems(unique.map(::toMediaItem))
        }
    }

    fun addNext(track: Track) {
        val currentIdx = _state.value.currentIndex
        val insertAt = (currentIdx + 1).coerceAtLeast(0).coerceAtMost(_state.value.queue.size)
        val mutable = _state.value.queue.toMutableList()
        mutable.add(insertAt, track)
        _state.update { it.copy(queue = mutable) }
        withController { mc ->
            if (mc.mediaItemCount == 0) {
                playTracks(listOf(track), 0)
            } else {
                mc.addMediaItem(insertAt.coerceAtMost(mc.mediaItemCount), toMediaItem(track))
            }
        }
    }

    fun togglePlayPause() = withController { mc ->
        if (mc.isPlaying) mc.pause()
        else {
            if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) mc.prepare()
            mc.play()
        }
    }

    fun seekTo(ms: Long) = withController { mc ->
        val safe = ms.coerceAtLeast(0L)
        mc.seekTo(safe)
        _state.update { it.copy(positionMs = safe) }
    }

    fun skipNext() = withController { mc ->
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            mc.prepare()
            mc.play()
        } else {
            maybeExtendRadioQueue(force = true)
        }
    }

    fun skipPrevious() = withController { mc ->
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
            mc.prepare()
            mc.play()
        }
    }

    fun skipToQueueIndex(index: Int) = withController { mc ->
        if (index in 0 until mc.mediaItemCount) {
            mc.seekToDefaultPosition(index)
            mc.prepare()
            mc.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val list = _state.value.queue
        if (index !in list.indices || index == _state.value.currentIndex) return
        val updated = list.toMutableList().also { it.removeAt(index) }
        val newIdx = if (index < _state.value.currentIndex) _state.value.currentIndex - 1 else _state.value.currentIndex
        _state.update { it.copy(queue = updated, currentIndex = newIdx) }
        withController { mc ->
            if (index in 0 until mc.mediaItemCount) mc.removeMediaItem(index)
        }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        withController { it.shuffleModeEnabled = next }
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        withController { it.repeatMode = toMedia3Repeat(next) }
    }

    fun setSpeed(speed: Float) {
        settings.setSpeed(speed)
        _state.update { it.copy(speed = speed) }
        withController { it.setPlaybackParameters(PlaybackParameters(speed)) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        sleepJob = scope.launch {
            var remaining = minutes * 60
            while (remaining > 0) {
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                delay(1_000L)
                remaining--
            }
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            withController { it.pause() }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun updateCurrentArtworkOrMeta(track: Track) {
        if (_state.value.currentTrack?.id == track.id) {
            _state.update { it.copy(currentTrack = track) }
        }
    }

    private fun maybeExtendRadioQueue(force: Boolean = false) {
        if (!settings.state.value.autoPlay && !force) return
        val st = _state.value
        val current = st.currentTrack ?: return
        val remaining = st.queue.size - 1 - st.currentIndex
        if (!force && remaining > 2) return
        if (radioLoadingForId == current.id) return
        radioLoadingForId = current.id
        scope.launch(Dispatchers.IO) {
            val radio = ytEngine.fetchWatchRadio(current.id)
                .filter { it.id != current.id }
                .take(15)
            scope.launch(Dispatchers.Main.immediate) {
                if (radio.isNotEmpty()) appendToQueue(radio)
                if (radioLoadingForId == current.id) radioLoadingForId = null
            }
        }
    }

    private fun syncFromController() {
        val mc = controller ?: return
        val idx = mc.currentMediaItemIndex
        val track = _state.value.queue.getOrNull(idx)
        _state.update {
            it.copy(
                currentIndex = idx,
                currentTrack = track ?: it.currentTrack,
                isPlaying = mc.isPlaying,
                isBuffering = mc.playbackState == Player.STATE_BUFFERING,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = mc.duration.takeIf { d -> d > 0L } ?: (track?.durationMs ?: it.durationMs),
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mc = controller
                if (mc != null && (mc.isPlaying || mc.playbackState == Player.STATE_BUFFERING)) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    _state.value.currentTrack?.let { t ->
                        if (mc.isPlaying) playbackTracker.onProgress(t.id, pos / 1000L)
                    }
                }
                delay(200L)
            }
        }
    }

    private fun toMediaItem(track: Track): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .apply {
                track.displayArtwork?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse("${PlaybackService.SCHEME_YTMUSIC}://${track.id}"))
            .setMediaMetadata(meta)
            .build()
    }

    private fun toMedia3Repeat(mode: RepeatMode): Int = when (mode) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }
}
