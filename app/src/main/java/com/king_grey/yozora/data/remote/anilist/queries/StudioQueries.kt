package com.king_grey.yozora.data.remote.anilist.queries

/** Studios by name, for the Studios chip in Search. */
val StudioSearchQuery: String = $$"""
query StudioSearch($search: String) {
  Page(page: 1, perPage: 20) {
    studios(search: $search) { id name }
  }
}
""".trimIndent()

/** One studio's shows, a page at a time; the same fields as the other catalog lists. */
val StudioMediaQuery: String = $$"""
query StudioMedia($id: Int, $page: Int, $sort: [MediaSort]) {
  Studio(id: $id) {
    media(page: $page, perPage: 24, sort: $sort, isMain: true) {
      pageInfo { hasNextPage total }
      nodes { id format averageScore duration genres title { romaji english } coverImage { large extraLarge } }
    }
  }
}
""".trimIndent()
