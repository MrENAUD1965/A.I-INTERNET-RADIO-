package com.example.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.model.PlaybackState
import com.example.data.model.RadioStation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "RadioAudioEngine"

@UnstableApi
class RadioAudioEngine(context: Context) {

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _nowPlayingTitle = MutableStateFlow<String?>(null)
    val nowPlayingTitle: StateFlow<String?> = _nowPlayingTitle.asStateFlow()

    private val _errorSignalCounter = MutableStateFlow(0)
    val errorSignalCounter: StateFlow<Int> = _errorSignalCounter.asStateFlow()

    private var lastStation: RadioStation? = null

    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("WaveScanRadio/1.0 (Linux; Android)")
        .setConnectTimeoutMs(9_000)
        .setReadTimeoutMs(12_000)
        .setAllowCrossProtocolRedirects(true)

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            when (state) {
                Player.STATE_BUFFERING -> {
                    _playbackState.value = PlaybackState.Buffering
                }
                Player.STATE_READY -> {
                    _playbackState.value = if (player.playWhenReady) {
                        PlaybackState.Playing
                    } else {
                        PlaybackState.Paused
                    }
                }
                Player.STATE_ENDED -> {
                    _playbackState.value = PlaybackState.Paused
                }
                Player.STATE_IDLE -> {
                    if (_playbackState.value !is PlaybackState.Error) {
                        _playbackState.value = PlaybackState.Idle
                    }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                _playbackState.value = PlaybackState.Playing
            } else if (player.playbackState == Player.STATE_READY && !player.playWhenReady) {
                _playbackState.value = PlaybackState.Paused
            }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val streamTitle = mediaMetadata.title?.toString()?.trim()
                ?: mediaMetadata.displayTitle?.toString()?.trim()
            val artist = mediaMetadata.artist?.toString()?.trim()
            val combined = when {
                !artist.isNullOrBlank() && !streamTitle.isNullOrBlank() && !streamTitle.contains(artist, ignoreCase = true) ->
                    "$artist — $streamTitle"
                !streamTitle.isNullOrBlank() -> streamTitle
                else -> null
            }
            if (!combined.isNullOrBlank() && !combined.equals(lastStation?.name, ignoreCase = true)) {
                _nowPlayingTitle.value = combined
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.w(TAG, "Stream error on ${lastStation?.name}: ${error.errorCodeName} - ${error.message}")
            _playbackState.value = PlaybackState.Error(
                message = "Signal dropped on this broadcast. Tap Scan or Retry."
            )
            _errorSignalCounter.value += 1
        }
    }

    init {
        player.addListener(listener)
    }

    fun playStation(station: RadioStation) {
        lastStation = station
        _nowPlayingTitle.value = null
        _playbackState.value = PlaybackState.Buffering
        try {
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(station.streamUrl))
                .setMediaId(station.stationUuid)
                .build()
            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to prepare stream ${station.streamUrl}", e)
            _playbackState.value = PlaybackState.Error("Unsupported stream format.")
            _errorSignalCounter.value += 1
        }
    }

    fun togglePlayPause() {
        val station = lastStation ?: return
        when (_playbackState.value) {
            is PlaybackState.Playing, is PlaybackState.Buffering -> {
                player.playWhenReady = false
                _playbackState.value = PlaybackState.Paused
            }
            is PlaybackState.Error -> {
                playStation(station)
            }
            is PlaybackState.Paused -> {
                player.playWhenReady = true
                if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                    playStation(station)
                } else {
                    _playbackState.value = PlaybackState.Playing
                }
            }
            is PlaybackState.Idle -> {
                playStation(station)
            }
        }
    }

    fun pause() {
        player.playWhenReady = false
        if (_playbackState.value is PlaybackState.Playing || _playbackState.value is PlaybackState.Buffering) {
            _playbackState.value = PlaybackState.Paused
        }
    }

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}
