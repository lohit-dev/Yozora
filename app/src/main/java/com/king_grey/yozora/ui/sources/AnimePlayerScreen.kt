package com.king_grey.yozora.ui.sources

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.TypedValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.data.downloads.AnimeDownloadsViewModel
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.ui.theme.Yozora

@Composable
fun AnimePlayerScreen(
    video: AnimeVideo,
    title: String,
    onBack: () -> Unit,
    downloadId: String? = null,
    downloadsViewModel: AnimeDownloadsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val c = Yozora.colors
    val playerSettings by downloadsViewModel.settings.collectAsStateWithLifecycle()
    val subtitlesAlways = playerSettings.isOn(Toggle.SubtitlesAlways)
    val textTracksDisabledByDefault = video.isDubVariant() || !subtitlesAlways
    DisposableEffect(activity) {
        val previousOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            if (previousOrientation != null) activity.requestedOrientation = previousOrientation
        }
    }
    val player = remember(video.url) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(downloadsViewModel.cacheDataSourceFactory(video)))
            .build()
    }
    var isPlaying by remember(player) { mutableStateOf(false) }
    var isSeeking by remember(player) { mutableStateOf(false) }
    var positionMs by remember(player) { mutableStateOf(0L) }
    var durationMs by remember(player) { mutableStateOf(0L) }
    var currentTracks by remember(player) { mutableStateOf(player.currentTracks) }
    var textTracksDisabled by remember(player) {
        mutableStateOf(C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes)
    }
    var trackPicker by remember(player) { mutableStateOf<TrackPickerType?>(null) }
    val mediaItem = remember(video, subtitlesAlways) {
        // A dubbed hoster can still expose optional soft-sub tracks. Keep those available
        // in the picker, but do not make them part of the default dubbed playback.
        val defaultSubtitleIndex = if (textTracksDisabledByDefault) {
            null
        } else {
            video.subtitles.indexOfFirst { it.language.isEnglishSubtitle() }
                .takeIf { it >= 0 } ?: video.subtitles.indices.firstOrNull()
        }
        val subtitles = video.subtitles.mapIndexed { index, subtitle ->
            val mimeType = subtitle.mimeType ?: if (subtitle.url.substringBefore('?').endsWith(".vtt", ignoreCase = true)) {
                MimeTypes.TEXT_VTT
            } else {
                MimeTypes.APPLICATION_SUBRIP
            }
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
                .setMimeType(mimeType)
                .setLanguage(subtitle.language)
                .setSelectionFlags(if (index == defaultSubtitleIndex) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }
        MediaItem.Builder()
            .setUri(video.url)
            .setMimeType(video.videoType ?: video.url.toMediaMimeType())
            .setSubtitleConfigurations(subtitles)
            .build()
    }

    LaunchedEffect(player, mediaItem) {
        player.setMediaItem(mediaItem)
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().apply {
            setTrackTypeDisabled(C.TRACK_TYPE_TEXT, textTracksDisabledByDefault)
            clearOverridesOfType(C.TRACK_TYPE_TEXT)
            if (textTracksDisabledByDefault) {
                setPreferredTextLanguage(null)
            } else {
                setPreferredTextLanguage("en")
            }
        }.build()
        textTracksDisabled = textTracksDisabledByDefault
        player.prepare()
        player.playWhenReady = true
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) downloadsViewModel.onPlaybackCompleted(downloadId)
            }

            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                isPlaying = isPlayingNow
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) {
        while (true) {
            if (!isSeeking) positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            kotlinx.coroutines.delay(500)
        }
    }

    Column(Modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val videoWidth = minOf(maxWidth, maxHeight * (16f / 9f))
                Box(
                    Modifier.width(videoWidth).aspectRatio(16f / 9f)
                        .background(androidx.compose.ui.graphics.Color.Black),
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = {
                            PlayerView(it).apply {
                                this.player = player
                                useController = false
                                subtitleView?.apply {
                                    setApplyEmbeddedStyles(false)
                                    setApplyEmbeddedFontSizes(false)
                                    applySubtitleSettings(playerSettings)
                                }
                            }
                        },
                        update = {
                            it.player = player
                            it.useController = false
                            it.subtitleView?.applySubtitleSettings(playerSettings)
                        },
                    )
                    Column(
                        Modifier.fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f),
                                        androidx.compose.ui.graphics.Color.Transparent,
                                        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f),
                                    ),
                                ),
                            )
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onBack) {
                                    Text("‹  Back", color = androidx.compose.ui.graphics.Color.White)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(title, color = androidx.compose.ui.graphics.Color.White, maxLines = 1)
                                    Text(
                                        video.qualityWithServer(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    video.playerAudioSummary(),
                                    Modifier.weight(0.38f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                )
                                Text(
                                    video.playerSubtitleSummary(),
                                    Modifier.weight(0.62f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                                Text("−10 sec", color = androidx.compose.ui.graphics.Color.White)
                            }
                            TextButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                                Text(if (isPlaying) "Ⅱ  Pause" else "▶  Play", color = androidx.compose.ui.graphics.Color.White)
                            }
                            TextButton(onClick = {
                                val end = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
                                player.seekTo((player.currentPosition + 10_000L).coerceAtMost(end))
                            }) {
                                Text("+10 sec", color = androidx.compose.ui.graphics.Color.White)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(formatPlayerTime(positionMs), color = androidx.compose.ui.graphics.Color.White)
                            Slider(
                                modifier = Modifier.weight(1f),
                                value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                                onValueChange = {
                                    isSeeking = true
                                    positionMs = it.toLong()
                                },
                                onValueChangeFinished = {
                                    player.seekTo(positionMs)
                                    isSeeking = false
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                            )
                            Text(formatPlayerTime(durationMs), color = androidx.compose.ui.graphics.Color.White)
                            TextButton(onClick = { trackPicker = TrackPickerType.Audio }) { Text("Audio") }
                            TextButton(onClick = { trackPicker = TrackPickerType.Subtitles }) { Text("Subtitles") }
                        }
                    }
                }
            }
        }
    }
    trackPicker?.let { type ->
        TrackPickerDialog(
            type = type,
            tracks = currentTracks,
            offSelected = type == TrackPickerType.Subtitles && textTracksDisabled,
            onSelect = { choice ->
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(type.trackType, false)
                    .setOverrideForType(TrackSelectionOverride(choice.group.mediaTrackGroup, choice.trackIndex))
                    .build()
                if (type == TrackPickerType.Subtitles) textTracksDisabled = false
                trackPicker = null
            },
            onAutomatic = {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(type.trackType, false)
                    .clearOverridesOfType(type.trackType)
                    .build()
                if (type == TrackPickerType.Subtitles) textTracksDisabled = false
                trackPicker = null
            },
            onOff = {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                textTracksDisabled = true
                trackPicker = null
            },
            onDismiss = { trackPicker = null },
        )
    }
}

private enum class TrackPickerType(val title: String, val trackType: Int) {
    Audio("Audio track", C.TRACK_TYPE_AUDIO),
    Subtitles("Subtitles", C.TRACK_TYPE_TEXT),
}

private data class PlayerTrackChoice(
    val group: Tracks.Group,
    val trackIndex: Int,
    val title: String,
    val selected: Boolean,
)

@Composable
private fun TrackPickerDialog(
    type: TrackPickerType,
    tracks: Tracks,
    offSelected: Boolean,
    onSelect: (PlayerTrackChoice) -> Unit,
    onAutomatic: () -> Unit,
    onOff: () -> Unit,
    onDismiss: () -> Unit,
) {
    val choices = tracks.groups.flatMap { group ->
        if (group.type != type.trackType) return@flatMap emptyList()
        (0 until group.length).filter(group::isTrackSupported).map { index ->
            val format = group.getTrackFormat(index)
            val language = format.language?.takeIf { it.isNotBlank() && it != "und" }?.playerLanguageName()
            PlayerTrackChoice(
                group = group,
                trackIndex = index,
                title = format.label?.takeIf(String::isNotBlank) ?: language ?: "Track ${index + 1}",
                selected = group.isTrackSelected(index),
            )
        }
    }
    val automaticSelected = !offSelected && choices.none(PlayerTrackChoice::selected)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(type.title) },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                TrackPickerOption("Automatic", automaticSelected, onAutomatic)
                if (type == TrackPickerType.Subtitles) TrackPickerOption("Off", offSelected, onOff)
                if (choices.isEmpty()) {
                    Text("No selectable tracks were reported by this video.")
                } else {
                    choices.forEach { choice ->
                        TrackPickerOption(choice.title, choice.selected, { onSelect(choice) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun TrackPickerOption(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(title, modifier = Modifier.weight(1f), maxLines = 2)
    }
}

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
