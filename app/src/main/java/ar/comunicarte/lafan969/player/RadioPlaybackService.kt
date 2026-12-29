package ar.comunicarte.lafan969.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import ar.comunicarte.lafan969.MainActivity
import ar.comunicarte.lafan969.widget.RadioWidgetUpdater

@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {

    companion object {
        const val DEFAULT_STREAM_URL = "https://streaming5.locucionar.com/proxy/radiofan969?mp=/stream"
        const val DEFAULT_LOGO_URL = "https://i.ibb.co/v6PxPRYW/logo-512x512.png"
        const val ACTION_TOGGLE_PLAY = "ar.comunicarte.lafan969.ACTION_TOGGLE_PLAY"
        const val ACTION_START_ALARM = "ar.comunicarte.lafan969.ACTION_START_ALARM"
        const val ACTION_STOP = "ar.comunicarte.lafan969.ACTION_STOP"
    }

    private var mediaSession: MediaSession? = null
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var connectivityManager: ConnectivityManager

    private val mainHandler = Handler(Looper.getMainLooper())
    private var retryAttempt = 0
    private var shouldBePlaying = false
    private var currentStreamUrl = DEFAULT_STREAM_URL

    private var liveTitle: String = "La Fan 96.9 FM"
    private var liveArtist: String = "Juan José Castelli, Chaco"

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            mainHandler.post {
                if (shouldBePlaying && exoPlayer.playbackState != Player.STATE_READY) {
                    retryAttempt = 0
                    prepareAndPlay(currentStreamUrl)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("LaFan969FM-Android/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpDataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                val rawTitle = mediaMetadata.title?.toString()?.trim()
                if (!rawTitle.isNullOrEmpty() && rawTitle != "La Fan 96.9 FM") {
                    val parts = rawTitle.split(" - ", limit = 2)
                    if (parts.size == 2) {
                        liveArtist = parts[0].trim()
                        liveTitle = parts[1].trim()
                    } else {
                        liveTitle = rawTitle
                        liveArtist = "La Fan 96.9 FM"
                    }
                    notifyWidgets()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) retryAttempt = 0
                notifyWidgets()
            }

            override fun onPlayerError(error: PlaybackException) {
                if (shouldBePlaying) scheduleReconnect()
            }
        })

        val forwardingPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun getMediaMetadata(): MediaMetadata {
                return MediaMetadata.Builder()
                    .setTitle(liveTitle)
                    .setArtist(liveArtist)
                    .setStation("La Fan 96.9 FM")
                    .setArtworkUri(Uri.parse(DEFAULT_LOGO_URL))
                    .build()
            }
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(sessionActivityIntent)
            .build()

        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        connectivityManager.registerDefaultNetworkCallback(networkCallback)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> {
                if (exoPlayer.isPlaying) {
                    shouldBePlaying = false
                    exoPlayer.pause()
                } else {
                    shouldBePlaying = true
                    prepareAndPlay(currentStreamUrl)
                }
            }
            ACTION_START_ALARM -> {
                shouldBePlaying = true
                prepareAndPlay(currentStreamUrl)
            }
            ACTION_STOP -> {
                shouldBePlaying = false
                exoPlayer.stop()
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun prepareAndPlay(url: String) {
        currentStreamUrl = url.ifBlank { DEFAULT_STREAM_URL }
        val item = MediaItem.Builder()
            .setUri(currentStreamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("La Fan 96.9 FM")
                    .setArtist("Juan José Castelli, Chaco")
                    .setArtworkUri(Uri.parse(DEFAULT_LOGO_URL))
                    .build()
            )
            .build()
        exoPlayer.setMediaItem(item)
        exoPlayer.prepare()
        exoPlayer.play()
    }

    private fun scheduleReconnect() {
        val delayMs = minOf(30_000L, 2_000L * (1 shl minOf(retryAttempt, 4)))
        retryAttempt++
        mainHandler.postDelayed({
            if (shouldBePlaying) prepareAndPlay(currentStreamUrl)
        }, delayMs)
    }

    private fun notifyWidgets() {
        RadioWidgetUpdater.updateAll(
            context = this,
            isPlaying = exoPlayer.isPlaying,
            title = liveTitle,
            artist = liveArtist
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {}
        mainHandler.removeCallbacksAndMessages(null)
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
