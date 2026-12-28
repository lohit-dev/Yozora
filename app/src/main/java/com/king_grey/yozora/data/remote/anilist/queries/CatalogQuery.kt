package com.king_grey.yozora.data.remote.anilist.queries

/**
 * One page of a See all list. Every filter is optional: a variable left out is simply not applied,
 * so one query serves Trending, Popular, Top rated, the season and a genre.
 */
val CatalogQuery: String = $$"""
query Catalog($page: Int, $isAdult: Boolean, $sort: [MediaSort], $genre: String, $season: MediaSeason, $year: Int, $minPopularity: Int) {
  Page(page: $page, perPage: 24) {
    pageInfo { hasNextPage total }
    media(type: ANIME, isAdult: $isAdult, sort: $sort, genre: $genre, season: $season, seasonYear: $year, popularity_greater: $minPopularity) {
      id format averageScore duration genres title { romaji english } coverImage { large extraLarge }
    }
  }
}
""".trimIndent()
