package com.king_grey.yozora.ui.sources

import com.king_grey.yozora.data.models.CurrentSettings
import com.king_grey.yozora.data.models.Toggle

private val Prefix = Regex("^\\s*(?:episode|ep\\.?)\\s*\\d+(?:\\.\\d+)?\\s*(?:[-:–—]\\s*)?", RegexOption.IGNORE_CASE)

/** The episode's own name without a leading "Episode 12 -", or null when that is all there was. */
fun episodeName(episode: SourceEpisodeUi): String? = episode.title.replace(Prefix, "").trim().ifEmpty { null }

/** "12 · Night Market", or "Episode 12" when the source gives no name. */
fun episodeLabel(episode: SourceEpisodeUi): String =
    episodeName(episode)?.let { "${episode.number} · $it" } ?: "Episode ${episode.number}"

/** With "Hide spoilers" on, an episode not yet watched keeps its number and loses its name and picture. */
fun SourceEpisodeUi.withoutSpoilers(seen: Boolean = watched): SourceEpisodeUi =
    if (!seen && CurrentSettings.value.isOn(Toggle.HideSpoilers)) copy(title = "Episode $number", thumbnail = "") else this

/** The same for a streaming site's title, which is all there is to go on: "Episode 5 - Name" keeps "Episode 5". */
fun titleWithoutSpoiler(title: String): String = EpisodeNumberPrefix.find(title)?.value?.trim() ?: "Episode"

private val EpisodeNumberPrefix = Regex("^\\s*(?:episode|ep\\.?)\\s*\\d+(?:\\.\\d+)?", RegexOption.IGNORE_CASE)
