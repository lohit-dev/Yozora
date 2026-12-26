package com.king_grey.yozora.ui.sources

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.ui.theme.Yozora

@Composable
fun AnimePlayerScreen(video: AnimeVideo, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val c = Yozora.colors
    DisposableEffect(activity) {
        val previousOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            if (previousOrientation != null) activity.requestedOrientation = previousOrientation
        }
    }
    val player = remember(video.url) {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(video.headers)
        val dataSource = DefaultDataSource.Factory(context, http)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
    }
    var isPlaying by remember(player) { mutableStateOf(false) }
    var isSeeking by remember(player) { mutableStateOf(false) }
    var positionMs by remember(player) { mutableStateOf(0L) }
    var durationMs by remember(player) { mutableStateOf(0L) }
    val mediaItem = remember(video) {
        val defaultSubtitleIndex = video.subtitles.indexOfFirst { it.language.isEnglishSubtitle() }
            .takeIf { it >= 0 } ?: video.subtitles.indices.firstOrNull()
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
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredTextLanguage("en")
            .build()
        player.prepare()
        player.playWhenReady = true
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                isPlaying = isPlayingNow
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
                        factory = { viewContext -> PlayerView(viewContext).apply { this.player = player; useController = false } },
                        update = { it.player = player; it.useController = false },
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
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onBack) {
                                Text("‹  Back", color = androidx.compose.ui.graphics.Color.White)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(title, color = androidx.compose.ui.graphics.Color.White, maxLines = 1)
                                Text(
                                    video.quality,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                                )
                            }
                            val audioSummary = video.audioLanguages.mapNotNull(String::playerLanguageName)
                                .distinct().joinToString().ifBlank { "Audio unknown" }
                            val softSubtitles = video.subtitles.mapNotNull { it.language.playerLanguageName() }.distinct()
                            Text(
                                "$audioSummary · " + when {
                                    softSubtitles.isNotEmpty() -> "Soft-sub · ${softSubtitles.joinToString()}"
                                    video.quality.hasHardSubMarker() -> "Hard-sub marked"
                                    else -> "No soft-sub · hard-sub unknown"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                            )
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
                            TextButton(onClick = {
                                TrackSelectionDialogBuilder(context, "Audio track", player, C.TRACK_TYPE_AUDIO).build().show()
                            }) { Text("Audio") }
                            TextButton(onClick = {
                                TrackSelectionDialogBuilder(context, "Subtitles", player, C.TRACK_TYPE_TEXT).build().show()
                            }) { Text("Subtitles") }
                        }
                    }
                }
            }
        }
    }
}

private fun String.toMediaMimeType(): String = when {
    substringBefore('?').endsWith(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
    substringBefore('?').endsWith(".mpd", ignoreCase = true) -> MimeTypes.APPLICATION_MPD
    else -> MimeTypes.VIDEO_UNKNOWN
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

private fun String.hasHardSubMarker(): Boolean = Regex("\\bhard[ -]?sub(?:bed)?\\b", RegexOption.IGNORE_CASE).containsMatchIn(this)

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
