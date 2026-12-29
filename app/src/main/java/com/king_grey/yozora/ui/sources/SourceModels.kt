package com.king_grey.yozora.ui.sources

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.king_grey.yozora.R

/*
 * What the sources screens draw. These are UI models only: map your own source classes onto them.
 */

enum class SourceKind(@DrawableRes val icon: Int) {
    AnimeExtension(R.drawable.ic_link),
}

enum class SourceHealth { Working, Failing, Off }

@Immutable
data class SourceUi(
    val id: String,
    val name: String,
    val kind: SourceKind,
    val enabled: Boolean,
    val health: SourceHealth,
    /** The line in the list: "10 titles · checked today". */
    val note: String,
    /** The line on the details page: "Working · checked 2 hours ago". */
    val detailNote: String = note,
    /** Null for sources without a link to show or copy. */
    val address: String? = null,
    val titleCount: Int = 0,
    val episodeCount: Int = 0,
    val shows: List<SourceShowUi> = emptyList(),
    val packageName: String? = null,
    val iconPath: String? = null,
    val sourceKey: Long? = null,
    val query: String = "",
    val searching: Boolean = false,
    val error: String? = null,
    /** Shows opened from outside this source's own search (a title's page, history). Kept so going back finds them. */
    val opened: List<SourceShowUi> = emptyList(),
) {
    fun show(id: String?): SourceShowUi? = shows.firstOrNull { it.id == id } ?: opened.firstOrNull { it.id == id }

    fun showWithEpisode(url: String?): SourceShowUi? =
        (shows + opened).firstOrNull { show -> show.episodes.any { it.url == url } }
}

@Immutable
data class SourceRepositoryUi(
    val name: String,
    val indexUrl: String,
    val extensionCount: Int,
    val sourceCount: Int,
    val error: String?,
)

@Immutable
data class SourceShowUi(
    val id: String,
    val title: String,
    val poster: String,
    val episodes: List<SourceEpisodeUi>,
    val episodeCount: Int = episodes.size,
    val description: String? = null,
    /** True once the source has answered, even with no episodes. */
    val loaded: Boolean = false,
)

@Immutable
data class SourceEpisodeUi(
    val number: Int,
    val title: String,
    val thumbnail: String,
    val minutes: Int,
    val watched: Boolean = false,
    /** How far in, 0 to 1. Above 0 and not watched means this is the one to resume. */
    val progress: Float = 0f,
    val url: String = "",
)

/** What checking a catalog link found. */
@Immutable
data class CatalogPreviewUi(
    val name: String,
    val titleCount: Int,
    val episodeCount: Int,
    val posters: List<String>,
    val checks: List<CatalogCheckUi>,
    val extensions: List<CatalogExtensionUi> = emptyList(),
)

@Immutable
data class CatalogCheckUi(val title: String, val note: String, val passed: Boolean = true)

@Immutable
data class CatalogExtensionUi(
    val packageName: String,
    val name: String,
    val version: String,
    val sources: List<String>,
    val installed: Boolean,
    val iconUrl: String? = null,
)
