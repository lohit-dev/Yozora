package com.king_grey.yozora.data.remote.anilist.queries

/** The genres with a tile on Home. These are AniList's own genre names. */
val HomeGenres = listOf("Adventure", "Thriller", "Comedy", "Fantasy")

private const val Fields = "id format averageScore duration genres title { romaji english } coverImage { large extraLarge }"

/**
 * All of Home's public shelves in one request: trending, top rated, popular (the fallback recommendations),
 * how many shows the season has, and one poster per genre. Each genre is its own alias, g0, g1 and so on.
 */
val BrowseQuery: String = """
query Browse(${'$'}season: MediaSeason, ${'$'}year: Int) {
  trending: Page(perPage: 15) {
    media(type: ANIME, sort: TRENDING_DESC, isAdult: false) { $Fields }
  }
  top: Page(perPage: 12) {
    media(type: ANIME, sort: SCORE_DESC, popularity_greater: 100000, isAdult: false) { $Fields }
  }
  popular: Page(perPage: 12) {
    media(type: ANIME, sort: POPULARITY_DESC, isAdult: false) { $Fields }
  }
  season: Page(perPage: 1) {
    pageInfo { total }
    media(type: ANIME, season: ${'$'}season, seasonYear: ${'$'}year, sort: POPULARITY_DESC, isAdult: false) { coverImage { extraLarge } }
  }
${HomeGenres.mapIndexed { i, genre -> "  g$i: Page(perPage: 1) {\n    media(type: ANIME, genre: \"$genre\", sort: POPULARITY_DESC, isAdult: false) { coverImage { extraLarge } }\n  }" }.joinToString("\n")}
}
""".trimIndent()

/** What people who liked a show also liked, best rated first. */
val RecommendationsQuery: String = """
query Recommendations(${'$'}id: Int) {
  Media(id: ${'$'}id, type: ANIME) {
    recommendations(sort: RATING_DESC, perPage: 15) {
      nodes { rating mediaRecommendation { $Fields } }
    }
  }
}
""".trimIndent()
