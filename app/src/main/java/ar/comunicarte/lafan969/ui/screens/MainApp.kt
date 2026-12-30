@file:OptIn(ExperimentalMaterial3Api::class)

package ar.comunicarte.lafan969.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ar.comunicarte.lafan969.data.model.RemoteConfig
import ar.comunicarte.lafan969.data.model.ScheduleProgram
import ar.comunicarte.lafan969.ui.theme.*
import coil.compose.AsyncImage
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

enum class BottomTab(val label: String) {
    HOME("Inicio"),
    SCHEDULE("Grilla"),
    WHATSAPP("WhatsApp"),
    SOCIAL("Redes")
}

@Composable
fun LaFanMainApp(
    isPlaying: Boolean,
    isBuffering: Boolean,
    liveMetadataTitle: String,
    liveMetadataArtist: String,
    isVideoFullscreen: Boolean,
    fetchConfig: suspend () -> RemoteConfig,
    fetchWeather: suspend (Double, Double) -> String,
    onTogglePlay: (String) -> Unit,
    onPauseAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onAdjustVolume: (Int) -> Unit,
    onToggleVideoFullscreen: (Boolean) -> Unit,
    onEnterVideoFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitVideoFullscreen: () -> Unit
) {
    var showSplash by remember { mutableStateOf(true) }
    var config by remember { mutableStateOf(RemoteConfig.safeFallback()) }
    var weatherTemp by remember { mutableStateOf("--°C") }
    var activeTab by remember { mutableStateOf(BottomTab.HOME) }
    var showDrivingMode by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showPrivacyModal by remember { mutableStateOf(false) }
    var sleepMinutesLeft by remember { mutableStateOf(0) }

    LaunchedEffect(sleepMinutesLeft) {
        if (sleepMinutesLeft > 0) {
            delay(60_000L)
            sleepMinutesLeft -= 1
            if (sleepMinutesLeft == 0) {
                onStopAudio()
            }
        }
    }

    if (showSplash) {
        SplashScreen(
            onReady = { loadedConfig, loadedTemp ->
                config = loadedConfig
                weatherTemp = loadedTemp
                showSplash = false
            },
            fetchConfig = fetchConfig,
            fetchWeather = fetchWeather
        )
        return
    }

    // Modo pantalla completa horizontal para Radio TV
    if (isVideoFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            LocucionarWebView(
                videoUrl = config.station.streamVideoUrl,
                onEnterFullscreen = onEnterVideoFullscreen,
                onExitFullscreen = onExitVideoFullscreen,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                onClick = { onToggleVideoFullscreen(false) },
                shape = RoundedCornerShape(50),
                color = Color(0xAA0F172A),
                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = "Salir", tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Salir", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val currentShow = remember(config.schedule) { findCurrentProgram(config.schedule) }
    val nextShow = remember(config.schedule) { findNextProgram(config.schedule) }
    val currentProgress = remember(config.schedule) { calcProgramProgress(currentShow) }

    val displayTitle = if (liveMetadataTitle.isNotBlank() && liveMetadataTitle != "La Fan 96.9 FM") {
        liveMetadataTitle
    } else {
        currentShow?.title ?: "Música Continua 96.9"
    }
    val displayArtist = if (liveMetadataArtist.isNotBlank() && liveMetadataArtist != "Juan José Castelli, Chaco") {
        liveMetadataArtist
    } else {
        currentShow?.hosts ?: "La Fan 96.9 FM · Juan José Castelli"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Surface(
                    color = FrostedStrong,
                    border = BorderStroke(1.dp, FrostedBorder),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val icon = when (tab) {
                                BottomTab.HOME -> Icons.Outlined.Radio
                                BottomTab.SCHEDULE -> Icons.Outlined.CalendarMonth
                                BottomTab.WHATSAPP -> Icons.Outlined.ChatBubbleOutline
                                BottomTab.SOCIAL -> Icons.Outlined.Public
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { activeTab = tab }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) CrimsonAccent else SlateMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) CrimsonAccent else SlateMuted
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(IceBgTop, IceBgMid, IceBgBottom)))
                    .padding(innerPadding)
            ) {
                // Header superior: Clima Castelli + Modo Conducción + Temporizador
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FrostedCard(cornerRadius = 50) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.WbSunny, null, tint = CrimsonAccent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("$weatherTemp · Castelli", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrostedCard(
                            cornerRadius = 50,
                            modifier = Modifier.size(38.dp).clickable { showDrivingMode = true }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Outlined.DirectionsCar, contentDescription = "Modo Conducción", tint = InkPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                        FrostedCard(
                            cornerRadius = 50,
                            modifier = Modifier.size(38.dp).clickable { showTimerDialog = true }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = "Temporizador",
                                    tint = if (sleepMinutesLeft > 0) CrimsonAccent else InkPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        BottomTab.HOME -> HomeScreen(
                            config = config,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            title = displayTitle,
                            artist = displayArtist,
                            nextShowText = nextShow?.let { "${it.title} (${it.startTime})" } ?: "Programación 96.9 FM",
                            programProgress = currentProgress,
                            sleepMinutesLeft = sleepMinutesLeft,
                            onTogglePlay = { onTogglePlay(config.station.streamAudioUrl) },
                            onPauseAudio = onPauseAudio,
                            onAdjustVolume = onAdjustVolume,
                            onOpenFullscreen = { onToggleVideoFullscreen(true) },
                            onEnterVideoFullscreen = onEnterVideoFullscreen,
                            onExitVideoFullscreen = onExitVideoFullscreen
                        )
                        BottomTab.SCHEDULE -> ScheduleScreen(schedule = config.schedule, currentShowId = currentShow?.id)
                        BottomTab.WHATSAPP -> WhatsAppScreen(config = config)
                        BottomTab.SOCIAL -> SocialScreen(
                            config = config,
                            onOpenPrivacy = { showPrivacyModal = true }
                        )
                    }
                }
            }
        }

        if (showTimerDialog) {
            TimerModal(
                sleepMinutesLeft = sleepMinutesLeft,
                onSelectSleep = { mins -> sleepMinutesLeft = mins },
                onDismiss = { showTimerDialog = false }
            )
        }

        if (showPrivacyModal) {
            PrivacyPolicyModal(
                privacyUrl = config.branding.privacyPolicyUrl,
                onDismiss = { showPrivacyModal = false }
            )
        }

        if (showDrivingMode) {
            DrivingModeOverlay(
                isPlaying = isPlaying,
                title = displayTitle,
                artist = displayArtist,
                logoUrl = config.station.logoUrl,
                onTogglePlay = { onTogglePlay(config.station.streamAudioUrl) },
                onVolumeDelta = onAdjustVolume,
                onExit = { showDrivingMode = false }
            )
        }
    }
}

/* ========================= SPLASH SCREEN (3,7 SEGUNDOS CON BARRA ANIMADA) ========================= */
@Composable
fun SplashScreen(
    onReady: (RemoteConfig, String) -> Unit,
    fetchConfig: suspend () -> RemoteConfig,
    fetchWeather: suspend (Double, Double) -> String
) {
    val scale = remember { Animatable(0.90f) }
    val barProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val configTask = async { fetchConfig() }
        launch {
            scale.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
        }
        launch {
            barProgress.animateTo(1f, animationSpec = tween(3600, easing = FastOutSlowInEasing))
        }
        val minDelay = async { delay(3700L) }
        val cfg = configTask.await()
        val temp = fetchWeather(cfg.station.latitude, cfg.station.longitude)
        minDelay.await()
        onReady(cfg, temp)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(IceBgTop, IceBgMid, IceBgBottom))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(scale.value)
        ) {
            FrostedCard(cornerRadius = 28, backgroundColor = Color.White) {
                AsyncImage(
                    model = "https://i.ibb.co/v6PxPRYW/logo-512x512.png",
                    contentDescription = "La Fan 96.9 FM",
                    modifier = Modifier
                        .padding(8.dp)
                        .size(144.dp)
                        .clip(RoundedCornerShape(22.dp))
                )
            }
            Spacer(Modifier.height(22.dp))
            Text("LA FAN 96.9 FM", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary)
            Text("Juan José Castelli, Chaco", fontSize = 12.sp, color = SlateMuted)

            Spacer(Modifier.height(24.dp))

            // Barra de precarga animada (3,7s) igual a la vista previa HTML
            Box(
                modifier = Modifier
                    .width(164.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(InkPrimary.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(barProgress.value)
                        .clip(RoundedCornerShape(50))
                        .background(CrimsonAccent)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.width(40.dp).height(2.dp).background(CrimsonAccent))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "COMUNICARTE ARGENTINA",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = SlateMuted
            )
        }
    }
}

/* ========================= HOME (RADIO FM / RADIO TV LOCUCIONAR + BANNER) ========================= */
@Composable
fun HomeScreen(
    config: RemoteConfig,
    isPlaying: Boolean,
    isBuffering: Boolean,
    title: String,
    artist: String,
    nextShowText: String,
    programProgress: Float,
    sleepMinutesLeft: Int,
    onTogglePlay: () -> Unit,
    onPauseAudio: () -> Unit,
    onAdjustVolume: (Int) -> Unit,
    onOpenFullscreen: () -> Unit,
    onEnterVideoFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitVideoFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val hasVideo = config.station.streamVideoUrl.isNotBlank()
    var isTvMode by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            if (hasVideo) {
                FrostedSegmentedControl(
                    items = listOf("Radio FM", "Radio TV"),
                    selectedIndex = if (isTvMode) 1 else 0,
                    onSelect = { idx ->
                        if (idx == 1) {
                            isTvMode = true
                            onPauseAudio()
                        } else {
                            isTvMode = false
                        }
                    }
                )
                Spacer(Modifier.height(16.dp))
            }

            if (hasVideo && isTvMode) {
                LocucionarVideoSection(
                    videoUrl = config.station.streamVideoUrl,
                    currentShowTitle = title,
                    whatsappNumber = config.contact.whatsappNumber,
                    onReturnFm = { isTvMode = false },
                    onOpenFullscreen = onOpenFullscreen,
                    onEnterFullscreen = onEnterVideoFullscreen,
                    onExitFullscreen = onExitVideoFullscreen
                )
            } else {
                // Portada cuadrada limpia (sin artefacto de doble marco)
                FrostedCard(cornerRadius = 28, backgroundColor = Color.White) {
                    AsyncImage(
                        model = config.station.logoUrl,
                        contentDescription = "La Fan 96.9 FM",
                        modifier = Modifier
                            .padding(8.dp)
                            .size(176.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }

                Spacer(Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = CrimsonAccent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = if (sleepMinutesLeft > 0) "EN VIVO · APAGADO EN ${sleepMinutesLeft}M" else "EN VIVO · 96.9 FM",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = CrimsonAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = artist,
                    fontSize = 13.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                // Barra de avance del programa actual + A continuación
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .width(230.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(InkPrimary.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(programProgress)
                            .clip(RoundedCornerShape(50))
                            .background(CrimsonAccent)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "A continuación: $nextShowText",
                    fontSize = 11.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(26.dp)
                ) {
                    FrostedCard(
                        cornerRadius = 50,
                        modifier = Modifier.size(46.dp).clickable { onAdjustVolume(1) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = "Volumen", tint = InkPrimary, modifier = Modifier.size(21.dp))
                        }
                    }

                    FloatingActionButton(
                        onClick = onTogglePlay,
                        containerColor = if (isPlaying) CrimsonAccent else InkPrimary,
                        contentColor = Color.White,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier.size(70.dp)
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    FrostedCard(
                        cornerRadius = 50,
                        modifier = Modifier.size(46.dp).clickable { shareApp(context, "ar.comunicarte.lafan969") }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Outlined.Share, contentDescription = "Compartir", tint = InkPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Banner comercial único con acento rojo lateral (fiel al HTML)
        if (config.contact.advertiseBanner.enabled) {
            val banner = config.contact.advertiseBanner
            FrostedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val commercialWa = banner.whatsappNumber.ifBlank { config.contact.whatsappNumber }
                        val waUrl = "https://wa.me/${commercialWa}?text=${Uri.encode(banner.whatsappMessage)}"
                        openUrl(context, waUrl)
                    },
                cornerRadius = 18
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(CrimsonAccent)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("ESPACIO COMERCIAL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CrimsonAccent)
                            Text(banner.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(banner.subtitle, fontSize = 11.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(shape = RoundedCornerShape(50), color = CrimsonAccent) {
                            Text(
                                text = banner.cta,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

/* ========================= WEBVIEW LOCUCIONAR REUTILIZABLE ========================= */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LocucionarWebView(
    videoUrl: String,
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.javaScriptCanOpenWindowsAutomatically = true
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view != null && callback != null) {
                            onEnterFullscreen(view, callback)
                        }
                    }
                    override fun onHideCustomView() {
                        onExitFullscreen()
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        return true
                    }
                }
                loadUrl(videoUrl)
            }
        },
        onRelease = { webView ->
            webView.loadUrl("about:blank")
            webView.destroy()
        }
    )
}

/* ========================= RADIO TV IN-APP (CON BOTÓN PANTALLA COMPLETA + GIRO HORIZONTAL) ========================= */
@Composable
fun LocucionarVideoSection(
    videoUrl: String,
    currentShowTitle: String,
    whatsappNumber: String,
    onReturnFm: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullscreen: () -> Unit
) {
    val context = LocalContext.current
    var quickMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0A0C10))
        ) {
            LocucionarWebView(
                videoUrl = videoUrl,
                onEnterFullscreen = onEnterFullscreen,
                onExitFullscreen = onExitFullscreen,
                modifier = Modifier.fillMaxSize()
            )

            // Botón nativo garantizado para maximizar y girar a horizontal
            Surface(
                onClick = onOpenFullscreen,
                shape = RoundedCornerShape(50),
                color = Color(0xBB0F172A),
                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = "Pantalla completa", tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Girar / Maximizar", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Programa al aire + Botón Solo Audio (FM)
        FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("AL AIRE AHORA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CrimsonAccent)
                    Text(currentShowTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(
                    onClick = onReturnFm,
                    shape = RoundedCornerShape(50),
                    color = InkPrimary.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = "Solo Audio (FM)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Barra de mensaje rápido al vivo -> WhatsApp del estudio
        FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quickMsg,
                    onValueChange = { quickMsg = it },
                    placeholder = { Text("Escribí tu mensaje para el vivo...", fontSize = 12.sp, color = SlateMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                FilledIconButton(
                    onClick = {
                        if (quickMsg.isBlank()) {
                            Toast.makeText(context, "Escribí un mensaje antes de enviar", Toast.LENGTH_SHORT).show()
                        } else {
                            val text = "[EN VIVO · RADIO TV] La Fan 96.9 FM\nMensaje: ${quickMsg.trim()}"
                            openUrl(context, "https://wa.me/$whatsappNumber?text=${Uri.encode(text)}")
                            quickMsg = ""
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CrimsonAccent, contentColor = Color.White),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Enviar al vivo", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/* ========================= GRILLA REAL DE PROGRAMACIÓN ========================= */
@Composable
fun ScheduleScreen(schedule: List<ScheduleProgram>, currentShowId: String?) {
    val context = LocalContext.current
    var selectedGroup by remember { mutableStateOf(0) }
    val reminders = remember { mutableStateMapOf<String, Boolean>() }

    val filtered = remember(schedule, selectedGroup) {
        when (selectedGroup) {
            0 -> schedule.filter { it.days.any { d -> d in 1..5 } }
            1 -> schedule.filter { 6 in it.days }
            else -> schedule.filter { 7 in it.days }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Text("Grilla de Programación", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Text("Activá la campana para recibir un recordatorio.", fontSize = 12.sp, color = SlateMuted)
        Spacer(Modifier.height(12.dp))

        FrostedSegmentedControl(
            items = listOf("Lun a Vie", "Sábado", "Domingo"),
            selectedIndex = selectedGroup,
            onSelect = { selectedGroup = it }
        )

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 18.dp)
        ) {
            items(filtered, key = { it.id }) { show ->
                val isReminderOn = reminders[show.id] == true
                val isLive = show.id == currentShowId
                FrostedCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18,
                    borderColor = if (isLive) CrimsonAccent.copy(alpha = 0.45f) else FrostedBorder
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${show.startTime} - ${show.endTime}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                                if (show.dayTag.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = InkPrimary.copy(alpha = 0.08f)) {
                                        Text(show.dayTag.uppercase(), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = InkPrimary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                if (isLive) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = CrimsonAccent) {
                                        Text("AL AIRE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(show.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(show.hosts, fontSize = 12.sp, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Surface(
                            onClick = {
                                val next = !isReminderOn
                                reminders[show.id] = next
                                val msg = if (next) "Recordatorio activado: ${show.title}" else "Recordatorio quitado"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            shape = CircleShape,
                            color = if (isReminderOn) CrimsonAccent else InkPrimary.copy(alpha = 0.06f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (isReminderOn) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
                                    contentDescription = "Recordatorio",
                                    tint = if (isReminderOn) Color.White else SlateMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ========================= WHATSAPP AL ESTUDIO (3 MOTIVOS EXACTOS) ========================= */
@Composable
fun WhatsAppScreen(config: RemoteConfig) {
    val context = LocalContext.current
    val categories = listOf(
        Triple("Saludo / Pedido", Icons.Outlined.MusicNote, 0),
        Triple("Sorteo", Icons.Outlined.CardGiftcard, 1),
        Triple("Reclamos", Icons.Outlined.WarningAmber, 2)
    )
    val services = listOf("Corte de luz", "Falta de agua", "Alumbrado público", "Calles / Basura", "Otro servicio")

    var selectedCat by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var barrio by remember { mutableStateOf("") }
    var selectedService by remember { mutableStateOf(services[0]) }
    var serviceMenuOpen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color(0xD9FFFFFF),
        focusedBorderColor = InkPrimary,
        unfocusedBorderColor = FrostedBorder
    )

    val previewText = remember(selectedCat, name, dni, barrio, selectedService, message) {
        val cleanName = name.trim().ifBlank { "Oyente" }
        val cleanMsg = message.trim()
        when (selectedCat) {
            1 -> "[SORTEO] La Fan 96.9 FM\nNombre: $cleanName\nDNI (últ. 3): ${dni.trim().ifBlank { "---" }}\nBarrio: ${barrio.trim().ifBlank { "Sin indicar" }}\nMensaje: ${cleanMsg.ifBlank { "Quiero participar del sorteo." }}"
            2 -> "[RECLAMO POR SERVICIO] La Fan 96.9 FM\nNombre: $cleanName\nBarrio: ${barrio.trim().ifBlank { "Sin indicar" }}\nServicio: $selectedService\nDetalle: ${cleanMsg.ifBlank { "Sin detalle adicional." }}"
            else -> "[SALUDO / PEDIDO] La Fan 96.9 FM\nNombre: $cleanName\nMensaje / Canción: ${cleanMsg.ifBlank { "Saludos a todo el equipo de La Fan 96.9." }}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("WhatsApp del Estudio", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Text("Línea directa ${config.contact.whatsappDisplay} · Elegí el motivo.", fontSize = 12.sp, color = SlateMuted)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { (label, icon, idx) ->
                val active = selectedCat == idx
                FrostedCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedCat = idx },
                    cornerRadius = 14,
                    backgroundColor = if (active) CrimsonAccent.copy(alpha = 0.10f) else FrostedSurface,
                    borderColor = if (active) CrimsonAccent else FrostedBorder
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (active) CrimsonAccent else SlateMuted, modifier = Modifier.size(18.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) CrimsonAccent else SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre", fontSize = 12.sp) },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        if (selectedCat == 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dni,
                    onValueChange = { if (it.length <= 3) dni = it.filter(Char::isDigit) },
                    label = { Text("Últ. 3 DNI", fontSize = 12.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = barrio,
                    onValueChange = { barrio = it },
                    label = { Text("Barrio", fontSize = 12.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }

        if (selectedCat == 2) {
            OutlinedTextField(
                value = barrio,
                onValueChange = { barrio = it },
                label = { Text("Barrio", fontSize = 12.sp) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            ExposedDropdownMenuBox(
                expanded = serviceMenuOpen,
                onExpandedChange = { serviceMenuOpen = it }
            ) {
                OutlinedTextField(
                    value = selectedService,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tipo de reclamo por servicio", fontSize = 12.sp) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceMenuOpen) },
                    colors = fieldColors,
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = serviceMenuOpen,
                    onDismissRequest = { serviceMenuOpen = false }
                ) {
                    services.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item) },
                            onClick = {
                                selectedService = item
                                serviceMenuOpen = false
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = {
                Text(
                    text = when (selectedCat) {
                        2 -> "Detalle del reclamo"
                        1 -> "Mensaje"
                        else -> "Mensaje o canción pedida"
                    },
                    fontSize = 12.sp
                )
            },
            minLines = 3,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("VISTA PREVIA EN ESTUDIO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SlateMuted)
                Spacer(Modifier.height(4.dp))
                Text(previewText, fontSize = 12.sp, color = InkPrimary, lineHeight = 17.sp)
            }
        }

        Button(
            onClick = {
                val url = "https://wa.me/${config.contact.whatsappNumber}?text=${Uri.encode(previewText)}"
                openUrl(context, url)
            },
            colors = ButtonDefaults.buttonColors(containerColor = InkPrimary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Enviar al Estudio", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
    }
}

/* ========================= REDES Y CONTACTO (POLÍTICA INTERNA) ========================= */
@Composable
fun SocialScreen(config: RemoteConfig, onOpenPrivacy: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Redes y Contacto", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Text("Conectá con La Fan 96.9 FM en sus canales oficiales.", fontSize = 12.sp, color = SlateMuted)

        FrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
            Column {
                SocialRow(Icons.Outlined.Public, "Facebook", "RADIO FAN CASTELLI CHACO") { openUrl(context, config.contact.social.facebook) }
                HorizontalDivider(color = FrostedBorder)
                SocialRow(Icons.Outlined.CameraAlt, "Instagram", "@radio_fan96.9") { openUrl(context, config.contact.social.instagram) }
                HorizontalDivider(color = FrostedBorder)
                SocialRow(Icons.Outlined.PlayCircle, "YouTube", "@radiofanenvivo") { openUrl(context, config.contact.social.youtube) }
                HorizontalDivider(color = FrostedBorder)
                SocialRow(Icons.Outlined.Language, "Sitio Web", "lafanradio.com") { openUrl(context, config.contact.social.website) }
                HorizontalDivider(color = FrostedBorder)
                SocialRow(Icons.Outlined.Share, "Compartir App", "Recomendá La Fan 96.9 FM") { shareApp(context, "ar.comunicarte.lafan969") }
                HorizontalDivider(color = FrostedBorder)
                SocialRow(Icons.Outlined.Shield, "Política de Privacidad", "Ver seguridad y datos en la app", onClick = onOpenPrivacy)
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "La Fan 96.9 FM · Juan José Castelli, Chaco\nDesarrollado por ${config.branding.producerSignature}",
            fontSize = 11.sp,
            color = SlateMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun SocialRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(InkPrimary.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                Text(subtitle, fontSize = 11.sp, color = SlateMuted)
            }
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(18.dp))
    }
}

/* ========================= POLÍTICA DE PRIVACIDAD INTERNA ========================= */
@Composable
fun PrivacyPolicyModal(privacyUrl: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x990F172A))
            .clickable(onClick = onDismiss)
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        FrostedCard(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .clickable(enabled = false) {},
            cornerRadius = 24,
            backgroundColor = Color(0xFFF4F7FB)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = CrimsonAccent)
                        Text("Privacidad y Seguridad", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = InkPrimary)
                    }
                }

                HorizontalDivider(color = FrostedBorder, modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("La Fan 96.9 FM · Juan José Castelli, Chaco", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrimsonAccent)
                    Text(
                        "La aplicación oficial de La Fan 96.9 FM, desarrollada por Comunicarte Argentina, respeta y protege la privacidad de todos sus oyentes.",
                        fontSize = 13.sp, color = InkPrimary, lineHeight = 19.sp
                    )

                    PolicySection("1. Sin recopilación de datos", "Esta aplicación no recopila, almacena, vende ni comparte datos personales en servidores propios ni de terceros, y no integra rastreadores publicitarios.")
                    PolicySection("2. Mensajes por WhatsApp", "Los datos que escribís voluntariamente en el apartado de contacto (nombre, barrio, últimos 3 del DNI para sorteos o reclamos) se envían únicamente cuando tocás Enviar, abriendo directamente tu WhatsApp hacia el estudio (+54 9 3644 505005).")
                    PolicySection("3. Permisos de la aplicación", "• Internet y red: para reproducir la FM, Radio TV en vivo, clima de Castelli y grilla.\n• Servicio multimedia: para mantener la radio sonando con pantalla bloqueada y Bluetooth del auto.\n• Notificaciones: para controles del reproductor y recordatorios.")
                    PolicySection("4. Seguridad", "Todas las conexiones de audio, video y datos utilizan cifrado en tránsito HTTPS / TLS.")
                    PolicySection("5. Contacto", "Consultas sobre privacidad y soporte: fmradiofan@hotmail.com")
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openUrl(context, privacyUrl) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Ver web", fontSize = 12.sp, color = InkPrimary)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Entendido", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
        Text(body, fontSize = 12.sp, color = SlateMuted, lineHeight = 18.sp)
    }
}

/* ========================= TEMPORIZADOR (SLEEP TIMER) ========================= */
@Composable
fun TimerModal(
    sleepMinutesLeft: Int,
    onSelectSleep: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Temporizador de apagado", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (sleepMinutesLeft > 0) "La radio se apagará en $sleepMinutesLeft minutos." else "Elegí en cuántos minutos pausar automáticamente la radio.",
                    fontSize = 13.sp,
                    color = SlateMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        FilledTonalButton(
                            onClick = { onSelectSleep(mins); onDismiss() },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("${mins}m", fontSize = 12.sp) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelectSleep(0); onDismiss() }) { Text("Desactivar", color = CrimsonAccent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

/* ========================= MODO CONDUCCIÓN (OSCURO ALTO CONTRASTE) ========================= */
@Composable
fun DrivingModeOverlay(
    isPlaying: Boolean,
    title: String,
    artist: String,
    logoUrl: String,
    onTogglePlay: () -> Unit,
    onVolumeDelta: (Int) -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DriveBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MODO CONDUCCIÓN", color = CrimsonAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.5.sp)
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = DriveSurface, contentColor = DriveText),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salir", fontWeight = FontWeight.Bold)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(22.dp))
            )
            Text(title, color = DriveText, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text("$artist · 96.9 MHz", color = Color(0xFF94A3B8), fontSize = 14.sp, textAlign = TextAlign.Center)

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { onVolumeDelta(-1) },
                    modifier = Modifier.size(64.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = DriveSurface, contentColor = DriveText)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Bajar volumen", modifier = Modifier.size(28.dp))
                }

                FloatingActionButton(
                    onClick = onTogglePlay,
                    containerColor = CrimsonAccent,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(108.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play o Pausa",
                        modifier = Modifier.size(54.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = { onVolumeDelta(1) },
                    modifier = Modifier.size(64.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = DriveSurface, contentColor = DriveText)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Subir volumen", modifier = Modifier.size(28.dp))
                }
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = DriveSurface) {
            Text(
                text = "Audio HD · Bluetooth Metadata Activo",
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

/* ========================= HELPERS ========================= */
private fun currentDayOfWeek1To7(): Int {
    val cal = Calendar.getInstance()
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        else -> 7
    }
}

private fun findCurrentProgram(schedule: List<ScheduleProgram>): ScheduleProgram? {
    val cal = Calendar.getInstance()
    val dow = currentDayOfWeek1To7()
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return schedule.firstOrNull { prog ->
        if (dow !in prog.days) return@firstOrNull false
        nowMinutes in parseMinutes(prog.startTime) until parseMinutes(prog.endTime)
    }
}

private fun findNextProgram(schedule: List<ScheduleProgram>): ScheduleProgram? {
    val cal = Calendar.getInstance()
    val dow = currentDayOfWeek1To7()
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val today = schedule.filter { dow in it.days }.sortedBy { parseMinutes(it.startTime) }
    return today.firstOrNull { parseMinutes(it.startTime) > nowMinutes } ?: today.firstOrNull()
}

private fun calcProgramProgress(prog: ScheduleProgram?): Float {
    if (prog == null) return 0.5f
    val cal = Calendar.getInstance()
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val start = parseMinutes(prog.startTime)
    val end = parseMinutes(prog.endTime)
    if (end <= start) return 0.5f
    return ((nowMinutes - start).toFloat() / (end - start).toFloat()).coerceIn(0.05f, 1f)
}

private fun parseMinutes(hhmm: String): Int {
    val parts = hhmm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return h * 60 + m
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show()
    }
}
private fun shareApp(context: Context, packageName: String) {
    val playUrl = "https://play.google.com/store/apps/details?id=$packageName"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, "Escuchá La Fan 96.9 FM de Juan José Castelli, Chaco y descargá la app: $playUrl")
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, "Compartir La Fan 96.9 FM"))
}
