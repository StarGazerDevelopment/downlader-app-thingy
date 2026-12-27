package com.stargazer.silo.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.stargazer.silo.data.MediaItem as SiloMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * A single process-wide ExoPlayer used for both audio and video playback.
 */
class PlaybackController(private val context: Context) {

    companion object { private const val TAG = "Playback" }

    val player: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        repeatMode = Player.REPEAT_MODE_OFF
        setWakeMode(C.WAKE_MODE_NETWORK)
        setHandleAudioBecomingNoisy(true)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _queue = MutableStateFlow<List<SiloMediaItem>>(emptyList())
    val queue: StateFlow<List<SiloMediaItem>> = _queue.asStateFlow()

    private val _current = MutableStateFlow<SiloMediaItem?>(null)
    val current: StateFlow<SiloMediaItem?> = _current.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _shuffle = MutableStateFlow(false)
    val shuffle: StateFlow<Boolean> = _shuffle.asStateFlow()

    private val _buffering = MutableStateFlow(false)
    val buffering: StateFlow<Boolean> = _buffering.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) startPlaybackService() else updatePlaybackService()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _buffering.value = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) {
                _duration.value = player.duration.coerceAtLeast(0L)
            }
            if (playbackState == Player.STATE_ENDED) {
                updatePlaybackService()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrent()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = repeatMode
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffle.value = shuffleModeEnabled
        }
    }

    init {
        player.addListener(listener)
        scope.launch {
            while (isActive) {
                _position.value = player.currentPosition.coerceAtLeast(0L)
                val d = player.duration
                if (d > 0) _duration.value = d
                delay(500)
            }
        }
    }

    private fun syncCurrent() {
        val index = player.currentMediaItemIndex
        _current.value = _queue.value.getOrNull(index)
        _position.value = player.currentPosition.coerceAtLeast(0L)
        val d = player.duration
        if (d > 0) _duration.value = d else _duration.value = _current.value?.durationMs ?: 0L
    }

    fun playQueue(items: List<SiloMediaItem>, startIndex: Int = 0, shuffle: Boolean = false) {
        val valid = items.filter { File(it.filePath).exists() }
        if (valid.isEmpty()) return
        _queue.value = valid
        val exoItems = valid.map { toExoItem(it) }
        player.setMediaItems(exoItems, startIndex.coerceIn(0, valid.lastIndex), 0L)
        player.shuffleModeEnabled = shuffle
        _shuffle.value = shuffle
        player.prepare()
        player.playWhenReady = true
        syncCurrent()
        startPlaybackService()
    }

    fun playSingle(item: SiloMediaItem) = playQueue(listOf(item), 0)

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun next() {
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    fun previous() {
        if (player.currentPosition > 4000) {
            player.seekTo(0)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0)
        }
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
        _position.value = positionMs
    }

    fun cycleRepeat() {
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffle() {
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    fun stop() {
        player.stop()
        _queue.value = emptyList()
        _current.value = null
        _isPlaying.value = false
        _position.value = 0L
        _duration.value = 0L
        stopPlaybackService()
    }

    private fun toExoItem(item: SiloMediaItem): MediaItem =
        MediaItem.Builder()
            .setUri(Uri.fromFile(File(item.filePath)))
            .setMediaId(item.id)
            .build()

    private fun startPlaybackService() {
        runCatching {
            context.startService(Intent(context, PlaybackService::class.java))
        }.onFailure { Log.w(TAG, "playback service start failed", it) }
    }

    private fun updatePlaybackService() {
        PlaybackService.update(context, _current.value, player.isPlaying)
    }

    private fun stopPlaybackService() {
        runCatching { context.stopService(Intent(context, PlaybackService::class.java)) }
    }
}
