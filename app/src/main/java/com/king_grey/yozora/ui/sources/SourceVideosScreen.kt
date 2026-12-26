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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
                    Column(Modifier.weight(1f)) {
                        Text(video.quality, style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"), color = c.text)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Text(
                                video.videoType ?: video.url.substringAfterLast('.', "video"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text2,
                            )
                            video.playbackLabels().forEach { label ->
                                Text(
                                    label,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                        .background(c.surface2)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.text,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Text("Play", style = MaterialTheme.typography.labelLarge, color = c.btn)
                }
            }
        }
    }
}

private fun AnimeVideo.playbackLabels(): List<String> = buildList {
    val languages = audioLanguages.map(::subtitleLanguageName).distinct().take(2)
    if (languages.isNotEmpty()) {
        languages.forEach { language -> add(if (language == "English" && quality.hasDubMarker()) "English dub" else "$language audio") }
    } else if (Regex("\\bdub(?:bed)?\\b", RegexOption.IGNORE_CASE).containsMatchIn(quality)) {
        add("Dub")
    } else {
        add("Audio unknown")
    }

    val subtitleLanguages = subtitles.mapNotNull { subtitle ->
        subtitle.language.takeIf(String::isNotBlank)?.let(::subtitleLanguageName)
    }.distinct().take(2)
    if (subtitleLanguages.isNotEmpty()) {
        add("Soft-sub · ${subtitleLanguages.joinToString(", ")}")
    }
    val markedAsHardSub = Regex("\\bhard[ -]?sub(?:bed)?\\b", RegexOption.IGNORE_CASE)
        .containsMatchIn(quality)
    if (markedAsHardSub) add("Hard-sub")
    else if (subtitleLanguages.isEmpty()) add("No soft-sub · hard-sub unknown")
    else add("Hard-sub unknown")
}

private fun String.hasDubMarker(): Boolean = Regex("\\bdub(?:bed)?\\b", RegexOption.IGNORE_CASE).containsMatchIn(this)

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
