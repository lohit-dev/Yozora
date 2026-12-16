package com.king_grey.yozora.data.remote.anilist.queries

/** The wide pictures of the shows on Continue watching: a banner, and the pictures streaming sites list for their episodes. */
val ContinueArtQuery: String = $$"""
query ContinueArt($ids: [Int]) {
  Page(perPage: 12) {
    media(id_in: $ids, type: ANIME) {
      id bannerImage
      streamingEpisodes { title thumbnail }
    }
  }
}
""".trimIndent()
