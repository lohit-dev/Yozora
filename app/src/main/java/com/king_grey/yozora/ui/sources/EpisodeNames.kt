package com.king_grey.yozora.ui.sources

private val Prefix = Regex("^\\s*(?:episode|ep\\.?)\\s*\\d+(?:\\.\\d+)?\\s*(?:[-:–—]\\s*)?", RegexOption.IGNORE_CASE)

/** The episode's own name without a leading "Episode 12 -", or null when that is all there was. */
fun episodeName(episode: SourceEpisodeUi): String? = episode.title.replace(Prefix, "").trim().ifEmpty { null }

/** "12 · Night Market", or "Episode 12" when the source gives no name. */
fun episodeLabel(episode: SourceEpisodeUi): String =
    episodeName(episode)?.let { "${episode.number} · $it" } ?: "Episode ${episode.number}"
