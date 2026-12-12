package com.king_grey.yozora.data.remote.anilist.queries

/** One page of airing slots between two instants (epoch seconds, both exclusive), earliest first. */
const val ScheduleQuery = """
query Schedule(${'$'}from: Int, ${'$'}to: Int, ${'$'}page: Int) {
  Page(page: ${'$'}page, perPage: 50) {
    pageInfo { hasNextPage }
    airingSchedules(airingAt_greater: ${'$'}from, airingAt_lesser: ${'$'}to, sort: TIME) {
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
