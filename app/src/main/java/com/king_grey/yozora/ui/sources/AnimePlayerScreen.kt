package com.king_grey.yozora.ui.sources

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.utils.onMobileData
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.text.Layout
import android.text.SpannableStringBuilder
import android.util.TypedValue
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.res.ResourcesCompat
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
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.king_grey.yozora.R
import com.king_grey.yozora.data.PlaybackPositions
import com.king_grey.yozora.data.downloads.AnimeDownloadsViewModel
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.AudioLanguage
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.player.BareIcon
import com.king_grey.yozora.ui.player.EpisodeList
import com.king_grey.yozora.ui.player.OnVideo
import com.king_grey.yozora.ui.player.OnVideoDim
import com.king_grey.yozora.ui.player.PanelChoice
import com.king_grey.yozora.ui.player.PictureInPictureControls
import com.king_grey.yozora.ui.player.PlaybackNotification
import com.king_grey.yozora.ui.player.PanelLabel
import com.king_grey.yozora.ui.player.PanelNote
import com.king_grey.yozora.ui.player.PanelScroll
import com.king_grey.yozora.ui.player.PlayerTopBar
import com.king_grey.yozora.ui.player.Readout
import com.king_grey.yozora.ui.player.SeekBar
import com.king_grey.yozora.ui.player.SeekFlash
import com.king_grey.yozora.ui.player.SidePanel
import com.king_grey.yozora.ui.player.SkipButton
import com.king_grey.yozora.ui.player.SpeedButton
import com.king_grey.yozora.ui.player.Times
import com.king_grey.yozora.ui.player.Transport
import com.king_grey.yozora.ui.player.cutoutSide
import com.king_grey.yozora.ui.player.enterPlayerPip
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.roundToInt

private enum class Panel { Episodes, Subtitles, Audio, Quality }

private val Speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f)

/** The picture sizes, in the order the button steps through them. */
@androidx.annotation.OptIn(UnstableApi::class)
/** How the picture can sit on the screen. The button shows the icon of the one in use. */
private class PictureSize(val mode: Int, val name: Int, val icon: Int)

@androidx.annotation.OptIn(UnstableApi::class)
private val PictureSizes = listOf(
    PictureSize(AspectRatioFrameLayout.RESIZE_MODE_FIT, R.string.player_fit, R.drawable.ic_picture_fit),
    PictureSize(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, R.string.player_crop, R.drawable.ic_picture_crop),
    PictureSize(AspectRatioFrameLayout.RESIZE_MODE_FILL, R.string.player_stretch, R.drawable.ic_picture_stretch),
)

/** The slider, the times under it and their padding, with a little air. */
private val SliderClearance = 64.dp

private val ParsingErrors = setOf(
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
)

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
    /** Names this episode in [PlaybackPositions], so it carries on where it was left. */
    resumeKey: String? = null,
    /** The show's picture, for when the episode has none. */
    cover: String? = null,
    /** Called once the episode is all but over. */
    onWatched: () -> Unit = {},
    downloadsViewModel: AnimeDownloadsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? ComponentActivity }
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val settings by downloadsViewModel.settings.collectAsStateWithLifecycle()
    // Dubbed playback starts without subtitles; they stay available in the panel.
    val subtitlesOffByDefault = video.isDubVariant() || !settings.isOn(Toggle.SubtitlesAlways)

    val sources = remember(video.url) { DefaultMediaSourceFactory(downloadsViewModel.cacheDataSourceFactory(video)) }
    val player = remember(video.url) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(sources)
            .build()
    }
    // Kept per episode, so changing quality or rotating carries on from the same second.
    var savedPosition by rememberSaveable(resumeKey) {
        mutableLongStateOf(resumeKey?.let { PlaybackPositions.resume(context, it) } ?: 0L)
    }
    var leaving by remember { mutableStateOf(false) }
    // Held sideways or swiped: the speed, brightness or volume being set.
    var readout by remember { mutableStateOf<String?>(null) }
    var holding by remember { mutableStateOf(false) }
    var speed by rememberSaveable { mutableFloatStateOf(CurrentSettings.value.speed.value) }
    // [PictureFit] lists the sizes in the same order as [PictureSizes].
    var fill by rememberSaveable { mutableIntStateOf(PictureSizes[CurrentSettings.value.pictureFit.ordinal].mode) }

    var playing by remember(player) { mutableStateOf(true) }
    var playbackState by remember(player) { mutableIntStateOf(Player.STATE_IDLE) }
    var failure by remember(player) { mutableStateOf<PlaybackException?>(null) }
    // Links often don't say what they are, so one that can't be read is tried once as the other kind.
    var retriedAsOther by remember(player) { mutableStateOf(false) }
    var tracks by remember(player) { mutableStateOf(Tracks.EMPTY) }
    var cues by remember(player) { mutableStateOf(emptyList<Cue>()) }
    var subtitlesOff by remember(player) { mutableStateOf(false) }
    var position by remember(player) { mutableLongStateOf(savedPosition) }
    var duration by remember(player) { mutableLongStateOf(0L) }
    var buffered by remember(player) { mutableLongStateOf(0L) }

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
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!retriedAsOther && error.errorCode in ParsingErrors) {
                    retriedAsOther = true
                    val first = video.videoType ?: video.url.toMediaMimeType()
                    val other = if (first == MimeTypes.APPLICATION_M3U8) MimeTypes.VIDEO_UNKNOWN else MimeTypes.APPLICATION_M3U8
                    player.setMediaSource(video.toMediaSource(sources, subtitlesOffByDefault, other), savedPosition)
                    player.prepare()
                } else {
                    failure = error
                }
            }

            // The order lines came on screen, to tell a sign that is staying up from what is being said.
            private val since = HashMap<String, Int>()
            private var order = 0

            override fun onCues(cueGroup: CueGroup) {
                val texts = cueGroup.cues.mapNotNull { it.text?.toString() }
                since.keys.retainAll(texts.toSet())
                texts.forEach { text -> since.getOrPut(text) { ++order } }
                cues = arrange(cueGroup.cues, since)
            }

            override fun onTracksChanged(value: Tracks) {
                tracks = value
            }
        }
        player.addListener(listener)
        player.setMediaSource(video.toMediaSource(sources, subtitlesOffByDefault), savedPosition)
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
        onDispose {
            resumeKey?.let { PlaybackPositions.save(context, it, player.currentPosition, player.duration) }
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

    // Keyed on the setting too: it is still the default for the first frame.
    // A playlist with several resolutions is held to the preferred one; picking a track by hand still wins.
    val mobileData = remember(video.url) { context.onMobileData() }
    val wanted = settings.watchQualityFor(resumeKey?.substringBeforeLast('|'), mobileData).height
    LaunchedEffect(player, wanted) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, wanted)
            .build()
    }

    LaunchedEffect(player, settings.audio) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(if (settings.audio == AudioLanguage.English) "en" else "ja")
            .build()
    }

    val watched by rememberUpdatedState(onWatched)
    LaunchedEffect(player) {
        var ticks = 0
        var finished = false
        while (true) {
            if (player.playbackState == Player.STATE_READY) {
                position = player.currentPosition
                savedPosition = position
                // Every five seconds is often enough to survive the app being closed.
                if (++ticks % 20 == 0) resumeKey?.let { PlaybackPositions.save(context, it, position, player.duration) }
                // Most people leave during the ending, so near the end counts as watched.
                if (!finished && player.duration > 0 && position > player.duration * CurrentSettings.value.watchedAt.fraction) {
                    finished = true
                    downloadsViewModel.onPlaybackCompleted(downloadId)
                    watched()
                }
            }
            duration = player.duration.coerceAtLeast(0L)
            buffered = player.bufferedPosition
            delay(250)
        }
    }

    LaunchedEffect(readout, holding) {
        if (readout != null && !holding) {
            delay(800)
            readout = null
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

    val restore = ImmersiveLandscape()
    // Turn back to how the phone was before leaving, behind black, so the page underneath never shows sideways.
    val configuration = rememberUpdatedState(LocalConfiguration.current)
    val exit by rememberUpdatedState(onBack)
    LaunchedEffect(leaving) {
        if (!leaving) return@LaunchedEffect
        player.pause()
        restore()
        val held = activity?.resources?.configuration?.smallestScreenWidthDp ?: 0
        if (held < 600) {
            withTimeoutOrNull(500) {
                snapshotFlow { configuration.value.orientation }.first { it != Configuration.ORIENTATION_LANDSCAPE }
            }
        }
        exit()
    }
    val leave = { leaving = true }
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

    // A download with nothing saved after it has nowhere to go, so the player closes. Not from the small
    // window: that waits until the app is opened again.
    LaunchedEffect(playbackState, next, inPip) {
        if (downloadId != null && playbackState == Player.STATE_ENDED && next == null && !inPip) leaving = true
    }

    BackHandler {
        when {
            locked -> unlockShown = true
            panel != null -> panel = null
            else -> leave()
        }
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

    if (activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true) {
        PictureInPictureControls(
            activity = activity,
            playing = playing && playbackState != Player.STATE_ENDED,
            active = !leaving && failure == null,
            onRewind = { seekBy(-10) },
            onPlayPause = ::toggle,
            onForward = { seekBy(10) },
            autoEnter = settings.isOn(Toggle.PictureInPicture),
        )
    }

    PlaybackNotification(
        title = title,
        showTitle = showTitle,
        artwork = listOfNotNull(episodes.firstOrNull { it.url == currentEpisode }?.thumbnail, cover).filter { it.isNotBlank() },
        playing = playing && playbackState != Player.STATE_ENDED,
        position = { player.currentPosition },
        duration = duration,
        onPlayPause = ::toggle,
        onSeekBy = ::seekBy,
        onSeekTo = {
            player.seekTo(it)
            position = it
        },
    )

    val isLocked by rememberUpdatedState(locked)
    // Read inside the gesture detector, which is not restarted when a setting changes.
    val seekStep by rememberUpdatedState(settings.seekStep.seconds)
    val holdSpeed by rememberUpdatedState(settings.isOn(Toggle.HoldSpeed))

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (leaving) return@Box
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    // Subtitles are drawn by the view below, so they follow the settings and move out of the way.
                    subtitleView?.visibility = View.GONE
                }
            },
            update = {
                it.player = player
                it.resizeMode = fill
            },
        )
        val bottomShown = if (locked) unlockShown else controls && panel == null
        // Lines are centred and the buttons sit at the two sides, so they only have to clear the slider and its
        // times, and a line already set higher than that stays where it is.
        val resting = if (settings.isOn(Toggle.SubtitleRaised)) 0.2f else 0.05f
        val clearance = (SliderClearance - LocalConfiguration.current.screenHeightDp.dp * resting).coerceAtLeast(0.dp)
        val lift by animateDpAsState(if (bottomShown && !inPip) clearance else 0.dp, label = "subtitles")
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(bottom = lift),
            factory = { viewContext -> SubtitleView(viewContext) },
            update = {
                it.applySubtitleSettings(settings, small = inPip)
                it.setCues(cues)
            },
        )
        if (inPip) return@Box

        // Under the controls: one tap shows or hides them, two taps seek, a hold runs at double speed,
        // and swiping up or down sets brightness on the left and volume on the right.
        Box(
            Modifier.fillMaxSize()
                .pointerInput(player) {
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
                                val step = if (at.x > size.width / 2) seekStep else -seekStep
                                // Taps in the same direction add up.
                                flash = if (flash * step > 0) flash + step else step
                                seekBy(step)
                            }
                        },
                        onLongPress = {
                            if (holdSpeed && !isLocked && panel == null && player.isPlaying) {
                                holding = true
                                controls = false
                                player.setPlaybackSpeed(2f)
                                readout = speedLabel(2f)
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (holding) {
                                holding = false
                                player.setPlaybackSpeed(speed)
                                readout = null
                            }
                        },
                    )
                }
                .pointerInput(player) {
                    var left = false
                    var level = 0f
                    var active = false
                    detectVerticalDragGestures(
                        onDragStart = { at ->
                            // The top and bottom edges belong to the system's own swipes.
                            active = !isLocked && !holding && panel == null && at.y > size.height * 0.12f && at.y < size.height * 0.88f
                            left = at.x < size.width / 2
                            level = if (left) activity.brightness() else audio.volume()
                        },
                        onVerticalDrag = { change, amount ->
                            if (active) {
                                change.consume()
                                level = (level - amount / (size.height * 0.7f)).coerceIn(0f, 1f)
                                if (left) activity.setBrightness(level) else audio.setVolume(level)
                                val percent = (level * 100).roundToInt()
                                readout = context.getString(if (left) R.string.player_brightness else R.string.player_volume, percent)
                            }
                        },
                    )
                },
        )
        readout?.let { Readout(it, Modifier.align(Alignment.TopCenter).padding(top = if (controls && !locked) 76.dp else 24.dp)) }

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
                    PlayerTopBar(showTitle ?: title, title.takeIf { showTitle != null }, leave) {
                        BareIcon(R.drawable.ic_subs, stringResource(R.string.settings_subtitles), { panel = Panel.Subtitles })
                        BareIcon(R.drawable.ic_audio, stringResource(R.string.player_audio), { panel = Panel.Audio })
                        if (episodes.isNotEmpty()) {
                            BareIcon(R.drawable.ic_episodes, stringResource(R.string.details_episodes_title), { panel = Panel.Episodes })
                        }
                    }
                }
                // Centred on the picture itself, not on what the cutout leaves.
                if (!failed && !loadingEpisode && playbackState != Player.STATE_BUFFERING && scrub == null) {
                    Transport(playing && !ended, ::toggle, { seekBy(-10) }, { seekBy(10) }, Modifier.align(Alignment.Center))
                }
                // What changes the video sits above the slider, the times under its two ends.
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = side + 24.dp).padding(bottom = 12.dp)) {
                    val shown = scrub?.let { (it * duration).toLong() } ?: position
                    val jump = if (scrub != null) "  " + signedTime(shown - position) else ""
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        // The icon buttons carry 12 dp of air, so they step out to line their glyphs up with the slider.
                        Row(Modifier.offset(x = (-12).dp), verticalAlignment = Alignment.CenterVertically) {
                            BareIcon(R.drawable.ic_lock, stringResource(R.string.player_lock), {
                                locked = true
                                unlockShown = true
                                readout = null
                            })
                            SpeedButton(speedLabel(speed), stringResource(R.string.player_speed, speedLabel(speed))) {
                                speed = Speeds[(Speeds.indexOf(speed) + 1) % Speeds.size]
                                player.setPlaybackSpeed(speed)
                                readout = speedLabel(speed)
                                touched++
                            }
                            if (videos.size > 1) {
                                BareIcon(R.drawable.ic_quality, stringResource(R.string.player_quality), { panel = Panel.Quality })
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        // Without the skip button an icon is last, so it steps out like the ones on the left.
                        val endOut = if (settings.isOn(Toggle.SkipIntros)) 0.dp else 12.dp
                        BareIcon(PictureSizes.first { it.mode == fill }.icon, stringResource(R.string.player_picture_size), {
                            val at = PictureSizes.indexOfFirst { it.mode == fill }
                            val size = PictureSizes[(at + 1) % PictureSizes.size]
                            fill = size.mode
                            readout = context.getString(size.name)
                            touched++
                        }, Modifier.offset(x = endOut))
                        if (activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true) {
                            BareIcon(R.drawable.ic_pip, stringResource(R.string.player_pip), { activity.enterPlayerPip(playing) }, Modifier.offset(x = endOut))
                        }
                        if (settings.isOn(Toggle.SkipIntros)) {
                            Spacer(Modifier.width(8.dp))
                            SkipButton(stringResource(R.string.player_skip_85), {
                                seekBy(85)
                                readout = context.getString(R.string.player_skipped_85)
                            })
                        }
                    }
                    SeekBar(
                        fraction = scrub ?: fraction(position, duration),
                        buffered = fraction(buffered, duration),
                        playing = playing && playbackState == Player.STATE_READY,
                        scrubbing = scrub != null,
                        label = stringResource(R.string.player_seek),
                        onScrub = { if (duration > 0) scrub = it },
                        onScrubEnd = {
                            if (duration > 0) {
                                player.seekTo((it * duration).toLong())
                                position = player.currentPosition
                            }
                            scrub = null
                            touched++
                        },
                    )
                    Times(formatPlayerTime(shown) + jump, formatPlayerTime(duration))
                }
            }
        }

        // Locked, a tap shows only the way out and where the video is. The slider is there to read, not to move.
        AnimatedVisibility(locked && unlockShown, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))),
            ) {
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = side + 24.dp).padding(bottom = 12.dp)) {
                    BareIcon(R.drawable.ic_lock, stringResource(R.string.player_unlock), {
                        locked = false
                        unlockShown = false
                        controls = true
                    }, Modifier.offset(x = (-12).dp))
                    SeekBar(
                        fraction = fraction(position, duration),
                        buffered = fraction(buffered, duration),
                        playing = playing && playbackState == Player.STATE_READY,
                        scrubbing = false,
                        label = stringResource(R.string.player_seek),
                        onScrub = {},
                        onScrubEnd = {},
                        enabled = false,
                    )
                    Times(formatPlayerTime(position), formatPlayerTime(duration))
                }
            }
        }

        if ((playbackState == Player.STATE_BUFFERING || loadingEpisode) && !failed) {
            LoadingIndicator(Modifier.align(Alignment.Center).size(72.dp), color = OnVideo)
        }

        if (upNext && next != null) {
            // Darkens the last frame, so the card reads as the next thing and not as part of the credits.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.45f), 1f to Color.Black.copy(alpha = 0.92f)),
                ),
            )
            UpNext(next.withoutSpoilers(), settings.isOn(Toggle.Autoplay), onPlay = { onPlayEpisode(next) }, onCancel = { upNextDismissed = true }, Modifier.align(Alignment.CenterEnd))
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
                        ) { Text(stringResource(R.string.player_try_other), maxLines = 1) }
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
            BareIcon(R.drawable.ic_back, stringResource(R.string.back), leave, Modifier.padding(start = side + 12.dp, top = 12.dp))
        }

        // Remembers the last panel so it still has content while sliding out.
        var shownPanel by remember { mutableStateOf(Panel.Quality) }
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
                    EpisodeList(ordered.mapIndexed { at, episode -> if (at == index) episode else episode.withoutSpoilers() }, index) {
                        panel = null
                        if (it.url != currentEpisode) onPlayEpisode(it)
                    }
                }

                Panel.Subtitles -> SidePanel(stringResource(R.string.settings_subtitles), 340.dp, close) {
                    PanelScroll {
                        val subtitled = tracks.supported(C.TRACK_TYPE_TEXT) > 0
                        if (subtitled) {
                            PanelChoice(stringResource(R.string.player_off), subtitlesOff) {
                                subtitlesOff = true
                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                            }
                            TrackChoices(tracks, C.TRACK_TYPE_TEXT, enabled = !subtitlesOff) { choice ->
                                subtitlesOff = false
                                player.choose(C.TRACK_TYPE_TEXT, choice)
                            }
                        } else {
                            PanelNote(stringResource(if (video.hasBurnedSubtitles()) R.string.player_subs_burned else R.string.player_subs_none))
                        }
                    }
                }

                Panel.Audio -> SidePanel(stringResource(R.string.player_audio), 340.dp, close) {
                    PanelScroll {
                        if (tracks.supported(C.TRACK_TYPE_AUDIO) == 0) {
                            PanelNote(stringResource(R.string.player_audio_none))
                        }
                        TrackChoices(tracks, C.TRACK_TYPE_AUDIO, enabled = true, names = video.audioTracks.map { it.language }) {
                            player.choose(C.TRACK_TYPE_AUDIO, it)
                        }
                    }
                }

                Panel.Quality -> SidePanel(stringResource(R.string.player_quality), 340.dp, close) {
                    PanelScroll {
                        val streams = videos.ifEmpty { listOf(video) }.map(::streamOf)
                        val mixed = streams.distinctBy { it.kind }.size > 1
                        val kindNames = StreamKind.entries.associateWith { stringResource(it.label) }
                        streams.groupBy { it.server }.forEach { (server, group) ->
                            if (server.isNotEmpty()) PanelLabel(server)
                            val names = group.map { stream ->
                                val size = stream.height?.let { "${it}p" } ?: stream.video.quality
                                if (mixed) "$size · ${kindNames.getValue(stream.kind)}" else size
                            }
                            group.forEachIndexed { at, stream ->
                                // Two streams that read the same are told apart by what the source called them.
                                val name = if (names.count { it == names[at] } > 1) stream.video.quality else names[at]
                                PanelChoice(name, stream.video.url == video.url) { onSelectVideo(stream.video) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hides the system bars and turns the phone sideways for as long as the player is open. Returns what undoes
 * it, which leaving calls early so the turn happens before the player goes.
 */
@Composable
private fun ImmersiveLandscape(): () -> Unit {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? ComponentActivity }
    val view = LocalView.current
    val before = rememberSaveable { activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    val restore = remember(activity) {
        {
            activity?.requestedOrientation = before
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
                // Back to the phone's own brightness.
                window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            }
            Unit
        }
    }
    DisposableEffect(activity) {
        val window = activity?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        // The system fades between the two orientations instead of spinning the picture round.
        window?.let { it.attributes = it.attributes.apply { rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_CROSSFADE } }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { restore() }
    }
    return restore
}

private fun Activity?.brightness(): Float {
    val set = this?.window?.attributes?.screenBrightness ?: -1f
    if (set >= 0f) return set
    val system = this?.let { Settings.System.getInt(it.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) } ?: 128
    return (system / 255f).coerceIn(0f, 1f)
}

private fun Activity?.setBrightness(level: Float) {
    val window = this?.window ?: return
    window.attributes = window.attributes.apply { screenBrightness = level.coerceAtLeast(0.01f) }
}

private fun AudioManager.volume(): Float = getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / getStreamMaxVolume(AudioManager.STREAM_MUSIC)

private fun AudioManager.setVolume(level: Float) {
    setStreamVolume(AudioManager.STREAM_MUSIC, (level * getStreamMaxVolume(AudioManager.STREAM_MUSIC)).roundToInt(), 0)
}

/** A sign or a song rather than someone talking: bracketed, all capitals, Japanese writing or a music note. */
private fun looksLikeSign(text: String): Boolean {
    val line = text.trim()
    val letters = line.filter(Char::isLetter)
    val japanese = letters.count { it in '\u3040'..'\u30FF' || it in '\u4E00'..'\u9FFF' }
    return (line.startsWith('[') && line.endsWith(']')) ||
        (line.startsWith('(') && line.endsWith(')')) ||
        line.startsWith('\u266A') ||
        japanese * 2 > letters.length ||
        (letters.length > 1 && letters.all(Char::isUpperCase))
}

/** Whether the subtitle file placed this text in the top part of the picture. */
@androidx.annotation.OptIn(UnstableApi::class)
private fun Cue.isTop(): Boolean = (lineType == Cue.LINE_TYPE_FRACTION && line != Cue.DIMEN_UNSET && line < 0.4f) ||
    (lineType == Cue.LINE_TYPE_NUMBER && line >= 0f && line < 4f)

/**
 * One line of dialogue goes where the Position setting says. Anything else showing with it, such as a
 * translated sign, goes to the top, as do lines the file already put there. Picture subtitles are left alone.
 * [since] orders lines by when they came on screen.
 */
@androidx.annotation.OptIn(UnstableApi::class)
private fun arrange(cues: List<Cue>, since: Map<String, Int>): List<Cue> {
    val (text, pictures) = cues.partition { it.text != null }
    val (top, rest) = text.partition { it.isTop() }
    // Someone talking beats a sign; of two lines talking, the newer one.
    val dialogue = rest.maxWithOrNull(
        compareBy<Cue> { !looksLikeSign(it.text.toString()) }.thenBy { since[it.text.toString()] ?: 0 },
    )
    val above = top + rest.filter { it !== dialogue }
    val shown = pictures.toMutableList()
    dialogue?.let { shown += it.atBottom() }
    if (above.isNotEmpty()) {
        val joined = SpannableStringBuilder()
        above.forEach { cue ->
            if (joined.isNotEmpty()) joined.append('\n')
            joined.append(cue.text)
        }
        shown += Cue.Builder()
            .setText(joined)
            .setTextAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLine(0.06f, Cue.LINE_TYPE_FRACTION)
            .setLineAnchor(Cue.ANCHOR_TYPE_START)
            .build()
    }
    return shown
}

/** Drops whatever place the file asked for, so the line follows the setting. */
@androidx.annotation.OptIn(UnstableApi::class)
private fun Cue.atBottom(): Cue = buildUpon()
    .setLine(Cue.DIMEN_UNSET, Cue.TYPE_UNSET)
    .setLineAnchor(Cue.TYPE_UNSET)
    .setPosition(Cue.DIMEN_UNSET)
    .setPositionAnchor(Cue.TYPE_UNSET)
    .setSize(Cue.DIMEN_UNSET)
    .setTextAlignment(Layout.Alignment.ALIGN_CENTER)
    .build()

/** The next episode, starting by itself after eight seconds unless cancelled. */
@Composable
private fun UpNext(episode: SourceEpisodeUi, countdown: Boolean, onPlay: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    var left by remember(episode.url) { mutableIntStateOf(8) }
    val play by rememberUpdatedState(onPlay)
    LaunchedEffect(episode.url, countdown) {
        if (!countdown) return@LaunchedEffect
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
        Text(if (countdown) stringResource(R.string.player_up_next, left) else stringResource(R.string.player_next), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = OnVideo)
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
private fun TrackChoices(tracks: Tracks, type: Int, enabled: Boolean, names: List<String> = emptyList(), onChoose: (TrackSelectionOverride) -> Unit) {
    var number = 0
    tracks.groups.filter { it.type == type }.forEach { group ->
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            number++
            val format = group.getTrackFormat(i)
            // A merged source's groups are numbered "1:", "2:" and so on, after the video's own "0:".
            val separate = names.getOrNull((group.mediaTrackGroup.id.substringBefore(':').toIntOrNull() ?: 0) - 1)
            val name = separate?.takeIf(String::isNotBlank)
                ?: format.label?.takeIf { it.length > 3 }
                ?: (format.label ?: format.language)?.let(::languageName)?.let { code ->
                    Locale.forLanguageTag(code).displayLanguage.takeIf { it.isNotBlank() && code.length <= 3 } ?: code
                }
                ?: stringResource(R.string.player_track, number)
            PanelChoice(name, enabled && group.isTrackSelected(i)) {
                onChoose(TrackSelectionOverride(group.mediaTrackGroup, i))
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.supported(type: Int): Int =
    groups.filter { it.type == type }.sumOf { group -> (0 until group.length).count { group.isTrackSupported(it) } }

private fun Player.choose(type: Int, choice: TrackSelectionOverride) {
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(type, false)
        .setOverrideForType(choice)
        .build()
}

private fun AnimeVideo.toMediaItem(subtitlesOffByDefault: Boolean, type: String? = null): MediaItem {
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
            .setLabel(subtitle.language)
            .setSelectionFlags(if (index == preferred) C.SELECTION_FLAG_DEFAULT else 0)
            .build()
    }
    return MediaItem.Builder()
        .setUri(url)
        .setMimeType(type ?: videoType ?: url.toMediaMimeType())
        .setSubtitleConfigurations(configurations)
        .build()
}

/** The video, with any audio that comes separately laid alongside it. */
@androidx.annotation.OptIn(UnstableApi::class)
private fun AnimeVideo.toMediaSource(factory: MediaSource.Factory, subtitlesOffByDefault: Boolean, type: String? = null): MediaSource {
    val main = factory.createMediaSource(toMediaItem(subtitlesOffByDefault, type))
    if (audioTracks.isEmpty()) return main
    val audio = audioTracks.map { track ->
        factory.createMediaSource(MediaItem.Builder().setUri(track.url).setMimeType(track.url.toMediaMimeType()).build())
    }
    return MergingMediaSource(main, *audio.toTypedArray())
}

private fun fraction(part: Long, whole: Long): Float = if (whole > 0) (part.toFloat() / whole).coerceIn(0f, 1f) else 0f

private fun signedTime(millis: Long): String = (if (millis < 0) "-" else "+") + formatPlayerTime(abs(millis))

private fun speedLabel(speed: Float): String = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "\u00D7"

private fun String.toMediaMimeType(): String = when {
    substringBefore('?').endsWith(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
    substringBefore('?').endsWith(".mpd", ignoreCase = true) -> MimeTypes.APPLICATION_MPD
    else -> MimeTypes.VIDEO_UNKNOWN
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun SubtitleView.applySubtitleSettings(settings: UserSettings, small: Boolean) {
    val style = settings.subtitles
    val edgeType = when (style) {
        SubtitleStyle.Outline -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        SubtitleStyle.Shadow -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        SubtitleStyle.Plain, SubtitleStyle.Box -> CaptionStyleCompat.EDGE_TYPE_NONE
    }
    val hasBox = style == SubtitleStyle.Box || settings.isOn(Toggle.SubtitleBox)
    setApplyEmbeddedStyles(false)
    setApplyEmbeddedFontSizes(false)
    setStyle(
        CaptionStyleCompat(
            AndroidColor.WHITE,
            // The same 60% black as the preview in Settings.
            if (hasBox) AndroidColor.argb(153, 0, 0, 0) else AndroidColor.TRANSPARENT,
            AndroidColor.TRANSPARENT,
            edgeType,
            AndroidColor.BLACK,
            // Trebuchet in bold, the face most hard subtitles are set in, so the two kinds read alike.
            Typeface.create(ResourcesCompat.getFont(context, R.font.trebuchet_ms), Typeface.BOLD),
        ),
    )
    // A picture in picture window is tiny, so there the size follows the window.
    if (small) {
        setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION)
    } else {
        setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleSize.sp.toFloat())
    }
    setBottomPaddingFraction(if (settings.isOn(Toggle.SubtitleRaised)) 0.2f else 0.05f)
}

private fun String.isEnglishSubtitle(): Boolean {
    val language = trim().lowercase().replace('_', '-')
    return language == "en" || language == "eng" || language == "english" || language.startsWith("en-")
}

private fun String.hasHardSubMarker(): Boolean = Regex(
    "\\b(?:hard[ -]?sub(?:bed)?|hardcoded|burned[ -]?in)\\b|\\bhcsub\\b",
    RegexOption.IGNORE_CASE,
).containsMatchIn(this)

private fun AnimeVideo.sourceTagText(): String = listOfNotNull(serverName, quality).joinToString(" ")

private fun AnimeVideo.hasBurnedSubtitles(): Boolean = sourceTagText().hasHardSubMarker()

private fun AnimeVideo.isDubVariant(): Boolean = sourceTagText().containsMarker("dub", "dubbed")

private fun String.containsMarker(vararg markers: String): Boolean = markers.any { marker ->
    Regex("\\b${Regex.escape(marker)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(this)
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
