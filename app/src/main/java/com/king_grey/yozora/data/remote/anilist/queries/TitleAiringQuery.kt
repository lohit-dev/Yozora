package com.king_grey.yozora.data.remote.anilist.queries

/** Airing slots of the given shows between two instants (epoch seconds, both exclusive), earliest first. */
const val TitleAiringQuery = $$"""
query TitleAiring($ids: [Int], $from: Int, $to: Int, $page: Int) {
  Page(page: $page, perPage: 50) {
    pageInfo { hasNextPage }
    airingSchedules(mediaId_in: $ids, airingAt_greater: $from, airingAt_lesser: $to, sort: TIME) {
      id
      episode
      airingAt
      media {
        id
        isAdult
        title { romaji english }
        coverImage { large extraLarge }
      }
    }
  }
}
"""
