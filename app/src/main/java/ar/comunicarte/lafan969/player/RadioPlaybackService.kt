package ar.comunicarte.lafan969.player

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import ar.comunicarte.lafan969.MainActivity
import ar.comunicarte.lafan969.widget.WidgetUpdater

class RadioPlaybackService : MediaSessionService() {

    companion object {
        const val DEFAULT_STREAM_URL = "https://streaming5.locucionar.com/proxy/radiofan969?mp=/stream"
        const val DEFAULT_LOGO_URL = "https://i.ibb.co/v6PxPRYW/logo-512x512.png"
        const val ACTION_TOGGLE_PLAY = "ar.comunicarte.lafan969.ACTION_TOGGLE_PLAY"
    }

    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var reconnectRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val title = exoPlayer.mediaMetadata.title?.toString() ?: "La Fan 96.9 FM"
                val subtitle = exoPlayer.mediaMetadata.artist?.toString() ?: "Juan José Castelli, Chaco"
                WidgetUpdater.updateAll(applicationContext, title, subtitle, isPlaying)
            }

            override fun onPlayerError(error: PlaybackException) {
                scheduleReconnect()
            }
        })

        player = exoPlayer

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionPendingIntent)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE_PLAY) {
            val p = player
            if (p != null) {
                if (p.isPlaying) {
                    p.pause()
                } else {
                    if (p.mediaItemCount == 0) {
                        val item = MediaItem.Builder()
                            .setUri(DEFAULT_STREAM_URL)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle("La Fan 96.9 FM")
                                    .setArtist("Juan José Castelli, Chaco")
                                    .setArtworkUri(Uri.parse(DEFAULT_LOGO_URL))
                                    .build()
                            )
                            .build()
                        p.setMediaItem(item)
                    }
                    p.prepare()
                    p.play()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun scheduleReconnect() {
        reconnectRunnable?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable {
            player?.let { p ->
                if (p.mediaItemCount > 0) {
                    p.prepare()
                    p.play()
                }
            }
        }
        reconnectRunnable = task
        mainHandler.postDelayed(task, 3500L)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        reconnectRunnable?.let { mainHandler.removeCallbacks(it) }
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }
}
