package com.king_grey.yozora.data.models

import kotlinx.serialization.Serializable

/** One source published inside an anime extension package. */
@Serializable
data class AnimeExtensionSource(
    val name: String,
    val language: String,
    val id: Long,
    val baseUrl: String?,
    val contentWarning: Boolean = false,
)

/** An extension package advertised by a repository index. */
@Serializable
data class AnimeExtension(
    val packageName: String,
    val name: String,
    val version: String,
    val versionCode: Long,
    val libraryVersion: String?,
    val language: String,
    val apkUrl: String,
    val contentWarning: Boolean,
    val sources: List<AnimeExtensionSource>,
    val jarUrl: String? = null,
)

@Serializable
data class AnimeExtensionRepoState(
    val indexUrl: String,
    val extensions: List<AnimeExtension> = emptyList(),
    val lastUpdatedEpochMillis: Long? = null,
    val error: String? = null,
)

/** An extension APK copied into Yozora's private extension directory and ready for a runtime loader. */
@Serializable
data class InstalledAnimeExtension(
    val packageName: String,
    val name: String,
    val version: String,
    val versionCode: Long,
    val apkPath: String,
    val sources: List<AnimeExtensionSource>,
)

@Serializable
data class AnimeEpisode(
    val url: String,
    val name: String,
    val episodeNumber: Float?,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val dateUploadEpochMillis: Long? = null,
)

/** A title found in an extension source's catalogue or search results. */
@Serializable
data class AnimeSourceTitle(
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
)

/** Direct media selected from a source's video page. Headers are needed by some hosts for playback. */
@Serializable
data class AnimeVideo(
    val url: String,
    val quality: String,
    val serverName: String? = null,
    val videoType: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<AnimeSubtitle> = emptyList(),
    val audioLanguages: List<String> = emptyList(),
    /** Sound that comes as its own stream, beside a video that may carry none. */
    val audioTracks: List<AnimeAudio> = emptyList(),
)

@Serializable
data class AnimeAudio(val language: String, val url: String)

@Serializable
data class AnimeSubtitle(
    val language: String,
    val url: String,
    val mimeType: String? = null,
)
