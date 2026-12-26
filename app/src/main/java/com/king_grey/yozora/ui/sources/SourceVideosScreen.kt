package com.king_grey.yozora.ui.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora

@Composable
fun SourceVideosScreen(
    title: String,
    videos: List<AnimeVideo>,
    loading: Boolean,
    error: String?,
    onSelect: (AnimeVideo) -> Unit,
    onDownload: (AnimeVideo) -> Unit,
    onExternalDownload: (AnimeVideo) -> Unit,
    onBack: () -> Unit,
) {
    val c = Yozora.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(title, onBack, subtitle = "Choose a video source")
        if (loading) CircularProgressIndicator(Modifier.padding(Space.Page), color = c.btn)
        error?.let { Text(it, color = c.err, modifier = Modifier.padding(Space.Page)) }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(videos, key = { it.url }, contentType = { "video" }) { video ->
                Row(
                    Modifier.contentWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface)
                        .clickable { onSelect(video) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            video.qualityWithServer(),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                            color = c.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${video.formatLabel()} · ${video.audioDescription()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            video.subtitleDescription(),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onDownload(video) }) {
                                Text("Download", style = MaterialTheme.typography.labelLarge, color = c.btn)
                            }
                            TextButton(onClick = { onExternalDownload(video) }) {
                                Text("External", style = MaterialTheme.typography.labelLarge, color = c.text2)
                            }
                        }
                    }
                    TextButton(onClick = { onSelect(video) }) {
                        Text("Play", style = MaterialTheme.typography.labelLarge, color = c.btn)
                    }
                }
            }
        }
    }
}

private fun AnimeVideo.formatLabel(): String = when {
    videoType.equals("application/x-mpegURL", ignoreCase = true) || videoType.equals("application/vnd.apple.mpegurl", ignoreCase = true) -> "HLS"
    videoType.equals("application/dash+xml", ignoreCase = true) -> "DASH"
    else -> videoType?.substringAfterLast('/')?.takeIf(String::isNotBlank)
        ?: url.substringBefore('?').substringAfterLast('.', "video").uppercase()
}

private fun AnimeVideo.qualityWithServer(): String {
    val server = serverName?.trim().orEmpty()
    return if (server.isBlank() || quality.startsWith(server, ignoreCase = true)) quality else "$server · $quality"
}

private fun AnimeVideo.audioDescription(): String {
    val languages = audioLanguages.map(::subtitleLanguageName).filter(String::isNotBlank).distinct()
    val tags = sourceTags()
    val dubMarker = tags.containsMarker("dub", "dubbed")
    return when {
        languages.isNotEmpty() && dubMarker -> "Dub audio · ${languages.joinToString(", ")}"
        languages.isNotEmpty() -> "Audio · ${languages.joinToString(", ")}"
        dubMarker -> "Dub audio · language not reported"
        tags.hasHardSubMarker() -> "Japanese audio · hard-sub source"
        else -> "Audio language not reported by source"
    }
}

private fun AnimeVideo.subtitleDescription(): String {
    val languages = subtitles.mapNotNull { it.language.trim().takeIf(String::isNotBlank)?.let(::subtitleLanguageName) }
        .distinct()
    val tags = sourceTags()
    val hardSubMarker = tags.hasHardSubMarker()
    val trackSummary = languages.take(3).joinToString(", ") + if (languages.size > 3) " +${languages.size - 3} more" else ""
    return when {
        hardSubMarker && languages.isNotEmpty() -> "Hard-sub marked · soft tracks: $trackSummary"
        hardSubMarker -> "Hard-sub marked by source · no selectable soft-sub track"
        languages.isNotEmpty() -> "Soft-sub tracks: $trackSummary · hard-sub not indicated"
        tags.containsMarker("soft-sub", "soft sub", "softsub") -> "Soft-sub version · no selectable subtitle track was provided"
        tags.containsMarker("sub", "subbed") -> "Sub version · no selectable soft-sub track · hard-sub not indicated"
        else -> "No selectable soft-sub track · hard-sub not indicated"
    }
}

private fun AnimeVideo.sourceTags(): String = listOfNotNull(serverName, quality).joinToString(" ")

private fun String.hasHardSubMarker(): Boolean = Regex(
    "\\b(?:hard[ -]?sub(?:bed)?|hardcoded|burned[ -]?in)\\b|\\bhcsub\\b",
    RegexOption.IGNORE_CASE,
).containsMatchIn(this)

private fun String.containsMarker(vararg markers: String): Boolean = markers.any { marker ->
    Regex("\\b${Regex.escape(marker)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(this)
}

private fun subtitleLanguageName(language: String): String = when (language.trim().lowercase().replace('_', '-')) {
    "en", "eng", "english" -> "English"
    "ja", "jpn", "japanese" -> "Japanese"
    "es", "spa", "spanish" -> "Spanish"
    "fr", "fra", "fre", "french" -> "French"
    "de", "deu", "ger", "german" -> "German"
    "pt", "por", "portuguese" -> "Portuguese"
    "ar", "ara", "arabic" -> "Arabic"
    else -> language
}
