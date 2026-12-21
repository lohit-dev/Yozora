package com.king_grey.yozora.data.remote.anilist.queries

/** The people the viewer follows who have this show on their list, latest activity first. Needs the token. */
val FriendsQuery: String = $$"""
query Friends($id: Int) {
  Page(page: 1, perPage: 12) {
    pageInfo { total }
    mediaList(mediaId: $id, isFollowing: true, sort: UPDATED_TIME_DESC) {
      status
      score(format: POINT_10_DECIMAL)
      progress
      user { id name avatar { large } }
    }
  }
}
""".trimIndent()
