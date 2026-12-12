package com.king_grey.yozora.data.remote.anilist.queries

/** One chunk of a user's anime lists. Needs no token for public lists, but is sent with one. */
const val LibraryQuery = """
query Library(${'$'}userId: Int, ${'$'}chunk: Int) {
  MediaListCollection(userId: ${'$'}userId, type: ANIME, chunk: ${'$'}chunk, perChunk: 500, sort: UPDATED_TIME_DESC) {
    hasNextChunk
    lists {
      isCustomList
      entries {
        status
        progress
        score(format: POINT_10_DECIMAL)
        updatedAt
        media {
          id
          status
          episodes
          duration
          genres
          title { romaji english }
          coverImage { large extraLarge }
        }
      }
    }
  }
}
"""
