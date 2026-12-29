package ar.comunicarte.lafan969

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import ar.comunicarte.lafan969.data.remote.ConfigRepository
import ar.comunicarte.lafan969.data.remote.WeatherRepository
import ar.comunicarte.lafan969.player.RadioPlaybackService
import ar.comunicarte.lafan969.ui.screens.LaFanMainApp
import ar.comunicarte.lafan969.ui.theme.LaFanTheme
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val isPlayingState = mutableStateOf(false)
    private val isBufferingState = mutableStateOf(false)
    private val liveTitleState = mutableStateOf("La Fan 96.9 FM")
    private val liveArtistState = mutableStateOf("Juan José Castelli, Chaco")
    private val isVideoFullscreenState = mutableStateOf(false)

    // Soporte nativo de pantalla completa y giro horizontal para Radio TV (LocucionAR)
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Opcional en Android 13+ */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val configRepo = ConfigRepository(applicationContext)
        val weatherRepo = WeatherRepository()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    fullscreenView != null -> exitVideoFullscreen()
                    isVideoFullscreenState.value -> setVideoLandscapeFullscreen(false)
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        setContent {
            LaFanTheme {
                LaFanMainApp(
                    isPlaying = isPlayingState.value,
                    isBuffering = isBufferingState.value,
                    liveMetadataTitle = liveTitleState.value,
                    liveMetadataArtist = liveArtistState.value,
                    isVideoFullscreen = isVideoFullscreenState.value,
                    fetchConfig = { configRepo.fetchConfig() },
                    fetchWeather = { lat, lon -> weatherRepo.fetchTemperature(lat, lon) },
                    onTogglePlay = { streamUrl -> toggleRadioPlayback(streamUrl) },
                    onPauseAudio = { mediaController?.pause() },
                    onStopAudio = { mediaController?.stop() },
                    onAdjustVolume = { delta -> adjustDeviceVolume(delta) },
                    onToggleVideoFullscreen = { enabled -> setVideoLandscapeFullscreen(enabled) },
                    onEnterVideoFullscreen = { view, callback -> enterVideoFullscreen(view, callback) },
                    onExitVideoFullscreen = { exitVideoFullscreen() }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val sessionToken = SessionToken(this, ComponentName(this, RadioPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture?.addListener({
            val controller = controllerFuture?.get() ?: return@addListener
            mediaController = controller
            syncPlayerState(controller)
            controller.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    isPlayingState.value = isPlaying
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBufferingState.value = playbackState == Player.STATE_BUFFERING
                }
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                    mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }?.let {
                        liveTitleState.value = it
                    }
                    mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }?.let {
                        liveArtistState.value = it
                    }
                }
            })
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onStop() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        super.onStop()
    }

    private fun syncPlayerState(controller: MediaController) {
        isPlayingState.value = controller.isPlaying
        isBufferingState.value = controller.playbackState == Player.STATE_BUFFERING
    }

    private fun toggleRadioPlayback(streamUrl: String) {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            val url = streamUrl.ifBlank { RadioPlaybackService.DEFAULT_STREAM_URL }
            val item = MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("La Fan 96.9 FM")
                        .setArtist("Juan José Castelli, Chaco")
                        .setArtworkUri(Uri.parse(RadioPlaybackService.DEFAULT_LOGO_URL))
                        .build()
                )
                .build()
            controller.setMediaItem(item)
            controller.prepare()
            controller.play()
        }
    }

    private fun adjustDeviceVolume(delta: Int) {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val direction = if (delta >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }

    private fun setVideoLandscapeFullscreen(enabled: Boolean) {
        isVideoFullscreenState.value = enabled
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (enabled) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun enterVideoFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullscreenView != null) {
            callback.onCustomViewHidden()
            return
        }
        fullscreenView = view
        fullscreenCallback = callback

        val decor = window.decorView as FrameLayout
        decor.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        setVideoLandscapeFullscreen(true)
    }

    private fun exitVideoFullscreen() {
        val view = fullscreenView
        if (view != null) {
            val decor = window.decorView as FrameLayout
            decor.removeView(view)
            fullscreenView = null
            fullscreenCallback?.onCustomViewHidden()
            fullscreenCallback = null
        }
        setVideoLandscapeFullscreen(false)
    }
}
