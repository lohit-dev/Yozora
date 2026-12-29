package com.king_grey.yozora.data.remote.anilist.queries

/** One show with everything its screen needs, in a single round trip. */
val DetailsQuery: String = $$"""
query Details($id: Int) {
  Media(id: $id, type: ANIME) {
    id format status episodes duration source seasonYear averageScore genres siteUrl
    description(asHtml: false)
    title { romaji english }
    synonyms
    coverImage { large extraLarge }
    nextAiringEpisode { episode airingAt }
    studios(isMain: true) { nodes { name } }
    trailer { id site thumbnail }
    externalLinks { url site type isDisabled }
    streamingEpisodes { title thumbnail url site }
    relations {
      edges { relationType(version: 2) node { id type format title { romaji english } coverImage { large extraLarge } } }
    }
    characters(sort: [ROLE, RELEVANCE], perPage: 12) {
      edges {
        role
        node { id name { userPreferred } image { large } }
        voiceActors(language: JAPANESE) { name { userPreferred } }
      }
    }
    recommendations(sort: RATING_DESC, perPage: 30) {
      nodes {
        rating
        mediaRecommendation { id format averageScore duration genres title { romaji english } coverImage { large extraLarge } }
      }
    }
  }
}
""".trimIndent()

/** One page of "more like this", past what [DetailsQuery] brought. */
val SimilarQuery: String = $$"""
query Similar($id: Int, $page: Int) {
  Media(id: $id, type: ANIME) {
    genres
    recommendations(sort: RATING_DESC, page: $page, perPage: 25) {
      pageInfo { hasNextPage }
      nodes {
        rating
        mediaRecommendation { id format averageScore duration genres title { romaji english } coverImage { large extraLarge } }
      }
    }
  }
}
""".trimIndent()
