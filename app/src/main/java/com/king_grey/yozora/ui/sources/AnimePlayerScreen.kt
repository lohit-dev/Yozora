package com.king_grey.yozora.ui.sources

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Yozora

@Composable
fun AnimePlayerScreen(video: AnimeVideo, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val c = Yozora.colors
    val player = remember(video.url) {
        val http = DefaultHttpDataSource.Factory().setDefaultRequestProperties(video.headers)
        val dataSource = DefaultDataSource.Factory(context, http)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
    }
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

    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(title, onBack, subtitle = video.quality)
        Box(
            Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val videoWidth = minOf(maxWidth, maxHeight * (16f / 9f))
                AndroidView(
                    modifier = Modifier.width(videoWidth).aspectRatio(16f / 9f),
                    factory = { viewContext -> PlayerView(viewContext).apply { this.player = player } },
                    update = { it.player = player },
                )
            }
        }
        Text(
            video.quality,
            style = MaterialTheme.typography.bodyMedium,
            color = c.text2,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding(),
        )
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
