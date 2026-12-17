package com.king_grey.yozora.data.remote.anilist.queries

/** One page of a show's whole cast: each character with the Japanese voice actor, main characters first. */
val CastQuery: String = $$"""
query Cast($id: Int, $page: Int) {
  Media(id: $id, type: ANIME) {
    characters(sort: [ROLE, RELEVANCE, ID], page: $page, perPage: 25) {
      pageInfo { hasNextPage }
      edges {
        role
        node { name { userPreferred } image { large } }
        voiceActors(language: JAPANESE, sort: [RELEVANCE, ID]) { name { userPreferred } image { large } }
      }
    }
  }
}
""".trimIndent()
