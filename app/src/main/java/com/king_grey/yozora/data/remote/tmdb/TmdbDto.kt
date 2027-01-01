package com.king_grey.yozora.data.remote.tmdb

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A show's TMDB ids, from arm.haglund.dev. [season] is only set for TV entries. */
@Serializable
class TmdbIds(
    val themoviedb: Long? = null,
    @SerialName("themoviedb-season") val season: Int? = null,
)

@Serializable
class TmdbImages(val logos: List<TmdbImage> = emptyList())

@Serializable
class TmdbImage(
    @SerialName("file_path") val filePath: String,
    @SerialName("iso_639_1") val language: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
)
