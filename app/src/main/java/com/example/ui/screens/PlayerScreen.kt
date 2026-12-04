package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.CatalogItem
import com.example.data.model.MediaType
import com.example.data.model.StreamingQuality
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.MauveSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import kotlinx.coroutines.delay
import java.util.Locale

private data class VideoQualityOption(
    val id: String,
    val label: String,
    val isAuto: Boolean = false,
    val maxBitrateBps: Int? = null,
    val group: Tracks.Group? = null,
    val trackIndex: Int = -1,
    val isSelected: Boolean = false,
)

private data class SubtitleTrackOption(
    val id: String,
    val label: String,
    val isOff: Boolean = false,
    val group: Tracks.Group? = null,
    val trackIndex: Int = -1,
    val isSelected: Boolean = false,
)

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    item: CatalogItem?,
    episodeId: String?,
    initialPositionMs: Long,
    preferredQuality: StreamingQuality,
    subtitlesDefault: Boolean,
    dataSaverMode: Boolean,
    onSaveProgress: (playbackId: String, title: String, mediaType: MediaType, posMs: Long, durMs: Long, completed: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (item == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Vidéo introuvable", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Button(onClick = onBack) { Text("Retour") }
            }
        }
        return
    }

    val context = LocalContext.current
    val activity = context as? Activity
    val episode = item.resolveEpisode(episodeId)
    val playbackId = item.primaryPlaybackId(episodeId)
    val streamUrl = item.resolveStreamUrl(episodeId)
    val displayTitle = if (episode != null) {
        "${item.title} · S0${episode.seasonNumber}E0${episode.episodeNumber} — ${episode.title}"
    } else {
        item.title
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(initialPositionMs) }
    var durationMs by remember { mutableLongStateOf((episode?.durationMinutes ?: item.durationMinutes) * 60_000L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(initialPositionMs) }
    var volume by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showVolumeControl by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var activeMaxBitrate by remember(preferredQuality, dataSaverMode) {
        mutableStateOf(
            if (dataSaverMode) StreamingQuality.LOW_DATA.maxBitrateBps
            else preferredQuality.maxBitrateBps
        )
    }

    val latestSaveProgress by rememberUpdatedState(onSaveProgress)

    val exoPlayer = remember(streamUrl) {
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setMaxVideoBitrate(activeMaxBitrate)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesDefault)
                .build()
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (dataSaverMode) 8_000 else 15_000,
                if (dataSaverMode) 20_000 else 45_000,
                1_500,
                3_000,
            )
            .build()

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build().apply {
                setMediaItem(MediaItem.fromUri(streamUrl))
                if (initialPositionMs > 2_000L) {
                    seekTo(initialPositionMs)
                }
                playWhenReady = true
                prepare()
            }
    }

    // Apply fullscreen orientation + system bars
    LaunchedEffect(isFullscreen) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullscreen) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Listen to ExoPlayer events & clean up
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    latestSaveProgress(playbackId, displayTitle, item.mediaType, pos, dur, false)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                    val realDur = exoPlayer.duration
                    if (realDur > 0L) durationMs = realDur
                } else if (playbackState == Player.STATE_ENDED) {
                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
                    latestSaveProgress(playbackId, displayTitle, item.mediaType, dur, dur, true)
                    controlsVisible = true
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                controlsVisible = true
                playbackError = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                        "Connexion réseau interrompue ou trop lente. Vérifiez votre accès Internet et réessayez."
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                        "Cette source vidéo est temporairement indisponible (${error.errorCodeName})."
                    else ->
                        "Erreur de lecture : ${error.localizedMessage ?: error.errorCodeName}"
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val ended = exoPlayer.playbackState == Player.STATE_ENDED || (dur > 0L && pos >= dur - 3_000L)
            latestSaveProgress(playbackId, displayTitle, item.mediaType, pos, dur, ended)

            exoPlayer.removeListener(listener)
            exoPlayer.release()

            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Poll playback position & persist progress periodically
    LaunchedEffect(exoPlayer) {
        var tickCount = 0
        while (true) {
            if (!isScrubbing) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val realDur = exoPlayer.duration
                if (realDur > 0L) durationMs = realDur
            }
            if (exoPlayer.isPlaying) {
                tickCount++
                if (tickCount % 5 == 0) {
                    latestSaveProgress(
                        playbackId,
                        displayTitle,
                        item.mediaType,
                        exoPlayer.currentPosition.coerceAtLeast(0L),
                        durationMs,
                        false,
                    )
                }
            }
            delay(1000L)
        }
    }

    // Auto-hide player HUD when playing
    LaunchedEffect(controlsVisible, isPlaying, showQualitySheet, showSubtitleSheet, showVolumeControl) {
        if (controlsVisible && isPlaying && !showQualitySheet && !showSubtitleSheet && !showVolumeControl && playbackError == null) {
            delay(4000L)
            controlsVisible = false
        }
    }

    val qualityOptions = remember(currentTracks, activeMaxBitrate) {
        buildVideoQualityOptions(currentTracks, activeMaxBitrate)
    }
    val subtitleOptions = remember(currentTracks, exoPlayer.trackSelectionParameters) {
        buildSubtitleOptions(currentTracks, exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { controlsVisible = !controlsVisible },
            )
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering Spinner
        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = ElectricViolet,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(52.dp),
            )
        }

        // Error State Overlay
        if (playbackError != null) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.94f),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .border(1.dp, ErrorCrimson.copy(alpha = 0.6f), MaterialTheme.shapes.large)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorCrimson,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = "Lecture impossible",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                playbackError = null
                                isBuffering = true
                                exoPlayer.prepare()
                                exoPlayer.play()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                            modifier = Modifier.testTag("player_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Réessayer")
                        }
                        OutlinedButton(
                            onClick = {
                                activeMaxBitrate = StreamingQuality.LOW_DATA.maxBitrateBps
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setMaxVideoBitrate(activeMaxBitrate)
                                    .build()
                                playbackError = null
                                isBuffering = true
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        ) {
                            Text("Mode connexion lente", color = MauveSoft)
                        }
                    }
                }
            }
        }

        // Custom Cinematic Player HUD
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.82f),
                                ObsidianBlack.copy(alpha = 0.25f),
                                ObsidianBlack.copy(alpha = 0.88f),
                            )
                        )
                    )
                    .then(
                        if (isFullscreen) Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                        else Modifier.windowInsetsPadding(WindowInsets.safeDrawing).navigationBarsPadding().padding(16.dp)
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Quitter le lecteur",
                                tint = Color.White,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.licenseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MauveSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = { showVolumeControl = !showVolumeControl },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("player_volume_button")
                        ) {
                            Icon(
                                imageVector = if (isMuted || volume == 0f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Volume",
                                tint = Color.White,
                            )
                        }

                        IconButton(
                            onClick = { showSubtitleSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("player_subtitles_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ClosedCaption,
                                contentDescription = "Sous-titres",
                                tint = if (subtitleOptions.any { !it.isOff && it.isSelected }) MauveGlow else Color.White,
                            )
                        }

                        IconButton(
                            onClick = { showQualitySheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("player_quality_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Qualité vidéo",
                                tint = Color.White,
                            )
                        }
                    }
                }

                // Inline Volume Slider Popover
                if (showVolumeControl) {
                    Surface(
                        color = ObsidianElevated.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 56.dp, end = 8.dp)
                            .width(220.dp)
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else volume
                                }
                            ) {
                                Icon(
                                    imageVector = if (isMuted || volume == 0f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Couper le son",
                                    tint = MauveGlow,
                                )
                            }
                            Slider(
                                value = if (isMuted) 0f else volume,
                                onValueChange = { newVol ->
                                    volume = newVol
                                    isMuted = newVol == 0f
                                    exoPlayer.volume = newVol
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = MauveGlow,
                                    activeTrackColor = ElectricViolet,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Center Transport Controls
                if (playbackError == null) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                currentPositionMs = target
                            },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(ObsidianElevated.copy(alpha = 0.65f))
                                .testTag("player_replay_10s")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Reculer de 10 secondes",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                    exoPlayer.seekTo(0L)
                                    exoPlayer.play()
                                } else if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                            },
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(ElectricViolet)
                                .testTag("player_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Lecture",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs)
                                exoPlayer.seekTo(target)
                                currentPositionMs = target
                            },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(ObsidianElevated.copy(alpha = 0.65f))
                                .testTag("player_forward_10s")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Avancer de 10 secondes",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }

                // Bottom Seekbar & Fullscreen Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val sliderMax = durationMs.coerceAtLeast(1000L).toFloat()
                    val displayedPos = if (isScrubbing) scrubPositionMs else currentPositionMs
                    Slider(
                        value = displayedPos.coerceIn(0L, durationMs.coerceAtLeast(1000L)).toFloat(),
                        onValueChange = { value ->
                            isScrubbing = true
                            scrubPositionMs = value.toLong()
                        },
                        onValueChangeFinished = {
                            exoPlayer.seekTo(scrubPositionMs)
                            currentPositionMs = scrubPositionMs
                            isScrubbing = false
                        },
                        valueRange = 0f..sliderMax,
                        colors = SliderDefaults.colors(
                            thumbColor = MauveGlow,
                            activeTrackColor = ElectricViolet,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${formatTimestamp(displayedPos)} / ${formatTimestamp(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )

                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("player_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreen) "Quitter le plein écran" else "Plein écran",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }

    // Quality Selector Bottom Sheet
    if (showQualitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            containerColor = ObsidianSurface,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Qualité de diffusion",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                qualityOptions.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (option.isAuto) {
                                    val bitrate = option.maxBitrateBps ?: Int.MAX_VALUE
                                    activeMaxBitrate = bitrate
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                        .setMaxVideoBitrate(bitrate)
                                        .build()
                                } else if (option.group != null && option.trackIndex >= 0) {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setOverrideForType(
                                            TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex)
                                        )
                                        .build()
                                }
                                showQualitySheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = option.isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = ElectricViolet),
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (option.isSelected) MauveSoft else Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Subtitles Selector Bottom Sheet
    if (showSubtitleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSubtitleSheet = false },
            containerColor = ObsidianSurface,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Sous-titres",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                if (subtitleOptions.size <= 1) {
                    Text(
                        text = "Aucune piste de sous-titres n'est disponible pour cette vidéo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                subtitleOptions.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (option.isOff) {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        .build()
                                } else if (option.group != null && option.trackIndex >= 0) {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(option.group.mediaTrackGroup, option.trackIndex)
                                        )
                                        .build()
                                }
                                showSubtitleSheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = option.isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = ElectricViolet),
                        )
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (option.isSelected) MauveSoft else Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun buildVideoQualityOptions(tracks: Tracks, activeMaxBitrate: Int): List<VideoQualityOption> {
    val options = mutableListOf<VideoQualityOption>()
    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
    val hasExplicitOverride = videoGroups.any { group ->
        (0 until group.length).any { idx -> group.isTrackSelected(idx) }
    } && activeMaxBitrate == Int.MAX_VALUE

    options.add(
        VideoQualityOption(
            id = "auto",
            label = "Automatique (adaptatif)",
            isAuto = true,
            maxBitrateBps = Int.MAX_VALUE,
            isSelected = !hasExplicitOverride && activeMaxBitrate == Int.MAX_VALUE,
        )
    )
    options.add(
        VideoQualityOption(
            id = "low_data",
            label = "Économie de données (connexion lente)",
            isAuto = true,
            maxBitrateBps = StreamingQuality.LOW_DATA.maxBitrateBps,
            isSelected = activeMaxBitrate == StreamingQuality.LOW_DATA.maxBitrateBps,
        )
    )

    val seenHeights = mutableSetOf<String>()
    for (group in videoGroups) {
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val format = group.getTrackFormat(i)
            val height = format.height
            val bitrateKbps = if (format.bitrate > 0) format.bitrate / 1000 else 0
            if (height > 0) {
                val key = "${height}p_$bitrateKbps"
                if (seenHeights.add(key)) {
                    val label = if (bitrateKbps > 0) "${height}p (${bitrateKbps} kbps)" else "${height}p"
                    options.add(
                        VideoQualityOption(
                            id = key,
                            label = label,
                            group = group,
                            trackIndex = i,
                            isSelected = group.isTrackSelected(i) && activeMaxBitrate == Int.MAX_VALUE,
                        )
                    )
                }
            }
        }
    }

    return options
}

private fun buildSubtitleOptions(tracks: Tracks, isTextDisabled: Boolean): List<SubtitleTrackOption> {
    val options = mutableListOf<SubtitleTrackOption>()
    val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val anySelected = !isTextDisabled && textGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }

    options.add(
        SubtitleTrackOption(
            id = "off",
            label = "Désactivés",
            isOff = true,
            isSelected = isTextDisabled || !anySelected,
        )
    )

    var indexCounter = 1
    for (group in textGroups) {
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val format = group.getTrackFormat(i)
            val langName = format.language?.let { code ->
                Locale.forLanguageTag(code).getDisplayName(Locale.FRENCH).replaceFirstChar { it.uppercase() }
            } ?: format.label ?: "Piste $indexCounter"
            options.add(
                SubtitleTrackOption(
                    id = "sub_${indexCounter++}",
                    label = langName,
                    group = group,
                    trackIndex = i,
                    isSelected = !isTextDisabled && group.isTrackSelected(i),
                )
            )
        }
    }

    return options
}
