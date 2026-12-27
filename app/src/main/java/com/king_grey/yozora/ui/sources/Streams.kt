package com.king_grey.yozora.ui.sources

import androidx.annotation.StringRes
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AnimeVideo

/*
 * Reads the audio type, server, resolution and bitrate out of the free text a source gives each stream,
 * for example "Soft Sub · Server 1 - 1080p (1920x1080) - 3.89 Mbps".
 */

enum class StreamKind(@StringRes val label: Int) {
    Sub(R.string.stream_sub),
    HardSub(R.string.stream_hard_sub),
    Dub(R.string.stream_dub),
}

data class Stream(
    val video: AnimeVideo,
    val label: String,
    val kind: StreamKind,
    val server: String,
    val height: Int?,
    val bitrate: String?,
    /** Roughly how big a 24 minute episode is at this bitrate. */
    val megabytes: Int?,
)

private val Height = Regex("(?<!\\d)(\\d{3,4})p", RegexOption.IGNORE_CASE)
private val Bitrate = Regex("(\\d+(?:\\.\\d+)?)\\s*([kM])bps", RegexOption.IGNORE_CASE)
private val DubMarker = Regex("\\bdub(?:bed)?\\b", RegexOption.IGNORE_CASE)
private val HardMarker = Regex("\\b(?:hard[ -]?sub(?:bed)?|hardcoded|burned[ -]?in|hcsub)\\b", RegexOption.IGNORE_CASE)
private val KindWords = Regex("\\b(?:soft[ -]?sub(?:bed)?|hard[ -]?sub(?:bed)?|sub(?:bed)?|dub(?:bed)?)\\b", RegexOption.IGNORE_CASE)
private val Dimensions = Regex("\\(\\s*\\d+\\s*x\\s*\\d+\\s*\\)")
private val Separators = Regex("\\s+[-·|]\\s+|[·|]")

fun streamOf(video: AnimeVideo): Stream {
    val server = video.serverName?.trim().orEmpty()
    val label = if (server.isEmpty() || video.quality.startsWith(server, ignoreCase = true)) video.quality else "$server · ${video.quality}"
    val kind = when {
        DubMarker.containsMatchIn(label) -> StreamKind.Dub
        HardMarker.containsMatchIn(label) -> StreamKind.HardSub
        else -> StreamKind.Sub
    }
    val rate = Bitrate.find(label)
    val kilobits = rate?.let {
        val value = it.groupValues[1].toFloatOrNull() ?: return@let null
        if (it.groupValues[2].equals("M", ignoreCase = true)) value * 1000f else value
    }
    // What is left once the type, resolution and bitrate are taken out is the server's name.
    val name = label.split(Separators)
        .map { part ->
            part.replace(Dimensions, "").replace(Height, "").replace(Bitrate, "").replace(KindWords, "").trim(' ', '-', ':')
        }
        .filter(String::isNotBlank)
        .distinct()
        .joinToString(" ")
    return Stream(
        video = video,
        label = label,
        kind = kind,
        server = name,
        height = Height.find(label)?.groupValues?.get(1)?.toIntOrNull(),
        bitrate = rate?.value,
        megabytes = kilobits?.let { (it * 1440f / 8000f).toInt() }?.takeIf { it > 0 },
    )
}

/** What "Always use this" keeps. */
fun Stream.choiceKey(): String = "${kind.name}|$server|${height ?: 0}"

/** The stream matching a kept choice: same type and resolution, on the same server when it is still there. */
fun List<AnimeVideo>.matching(choice: String?): AnimeVideo? {
    val parts = choice?.split('|') ?: return null
    if (parts.size != 3) return null
    val same = map(::streamOf).filter { it.kind.name == parts[0] && (it.height ?: 0).toString() == parts[2] }
    return (same.firstOrNull { it.server == parts[1] } ?: same.firstOrNull())?.video
}

fun subtitleSummary(video: AnimeVideo): String {
    val languages = video.subtitles.mapNotNull { languageName(it.language) }.distinct()
    return when {
        languages.isNotEmpty() ->
            "Subtitles: " + languages.take(3).joinToString() + if (languages.size > 3) " +${languages.size - 3}" else ""
        video.subtitles.isNotEmpty() -> "Subtitles available"
        streamOf(video).kind == StreamKind.HardSub -> "Subtitles are part of the picture"
        else -> "No selectable subtitles"
    }
}

/** "English (AI)" is English; a track that only says "Unknown (...)" has no language to show. */
internal fun languageName(language: String): String? {
    val name = language.substringBefore('(').substringBefore('[').trim()
    return when (name.lowercase().replace('_', '-')) {
        "", "unknown", "und" -> null
        "en", "eng", "english" -> "English"
        "ja", "jpn", "japanese" -> "Japanese"
        "es", "spa", "spanish" -> "Spanish"
        "fr", "fra", "fre", "french" -> "French"
        "de", "deu", "ger", "german" -> "German"
        "pt", "por", "portuguese" -> "Portuguese"
        "ar", "ara", "arabic" -> "Arabic"
        else -> name
    }
}
