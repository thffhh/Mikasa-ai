package com.example.media

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class BackgroundMediaStatus(
    val active: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val error: String? = null
)

object MediaPlaybackBus {
    private val _status = MutableStateFlow(BackgroundMediaStatus())
    val status: StateFlow<BackgroundMediaStatus> = _status.asStateFlow()

    private var playerRef: WeakReference<Player>? = null

    internal fun attachPlayer(player: Player) {
        playerRef = WeakReference(player)
    }

    internal fun updateFromPlayer(player: Player, errorMsg: String? = null) {
        val currentItem = player.currentMediaItem
        val title = currentItem?.mediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
            ?: _status.value.title
        val hasMedia = player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE
        _status.value = BackgroundMediaStatus(
            active = hasMedia && (player.isPlaying || player.playWhenReady || player.playbackState == Player.STATE_BUFFERING),
            isPlaying = player.isPlaying,
            title = title,
            error = errorMsg
        )
    }

    fun togglePlayPause() {
        val player = playerRef?.get() ?: return
        if (player.isPlaying) {
            player.pause()
        } else if (player.mediaItemCount > 0) {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0)
            }
            player.play()
        }
    }

    fun stopPlayback() {
        val player = playerRef?.get()
        player?.run {
            stop()
            clearMediaItems()
        }
        _status.value = BackgroundMediaStatus()
    }

    internal fun reset() {
        playerRef = null
        _status.value = BackgroundMediaStatus()
    }
}

class MikasaMediaService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        MediaPlaybackBus.attachPlayer(player)

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                MediaPlaybackBus.updateFromPlayer(player)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val clearError = if (playbackState == Player.STATE_READY) null else MediaPlaybackBus.status.value.error
                MediaPlaybackBus.updateFromPlayer(player, clearError)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                MediaPlaybackBus.updateFromPlayer(player)
            }

            override fun onPlayerError(error: PlaybackException) {
                MediaPlaybackBus.updateFromPlayer(
                    player,
                    "Playback failed (${error.errorCodeName}). Check network or media format."
                )
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val sessionActivity = PendingIntent.getActivity(this, 0, launchIntent, pendingFlags)

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        MediaPlaybackBus.reset()
        super.onDestroy()
    }
}
