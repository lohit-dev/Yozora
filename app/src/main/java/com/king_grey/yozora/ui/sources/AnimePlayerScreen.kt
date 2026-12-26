package com.king_grey.yozora.ui.sources

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Rational
import android.util.TypedValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.king_grey.yozora.R
import com.king_grey.yozora.data.downloads.AnimeDownloadsViewModel
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.player.BareIcon
import com.king_grey.yozora.ui.player.EpisodeList
import com.king_grey.yozora.ui.player.OnVideo
import com.king_grey.yozora.ui.player.OnVideoDim
import com.king_grey.yozora.ui.player.PanelChoice
import com.king_grey.yozora.ui.player.PanelLabel
import com.king_grey.yozora.ui.player.PanelNote
import com.king_grey.yozora.ui.player.PanelScroll
import com.king_grey.yozora.ui.player.PlayerAction
import com.king_grey.yozora.ui.player.PlayerTopBar
import com.king_grey.yozora.ui.player.SeekFlash
import com.king_grey.yozora.ui.player.Segments
import com.king_grey.yozora.ui.player.SidePanel
import com.king_grey.yozora.ui.player.Times
import com.king_grey.yozora.ui.player.Transport
import com.king_grey.yozora.ui.player.cutoutSide
import kotlinx.coroutines.delay
import java.util.Locale

private enum class Panel { Episodes, Tracks, Playback }

private val Speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * The full screen player. [episodes] and [currentEpisode] feed the episode list, Next and Up next;
 * [videos] are the other qualities or hosts for this episode. Switching between them keeps your place.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun AnimePlayerScreen(
    video: AnimeVideo,
    title: String,
    onBack: () -> Unit,
    showTitle: String? = null,
    videos: List<AnimeVideo> = emptyList(),
    onSelectVideo: (AnimeVideo) -> Unit = {},
    episodes: List<SourceEpisodeUi> = emptyList(),
    currentEpisode: String? = null,
    onPlayEpisode: (SourceEpisodeUi) -> Unit = {},
    loadingEpisode: Boolean = false,
    episodeError: String? = null,
    downloadId: String? = null,
    downloadsViewModel: AnimeDownloadsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? ComponentActivity }
    val settings by downloadsViewModel.settings.collectAsStateWithLifecycle()
    // Dubbed playback starts without subtitles; they stay available in the panel.
    val subtitlesOffByDefault = video.isDubVariant() || !settings.isOn(Toggle.SubtitlesAlways)

    val player = remember(video.url) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(downloadsViewModel.cacheDataSourceFactory(video)))
            .build()
    }
    // Kept per episode, so changing quality or rotating carries on from the same second.
    var savedPosition by rememberSaveable(currentEpisode) { mutableLongStateOf(0L) }
    var speed by rememberSaveable { mutableFloatStateOf(1f) }
    var fill by rememberSaveable { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }

    var playing by remember(player) { mutableStateOf(true) }
    var playbackState by remember(player) { mutableIntStateOf(Player.STATE_IDLE) }
    var failure by remember(player) { mutableStateOf<PlaybackException?>(null) }
    var tracks by remember(player) { mutableStateOf(Tracks.EMPTY) }
    var subtitlesOff by remember(player) { mutableStateOf(false) }
    // Track types where a particular track was picked, rather than left automatic.
    var chosen by remember(player) { mutableStateOf(emptySet<Int>()) }
    var position by remember(player) { mutableLongStateOf(savedPosition) }
    var duration by remember(player) { mutableLongStateOf(0L) }

    var controls by remember { mutableStateOf(true) }
    var panel by remember { mutableStateOf<Panel?>(null) }
    var locked by rememberSaveable { mutableStateOf(false) }
    var unlockShown by remember { mutableStateOf(false) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    var flash by remember { mutableIntStateOf(0) }
    var inPip by remember { mutableStateOf(activity?.isInPictureInPictureMode == true) }
    var upNextDismissed by remember(currentEpisode) { mutableStateOf(false) }
    // Bumped on every touch of a control, to restart the hide timer.
    var touched by remember { mutableIntStateOf(0) }

    // Sources often list the newest first; "next" means the next number.
    val ordered = remember(episodes) { episodes.sortedBy { it.number } }
    val index = ordered.indexOfFirst { it.url == currentEpisode }
    val next = if (index >= 0) ordered.getOrNull(index + 1) else null

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                playing = playWhenReady
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) failure = null
                if (state == Player.STATE_ENDED) downloadsViewModel.onPlaybackCompleted(downloadId)
            }

            override fun onPlayerError(error: PlaybackException) {
                failure = error
            }

            override fun onTracksChanged(value: Tracks) {
                tracks = value
            }
        }
        player.addListener(listener)
        player.setMediaItem(video.toMediaItem(subtitlesOffByDefault), savedPosition)
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player, subtitlesOffByDefault) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, subtitlesOffByDefault)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setPreferredTextLanguage(if (subtitlesOffByDefault) null else "en")
            .build()
        subtitlesOff = subtitlesOffByDefault
    }

    LaunchedEffect(player) {
        while (true) {
            if (player.playbackState == Player.STATE_READY) {
                position = player.currentPosition
                savedPosition = position
            }
            duration = player.duration.coerceAtLeast(0L)
            delay(250)
        }
    }

    LaunchedEffect(controls, playing, scrub, panel, touched) {
        if (controls && playing && scrub == null && panel == null) {
            delay(3500)
            controls = false
        }
    }
    LaunchedEffect(flash) {
        if (flash != 0) {
            delay(800)
            flash = 0
        }
    }
    LaunchedEffect(unlockShown) {
        if (unlockShown) {
            delay(3000)
            unlockShown = false
        }
    }

    // Leaving the app pauses; picture in picture does not stop the activity, so it keeps playing there.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { player.pause() }

    ImmersiveLandscape()
    val view = LocalView.current
    DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> { inPip = it.isInPictureInPictureMode }
        activity?.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity?.removeOnPictureInPictureModeChangedListener(listener) }
    }

    BackHandler(enabled = panel != null || locked) {
        if (locked) unlockShown = true else panel = null
    }

    fun seekBy(seconds: Int) {
        val target = (player.currentPosition + seconds * 1000L).coerceAtLeast(0L)
        player.seekTo(if (duration > 0) target.coerceAtMost(duration) else target)
        position = player.currentPosition
        touched++
    }

    fun toggle() {
        if (playbackState == Player.STATE_ENDED) {
            player.seekTo(0)
            player.play()
        } else {
            player.playWhenReady = !playing
        }
        touched++
    }

    val isLocked by rememberUpdatedState(locked)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    subtitleView?.apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                    }
                }
            },
            update = {
                it.player = player
                it.resizeMode = fill
                it.subtitleView?.applySubtitleSettings(settings)
            },
        )
        if (inPip) return@Box

        // Under the controls: one tap shows or hides them, two taps seek.
        Box(
            Modifier.fillMaxSize().pointerInput(player) {
                detectTapGestures(
                    onTap = {
                        when {
                            isLocked -> unlockShown = !unlockShown
                            panel != null -> panel = null
                            else -> controls = !controls
                        }
                    },
                    onDoubleTap = { at ->
                        if (!isLocked && panel == null) {
                            val step = if (at.x > size.width / 2) 10 else -10
                            // Taps in the same direction add up.
                            flash = if (flash * step > 0) flash + step else step
                            seekBy(step)
                        }
                    },
                )
            },
        )

        if (flash != 0) {
            SeekFlash(
                flash,
                Modifier.align(if (flash > 0) Alignment.CenterEnd else Alignment.CenterStart).fillMaxWidth(0.4f).fillMaxHeight(),
            )
        }

        val failed = failure != null || episodeError != null
        val ended = playbackState == Player.STATE_ENDED
        val upNext = ended && next != null && !upNextDismissed && !loadingEpisode && !failed && !locked

        val side = cutoutSide()
        if (failed && !locked) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)))

        AnimatedVisibility(controls && !locked && panel == null && !upNext, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.75f),
                            0.35f to Color.Black.copy(alpha = 0.15f),
                            0.55f to Color.Black.copy(alpha = 0.15f),
                            1f to Color.Black.copy(alpha = 0.9f),
                        ),
                    ),
            ) {
                Column(Modifier.align(Alignment.TopCenter).padding(horizontal = side)) {
                    PlayerTopBar(title, listOfNotNull(showTitle, video.qualityWithServer()).joinToString(" \u00B7 "), onBack) {
                        if (activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true) {
                            BareIcon(R.drawable.ic_pip, stringResource(R.string.player_pip), {
                                activity.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
                            })
                        }
                        BareIcon(R.drawable.ic_more, stringResource(R.string.player_playback), { panel = Panel.Playback })
                    }
                }
                // Centred on the picture itself, not on what the cutout leaves.
                if (!failed && !loadingEpisode && playbackState != Player.STATE_BUFFERING && scrub == null) {
                    Transport(playing && !ended, ::toggle, { seekBy(-10) }, { seekBy(10) }, Modifier.align(Alignment.Center))
                }
                // 12 here, and 12 more on the times and slider, so they line up with the icons inside the text buttons.
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = side + 12.dp, vertical = 8.dp)) {
                    val shown = scrub?.let { (it * duration).toLong() } ?: position
                    val jump = if (scrub != null) "  " + signedTime(shown - position) else ""
                    val seekLabel = stringResource(R.string.player_seek)
                    Column(Modifier.padding(horizontal = 12.dp)) {
                        Times(formatPlayerTime(shown) + jump, formatPlayerTime(duration))
                        Slider(
                            value = scrub ?: fraction(position, duration),
                            onValueChange = { if (duration > 0) scrub = it },
                            onValueChangeFinished = {
                                scrub?.let {
                                    player.seekTo((it * duration).toLong())
                                    position = player.currentPosition
                                }
                                scrub = null
                                touched++
                            },
                            modifier = Modifier.semantics { contentDescription = seekLabel },
                            colors = SliderDefaults.colors(
                                thumbColor = OnVideo,
                                activeTrackColor = OnVideo,
                                inactiveTrackColor = OnVideo.copy(alpha = 0.24f),
                            ),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (episodes.isNotEmpty()) {
                            PlayerAction(R.drawable.ic_episodes, stringResource(R.string.details_episodes_title)) { panel = Panel.Episodes }
                        }
                        PlayerAction(R.drawable.ic_subs, stringResource(R.string.player_tracks)) { panel = Panel.Tracks }
                        PlayerAction(R.drawable.ic_speed, speedLabel(speed)) { panel = Panel.Playback }
                        PlayerAction(R.drawable.ic_lock, stringResource(R.string.player_lock)) {
                            locked = true
                            unlockShown = true
                        }
                        Spacer(Modifier.weight(1f))
                        if (next != null) {
                            PlayerAction(R.drawable.ic_skip, stringResource(R.string.player_next)) { onPlayEpisode(next) }
                        }
                    }
                }
            }
        }

        if ((playbackState == Player.STATE_BUFFERING || loadingEpisode) && !failed) {
            LoadingIndicator(Modifier.align(Alignment.Center).size(72.dp), color = OnVideo)
        }

        // Only shows after a tap, so unlocking takes two deliberate touches.
        AnimatedVisibility(
            locked && unlockShown,
            Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PlayerAction(R.drawable.ic_unlock, stringResource(R.string.player_unlock)) {
                locked = false
                unlockShown = false
                controls = true
            }
        }

        if (upNext && next != null) {
            UpNext(next, onPlay = { onPlayEpisode(next) }, onCancel = { upNextDismissed = true }, Modifier.align(Alignment.CenterEnd))
        }

        if (failed && !locked) {
            val other = videos.firstOrNull { it.url != video.url }
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 24.dp).widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.player_error), style = MaterialTheme.typography.titleMedium, color = OnVideo, textAlign = TextAlign.Center)
                Text(
                    episodeError ?: failure?.errorCodeName.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnVideoDim,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (other != null) {
                        Button(
                            onClick = { onSelectVideo(other) },
                            colors = ButtonDefaults.buttonColors(containerColor = OnVideo, contentColor = Color.Black),
                        ) { Text(stringResource(R.string.player_try, other.qualityWithServer()), maxLines = 1) }
                    }
                    TextButton(onClick = {
                        if (episodeError != null && next != null) {
                            onPlayEpisode(next)
                        } else {
                            failure = null
                            player.prepare()
                        }
                    }) { Text(stringResource(R.string.action_retry), color = OnVideo) }
                }
            }
        }

        // The error message has no top bar of its own, so keep a way out.
        if (failed && !locked && !controls) {
            BareIcon(R.drawable.ic_back, stringResource(R.string.back), onBack, Modifier.padding(start = side + 12.dp, top = 8.dp))
        }

        // Remembers the last panel so it still has content while sliding out.
        var shownPanel by remember { mutableStateOf(Panel.Playback) }
        panel?.let { shownPanel = it }
        AnimatedVisibility(
            panel != null,
            Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
        ) {
            val close = { panel = null }
            when (shownPanel) {
                Panel.Episodes -> SidePanel(stringResource(R.string.details_episodes_title), 360.dp, close) {
                    EpisodeList(ordered, index) {
                        panel = null
                        if (it.url != currentEpisode) onPlayEpisode(it)
                    }
                }

                Panel.Tracks -> SidePanel(stringResource(R.string.player_tracks), 420.dp, close) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Column(Modifier.weight(1f)) {
                            PanelScroll {
                                PanelLabel(stringResource(R.string.player_audio))
                                PanelNote(video.playerAudioSummary())
                                PanelChoice(stringResource(R.string.player_automatic), C.TRACK_TYPE_AUDIO !in chosen) {
                                    player.automatic(C.TRACK_TYPE_AUDIO)
                                    chosen = chosen - C.TRACK_TYPE_AUDIO
                                }
                                TrackChoices(tracks, C.TRACK_TYPE_AUDIO, enabled = C.TRACK_TYPE_AUDIO in chosen) { choice ->
                                    player.choose(C.TRACK_TYPE_AUDIO, choice)
                                    chosen = chosen + C.TRACK_TYPE_AUDIO
                                }
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            PanelScroll {
                                PanelLabel(stringResource(R.string.settings_subtitles))
                                PanelNote(video.playerSubtitleSummary())
                                PanelChoice(
                                    stringResource(R.string.player_automatic),
                                    !subtitlesOff && C.TRACK_TYPE_TEXT !in chosen,
                                ) {
                                    subtitlesOff = false
                                    player.automatic(C.TRACK_TYPE_TEXT)
                                    chosen = chosen - C.TRACK_TYPE_TEXT
                                }
                                TrackChoices(tracks, C.TRACK_TYPE_TEXT, enabled = !subtitlesOff && C.TRACK_TYPE_TEXT in chosen) { choice ->
                                    subtitlesOff = false
                                    player.choose(C.TRACK_TYPE_TEXT, choice)
                                    chosen = chosen + C.TRACK_TYPE_TEXT
                                }
                                PanelChoice(stringResource(R.string.player_off), subtitlesOff) {
                                    subtitlesOff = true
                                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                        .build()
                                }
                            }
                        }
                    }
                }

                Panel.Playback -> SidePanel(stringResource(R.string.player_playback), 360.dp, close) {
                    PanelScroll {
                        PanelLabel(stringResource(R.string.player_speed))
                        Segments(Speeds.map(::speedLabel), Speeds.indexOf(speed)) {
                            speed = Speeds[it]
                            player.setPlaybackSpeed(speed)
                        }
                        PanelLabel(stringResource(R.string.player_picture))
                        val modes = listOf(
                            AspectRatioFrameLayout.RESIZE_MODE_FIT,
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                            AspectRatioFrameLayout.RESIZE_MODE_FILL,
                        )
                        Segments(
                            listOf(R.string.player_fit, R.string.player_crop, R.string.player_stretch).map { stringResource(it) },
                            modes.indexOf(fill),
                        ) { fill = modes[it] }
                        val choices = videos.ifEmpty { listOf(video) }
                        PanelLabel(stringResource(R.string.player_quality))
                        choices.forEach { choice ->
                            PanelChoice(choice.qualityWithServer(), choice.url == video.url) { onSelectVideo(choice) }
                        }
                    }
                }
            }
        }
    }
}

/** Hides the system bars and turns the phone sideways for as long as the player is open. */
@Composable
private fun ImmersiveLandscape() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? ComponentActivity }
    val view = LocalView.current
    DisposableEffect(activity) {
        val before = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val bars = activity?.let { WindowCompat.getInsetsController(it.window, view) }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            activity?.requestedOrientation = before
            bars?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** The next episode, starting by itself after eight seconds unless cancelled. */
@Composable
private fun UpNext(episode: SourceEpisodeUi, onPlay: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    var left by remember(episode.url) { mutableIntStateOf(8) }
    val play by rememberUpdatedState(onPlay)
    LaunchedEffect(episode.url) {
        while (left > 0) {
            delay(1000)
            left--
        }
        play()
    }
    Column(
        modifier.windowInsetsPadding(WindowInsets.displayCutout).padding(end = 24.dp).width(280.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.player_up_next, left), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = OnVideo)
        Poster(url = episode.thumbnail, radius = 14.dp, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        Text(
            episodeLabel(episode),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = OnVideo,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPlay, colors = ButtonDefaults.buttonColors(containerColor = OnVideo, contentColor = Color.Black)) {
                Text(stringResource(R.string.player_play_now))
            }
            TextButton(onClick = onCancel) { Text(stringResource(R.string.player_cancel), color = OnVideoDim) }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun TrackChoices(tracks: Tracks, type: Int, enabled: Boolean, onChoose: (TrackSelectionOverride) -> Unit) {
    var number = 0
    tracks.groups.filter { it.type == type }.forEach { group ->
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            number++
            val format = group.getTrackFormat(i)
            val name = format.label
                ?: format.language?.let { Locale.forLanguageTag(it).displayLanguage }?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.player_track, number)
            PanelChoice(name, enabled && group.isTrackSelected(i)) {
                onChoose(TrackSelectionOverride(group.mediaTrackGroup, i))
            }
        }
    }
}

private fun Player.automatic(type: Int) {
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(type, false)
        .clearOverridesOfType(type)
        .build()
}

private fun Player.choose(type: Int, choice: TrackSelectionOverride) {
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(type, false)
        .setOverrideForType(choice)
        .build()
}

private fun AnimeVideo.toMediaItem(subtitlesOffByDefault: Boolean): MediaItem {
    val preferred = if (subtitlesOffByDefault) {
        null
    } else {
        subtitles.indexOfFirst { it.language.isEnglishSubtitle() }.takeIf { it >= 0 } ?: subtitles.indices.firstOrNull()
    }
    val configurations = subtitles.mapIndexed { index, subtitle ->
        val mimeType = subtitle.mimeType ?: if (subtitle.url.substringBefore('?').endsWith(".vtt", ignoreCase = true)) {
            MimeTypes.TEXT_VTT
        } else {
            MimeTypes.APPLICATION_SUBRIP
        }
        MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
            .setMimeType(mimeType)
            .setLanguage(subtitle.language)
            .setSelectionFlags(if (index == preferred) C.SELECTION_FLAG_DEFAULT else 0)
            .build()
    }
    return MediaItem.Builder()
        .setUri(url)
        .setMimeType(videoType ?: url.toMediaMimeType())
        .setSubtitleConfigurations(configurations)
        .build()
}

private fun fraction(part: Long, whole: Long): Float = if (whole > 0) (part.toFloat() / whole).coerceIn(0f, 1f) else 0f

private fun signedTime(millis: Long): String = (if (millis < 0) "-" else "+") + formatPlayerTime(kotlin.math.abs(millis))

private fun speedLabel(speed: Float): String = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "\u00D7"

private fun String.toMediaMimeType(): String = when {
    substringBefore('?').endsWith(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
    substringBefore('?').endsWith(".mpd", ignoreCase = true) -> MimeTypes.APPLICATION_MPD
    else -> MimeTypes.VIDEO_UNKNOWN
}

private fun SubtitleView.applySubtitleSettings(settings: com.king_grey.yozora.data.models.UserSettings) {
    val style = settings.subtitles
    val edgeType = when (style) {
        SubtitleStyle.Outline -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        SubtitleStyle.Shadow -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        SubtitleStyle.Plain, SubtitleStyle.Box -> CaptionStyleCompat.EDGE_TYPE_NONE
    }
    val hasBox = style == SubtitleStyle.Box || settings.isOn(Toggle.SubtitleBox)
    setStyle(
        CaptionStyleCompat(
            AndroidColor.WHITE,
            if (hasBox) AndroidColor.BLACK else AndroidColor.TRANSPARENT,
            AndroidColor.TRANSPARENT,
            edgeType,
            AndroidColor.BLACK,
            null,
        ),
    )
    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleSize.sp.toFloat())
    setBottomPaddingFraction(if (settings.isOn(Toggle.SubtitleRaised)) 0.15f else 0.08f)
}

private fun String.isEnglishSubtitle(): Boolean {
    val language = trim().lowercase().replace('_', '-')
    return language == "en" || language == "eng" || language == "english" || language.startsWith("en-")
}

private fun String.playerLanguageName(): String? = when (trim().lowercase().replace('_', '-')) {
    "en", "eng", "english" -> "English"
    "ja", "jpn", "japanese" -> "Japanese"
    "es", "spa", "spanish" -> "Spanish"
    "fr", "fra", "fre", "french" -> "French"
    "de", "deu", "ger", "german" -> "German"
    "pt", "por", "portuguese" -> "Portuguese"
    "ar", "ara", "arabic" -> "Arabic"
    else -> trim().takeIf(String::isNotBlank)
}

private fun String.hasHardSubMarker(): Boolean = Regex(
    "\\b(?:hard[ -]?sub(?:bed)?|hardcoded|burned[ -]?in)\\b|\\bhcsub\\b",
    RegexOption.IGNORE_CASE,
).containsMatchIn(this)

private fun AnimeVideo.sourceTagText(): String = listOfNotNull(serverName, quality).joinToString(" ")

private fun AnimeVideo.playerAudioSummary(): String {
    val languages = audioLanguages.mapNotNull(String::playerLanguageName).distinct().take(2)
    val tags = sourceTagText()
    val isDub = tags.containsMarker("dub", "dubbed")
    return when {
        languages.isNotEmpty() && isDub -> "Dub audio · ${languages.joinToString()}"
        languages.isNotEmpty() -> "Audio · ${languages.joinToString()}"
        isDub -> "Dub · audio language not reported"
        tags.hasHardSubMarker() -> "Japanese audio · hard-sub source"
        else -> "Audio language not reported by source"
    }
}

private fun AnimeVideo.isDubVariant(): Boolean = sourceTagText().containsMarker("dub", "dubbed")

private fun AnimeVideo.playerSubtitleSummary(): String {
    val languages = subtitles.mapNotNull { it.language.playerLanguageName() }.distinct().take(2)
    val tags = sourceTagText()
    return when {
        tags.hasHardSubMarker() && languages.isNotEmpty() -> "Hard-sub marked · soft tracks ${languages.joinToString()}"
        tags.hasHardSubMarker() -> "Hard-sub marked by source · no selectable soft track"
        isDubVariant() && languages.isNotEmpty() -> "Dub · soft-sub available: ${languages.joinToString()} · hard-sub unknown"
        isDubVariant() -> "Dub · no soft-sub track · hard-sub unknown"
        languages.isNotEmpty() -> "Soft-sub · ${languages.joinToString()} · hard-sub not indicated"
        tags.containsMarker("soft-sub", "soft sub", "softsub") -> "Soft-sub version · no selectable track provided"
        tags.containsMarker("sub", "subbed") -> "Sub version · no soft track · hard-sub not indicated"
        else -> "No selectable soft-sub track · hard-sub not indicated"
    }
}

private fun String.containsMarker(vararg markers: String): Boolean = markers.any { marker ->
    Regex("\\b${Regex.escape(marker)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(this)
}

private fun AnimeVideo.qualityWithServer(): String {
    val server = serverName?.trim().orEmpty()
    return if (server.isBlank() || quality.startsWith(server, ignoreCase = true)) quality else "$server · $quality"
}

private fun formatPlayerTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
