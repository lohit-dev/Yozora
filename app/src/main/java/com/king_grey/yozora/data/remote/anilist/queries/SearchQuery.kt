package com.king_grey.yozora.data.remote.anilist.queries

/** Anime matching what the user typed and the filters they set (each one left out of the request when unset). */
val SearchQuery: String = $$"""
query Search(
  $page: Int, $isAdult: Boolean, $search: String, $genres: [String], $season: MediaSeason, $formats: [MediaFormat],
  $from: FuzzyDateInt, $to: FuzzyDateInt, $sort: [MediaSort], $minPopularity: Int, $status: MediaStatus
) {
  Page(page: $page, perPage: 24) {
    pageInfo { hasNextPage total }
    media(
      type: ANIME, isAdult: $isAdult, search: $search, genre_in: $genres, season: $season, format_in: $formats,
      startDate_greater: $from, startDate_lesser: $to, popularity_greater: $minPopularity, status: $status, sort: $sort
    ) {
      id format averageScore duration genres title { romaji english } coverImage { large extraLarge }
    }
  }
}
""".trimIndent()
