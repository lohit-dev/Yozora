package com.king_grey.yozora.data.remote.anilist.queries

/** Anime whose title matches what the user typed, best match first. */
val SearchQuery: String = $$"""
query Search($page: Int, $search: String) {
  Page(page: $page, perPage: 24) {
    pageInfo { hasNextPage total }
    media(type: ANIME, isAdult: false, search: $search, sort: [SEARCH_MATCH]) {
      id format averageScore duration genres title { romaji english } coverImage { large extraLarge }
    }
  }
}
""".trimIndent()
